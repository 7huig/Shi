package io.github.huig7.shi.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.data.transfer.AutomaticBackup
import io.github.huig7.shi.data.transfer.BackupStream
import io.github.huig7.shi.domain.OverlapPlan
import io.github.huig7.shi.domain.model.*
import io.github.huig7.shi.domain.resolveOverlap
import java.io.StringWriter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecordRegressionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val repo = TimeLogRepository(db)
    private val minute = 60000L

    @After fun close() = db.close()

    private suspend fun seed(): Event {
        val id = repo.createCategory("工作", null, 10)
        val result = repo.saveEventResolved(null, "备注", minute, 61 * minute, id, OverlapPlan())
        return repo.getEvent((result as SaveEventResult.Saved).id)!!
    }

    @Test fun undoDeleteThenMergeKeepsIdentity() = runBlocking {
        val original = seed()
        val backup = repo.snapshot()
        repo.deleteEvent(original.id)
        assertTrue(repo.restoreEvent(original))
        assertFalse(repo.restoreEvent(original))
        assertEquals(0, repo.restore(backup, ImportMode.MERGE))
        assertEquals(original.uuid, repo.snapshot().events.single().uuid)
    }

    @Test fun noteOnlyNeverChangesOverlappingNeighbor() = runBlocking {
        seed()
        val backup = repo.snapshot()
        val a = backup.events.single()
        val b = a.copy(startAt = 31 * minute, endAt = 91 * minute, uuid = "B")
        repo.restore(backup.copy(events = listOf(a, b)), ImportMode.REPLACE)
        val id = db.eventDao().getByUuid(a.uuid!!)!!.id
        val result = repo.saveEventResolved(id, "改备注", a.startAt, a.endAt, a.categoryId, OverlapPlan())
        assertTrue(result is SaveEventResult.Saved)
        assertEquals(b, repo.snapshot().events.last())
        assertEquals("改备注", repo.getEvent(id)!!.note)
    }

    @Test fun splitCanBeUndoneAsOneTransaction() = runBlocking {
        val original = seed()
        val plan = resolveOverlap(10 * minute, 20 * minute, listOf(original))
        val result = repo.saveEventResolved(null, "拆分", 10 * minute, 20 * minute, original.categoryId, plan)
            as SaveEventResult.Saved
        assertEquals(3, repo.snapshot().events.size)
        assertTrue(repo.undo(result.undo!!))
        assertEquals(original, repo.getEvent(original.id))
        assertEquals(1, repo.snapshot().events.size)
        assertFalse(repo.undo(result.undo))
    }

    @Test fun rejectEmptyAndCyclicBeforeReplacing() = runBlocking {
        seed()
        val backup = repo.snapshot()
        val node = backup.categories.single()
        val invalid = listOf(backup.copy(categories = emptyList(), events = emptyList()),
            backup.copy(categories = listOf(node, node.copy(id = 99, parentId = 99))),
            backup.copy(events = listOf(backup.events.single().copy(categoryId = 99))))
        for (snapshot in invalid) {
            val failure = runCatching { repo.restore(snapshot, ImportMode.REPLACE) }.exceptionOrNull()
            assertTrue(failure is IllegalArgumentException)
            assertEquals(backup.events, repo.snapshot().events)
        }
    }

    @Test fun streamAndRecoveryRoundTrip() = runBlocking {
        val original = seed()
        val spare = repo.createCategory("其他", null, 9)
        repo.archive(original.categoryId, true)
        assertNull(repo.categoryTree.first().active().find(original.categoryId))
        assertTrue(runCatching { repo.archive(spare, true) }.isFailure)
        val output = StringWriter()
        repo.export(output)
        val saved = BackupStream.read(output.toString().reader())
        assertTrue(saved.categories.first { it.id == original.categoryId }.archived)
        assertEquals(original.uuid, saved.events.single().uuid)
        repo.restore(saved.copy(events = emptyList()), ImportMode.REPLACE) {
            AutomaticBackup.retainCurrent(context, repo)
        }
        val recovery = AutomaticBackup.recovery(context).bufferedReader().use(BackupStream::read)
        assertEquals(saved.events, recovery.events)
        assertTrue(repo.snapshot().events.isEmpty())
    }

    @Test fun searchIncludesBoundaryCrossingAndTotalsBeyondLimit() = runBlocking {
        val first = seed()
        repo.saveEventResolved(null, null, 61 * minute, 70 * minute, first.categoryId, OverlapPlan())
        val page = repo.search(SearchFilter(from = 60 * minute, until = 70 * minute, longest = true, limit = 1)).first()
        assertEquals(2, page.totals.count)
        assertEquals(69 * minute, page.totals.millis)
        assertEquals(first.id, page.events.single().event.id)
        assertEquals(1, repo.range(61 * minute, 70 * minute).first().size)
    }

    @Test fun tenThousandRecordsExportAndMergeInBatches() = runBlocking {
        seed()
        val initial = repo.snapshot()
        val event = initial.events.single()
        val large = initial.copy(events = List(10000) { index ->
            event.copy(startAt = index * minute, endAt = (index + 1) * minute, uuid = "batch-$index")
        })
        assertEquals(10000, repo.restore(large, ImportMode.REPLACE))
        val out = StringWriter()
        repo.export(out)
        val saved = BackupStream.read(out.toString().reader())
        assertEquals(large.events, saved.events)
        assertEquals(0, repo.restore(saved, ImportMode.MERGE))
        val page = repo.search(SearchFilter(query = "备注")).first()
        assertEquals(10000, page.totals.count)
        assertEquals(60, page.events.size)
        assertEquals(30, repo.range(9970 * minute, 10000 * minute).first().size)
    }

    @Test fun invalidPlanOrFailedRecoveryLeavesAllDataIntact() = runBlocking {
        val original = seed()
        val snapshot = repo.snapshot()
        val plan = ExportedCategoryPlan(original.categoryId, false, 1441, emptyList(), 2, null, 0)
        val failure = runCatching { repo.restore(snapshot.copy(plans = listOf(plan)), ImportMode.REPLACE) }
        assertTrue(failure.isFailure)
        val diskError = runCatching {
            repo.restore(snapshot.copy(events = emptyList()), ImportMode.REPLACE) { throw java.io.IOException() }
        }
        assertTrue(diskError.isFailure)
        assertEquals(snapshot.events, repo.snapshot().events)
    }

    @Test fun undoDoesNotDiscardLaterEdit() = runBlocking {
        val original = seed()
        val first = repo.saveEventResolved(original.id, "first", original.startAt, original.endAt,
            original.categoryId, OverlapPlan()) as SaveEventResult.Saved
        repo.saveEventResolved(original.id, "second", original.startAt, original.endAt,
            original.categoryId, OverlapPlan())
        assertFalse(repo.undo(first.undo!!))
        assertEquals("second", repo.getEvent(original.id)!!.note)
    }
}
