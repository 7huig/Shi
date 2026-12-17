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

    @Test fun iconInheritanceAndHidingSurviveBackup() = runBlocking {
        val parent = repo.createCategory("分类", null, 10, "moon")
        val child = repo.createCategory("子分类", parent, 20)
        val hidden = repo.createCategory("隐藏", child, 30, "none")
        val output = StringWriter()
        repo.export(output)
        val saved = BackupStream.read(output.toString().reader())
        repo.restore(saved, ImportMode.REPLACE)
        val tree = repo.categoryTree.first()
        assertEquals("moon", tree.iconFor(child))
        assertEquals("none", tree.iconFor(hidden))
        assertEquals("moon", tree.find(parent)?.category?.iconKey)
    }

    private suspend fun seed(): Event {
        val id = repo.createCategory("工作", null, 10)
        val result = repo.saveEventResolved(null, "备注", minute, 61 * minute, id, OverlapPlan())
        return repo.getEvent((result as SaveEventResult.Saved).id)!!
    }

    private suspend fun adjacent(): SharedBoundary {
        val a = seed()
        val saved = repo.saveEventResolved(null, "第二段", a.endAt, 100 * minute, a.categoryId, OverlapPlan())
            as SaveEventResult.Saved
        return SharedBoundary.from(a, repo.getEvent(saved.id)!!)!!
    }

    @Test fun boundaryPreservesIdentityAndUndoRestoresBoth() = runBlocking {
        val pair = adjacent()
        val change = repo.moveBoundary(pair, pair.shifted(7))!!
        val a = repo.getEvent(pair.before.id)!!
        val b = repo.getEvent(pair.after.id)!!
        assertEquals(pair.before.copy(endAt = 68 * minute, updatedAt = a.updatedAt), a)
        assertEquals(pair.after.copy(startAt = a.endAt, updatedAt = b.updatedAt), b)
        assertNull(repo.moveBoundary(pair, pair.shifted(1)))
        assertTrue(repo.undo(change))
        assertEquals(pair.before, repo.getEvent(a.id))
        assertEquals(pair.after, repo.getEvent(b.id))
    }

    @Test fun boundaryRejectsNewOverlapOrChangedNeighbor() = runBlocking {
        val pair = adjacent()
        val old = db.eventDao().getById(pair.before.id)!!
        val third = db.eventDao().insert(old.copy(id = 0, uuid = "third"))
        assertNull(repo.moveBoundary(pair, pair.shifted(-2)))
        db.eventDao().deleteById(third)
        val change = repo.moveBoundary(pair, pair.shifted(-2))!!
        db.eventDao().update(change.after.first().copy(note = "新备注"))
        assertFalse(repo.undo(change))
        assertEquals("新备注", repo.getEvent(old.id)!!.note)
    }

    @Test fun reviewHistoryAndWishesRoundTripInBothFormats() = runBlocking {
        val id = seed().categoryId
        val guess = TimeGuess(id, 4, 13, 20 * minute, 44)
        assertTrue(repo.addGuess(guess))
        assertFalse(repo.addGuess(guess.copy(guessedMinutes = 40)))
        repo.setWish(2026, id)
        val snapshot = repo.snapshot()
        val json = io.github.huig7.shi.data.transfer.TransferJson
        assertEquals(snapshot, json.decode(json.encode(snapshot)))
        val writer = StringWriter()
        repo.export(writer)
        val copy = BackupStream.read(writer.toString().reader())
        assertEquals(listOf(guess), copy.guesses)
        assertEquals(listOf(YearWish(2026, id)), copy.wishes)
        repo.clearGuesses()
        repo.setWish(2026, null)
        assertTrue(repo.guesses.first().isEmpty())
        assertTrue(repo.wishes.first().isEmpty())
        repo.restore(copy, ImportMode.REPLACE)
        repo.restore(copy, ImportMode.MERGE)
        assertEquals(copy.guesses, repo.guesses.first())
        assertEquals(copy.wishes, repo.wishes.first())
        repo.restore(copy.copy(guesses = emptyList(), wishes = emptyList()), ImportMode.REPLACE)
        assertTrue(repo.guesses.first().isEmpty())
        assertTrue(repo.wishes.first().isEmpty())
    }

    @Test fun mergeRemapsCategoryAndRejectsBadHistoryBeforeWriting() = runBlocking {
        val id = seed().categoryId
        val backup = repo.snapshot()
        val guess = TimeGuess(44, 4, 23, 30 * minute, 600)
        val copy = backup.copy(categories = listOf(backup.categories.single().copy(id = 44)),
            events = emptyList(), guesses = listOf(guess), wishes = listOf(YearWish(2026, 44)))
        repo.restore(copy, ImportMode.MERGE)
        assertEquals(id, repo.guesses.first().single().categoryId)
        assertEquals(id, repo.wishes.first().single().categoryId)
        val bad = copy.copy(guesses = listOf(guess.copy(actualMillis = 0)))
        assertTrue(runCatching { repo.restore(bad, ImportMode.REPLACE) }.isFailure)
        assertEquals(backup.events, repo.snapshot().events)
    }

    @Test fun undoDeleteThenMergeKeepsIdentity() = runBlocking {
        val original = seed()
        val backup = repo.snapshot()
        val deletion = repo.deleteEvent(original.id)!!
        assertTrue(repo.undo(deletion))
        assertFalse(repo.undo(deletion))
        assertEquals(0, repo.restore(backup, ImportMode.MERGE).inserted)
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
        assertEquals(10 * minute, page.totals.withinMillis)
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
        assertEquals(10000, repo.restore(large, ImportMode.REPLACE).inserted)
        val out = StringWriter()
        repo.export(out)
        val saved = BackupStream.read(out.toString().reader())
        assertEquals(large.events, saved.events)
        assertEquals(0, repo.restore(saved, ImportMode.MERGE).inserted)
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

    @Test fun onlyLatestSaveCanBeUndoneEvenIfItDidNotEditTheFirstRow() = runBlocking {
        val a = seed()
        val shorten = repo.saveEventResolved(a.id, null, a.startAt, 31 * minute, a.categoryId,
            OverlapPlan()) as SaveEventResult.Saved
        val refill = repo.saveEventResolved(null, null, 31 * minute, a.endAt, a.categoryId,
            OverlapPlan()) as SaveEventResult.Saved
        assertFalse(repo.canUndo(shorten.undo!!))
        assertFalse(repo.undo(shorten.undo))
        assertEquals(60 * minute, repo.search(SearchFilter()).first().totals.millis)
        assertTrue(repo.undo(refill.undo!!))
        assertEquals(31 * minute, repo.getEvent(a.id)?.endAt)
        assertFalse(repo.undo(shorten.undo))
    }

    @Test fun replacementCannotReviveDeletedRecordUnderReusedCategoryId() = runBlocking {
        val a = seed()
        val deleted = repo.deleteEvent(a.id)!!
        val snapshot = repo.snapshot()
        repo.restore(snapshot.copy(categories = listOf(snapshot.categories.single().copy(name = "运动"))),
            ImportMode.REPLACE)
        assertFalse(repo.undo(deleted))
        assertTrue(repo.snapshot().events.isEmpty())
    }

    @Test fun legacyDuplicatesBlockAmbiguousMergeButAllowExactRestore() = runBlocking {
        val a = seed()
        val original = repo.snapshot()
        val node = original.categories.single()
        val event = original.events.single()
        fun goal(id: Long, minutes: Int) = ExportedCategoryPlan(id, false, minutes, emptyList(), 0, null, 0)
        val legacy = original.copy(
            categories = listOf(node, node.copy(id = 42, name = " 工作 ")),
            events = listOf(event, event.copy(categoryId = 42, uuid = "second")),
            plans = listOf(goal(a.categoryId, 15), goal(42, 35)),
        )
        assertTrue(repo.mergeConflict(legacy)!!.contains("备份"))
        assertTrue(runCatching { repo.restore(legacy, ImportMode.MERGE) }.isFailure)
        assertEquals(original.events, repo.snapshot().events)
        repo.restore(legacy, ImportMode.REPLACE)
        assertEquals(setOf(15, 35), repo.snapshot().plans.map { it.dailyGoalMinutes }.toSet())
        assertEquals(2, repo.snapshot().events.map { it.categoryId }.distinct().size)
        assertTrue(repo.mergeConflict(original)!!.contains("本机"))
        assertTrue(runCatching { repo.restore(original, ImportMode.MERGE) }.isFailure)
        repo.updateCategory(42, "运动", 10, null)
        assertNull(repo.mergeConflict(original))
        assertEquals(0, repo.restore(original, ImportMode.MERGE).inserted)
    }

    @Test fun mergeReportsSkippedPlansAndPreservesLocalGoal() = runBlocking {
        val event = seed()
        val plan = ExportedCategoryPlan(event.categoryId, false, 15, emptyList(), 0, null, 0)
        val copy = repo.snapshot().copy(plans = listOf(plan))
        val restore = io.github.huig7.shi.domain.usecase.RestoreBackupUseCase(repo)
        assertEquals(0, restore(copy, ImportMode.MERGE) {}.skippedPlans)
        val changed = copy.copy(plans = listOf(plan.copy(dailyGoalMinutes = 35)))
        val result = restore(changed, ImportMode.MERGE) {}
        assertEquals(1, result.skippedPlans)
        assertEquals(1, result.skipped)
        assertEquals(0, result.inserted)
        assertEquals(15, repo.snapshot().plans.single().dailyGoalMinutes)
    }

    @Test fun namesAreUniqueAmongSiblingsButCanRepeatAcrossParents() = runBlocking {
        val a = repo.createCategory("甲", null, 10)
        val b = repo.createCategory("乙", null, 20)
        val child = repo.createCategory("阅读", a, 10)
        val other = repo.createCategory("阅读", b, 10)
        repo.archive(child, true)
        assertTrue(runCatching { repo.createCategory(" 阅读 ", a, 20) }.isFailure)
        assertTrue(runCatching { repo.updateCategory(other, "阅读", 10, a) }.isFailure)
        assertNull(repo.mergeConflict(repo.snapshot()))
    }

    @Test fun overnightSearchSeparatesFullAndDailyTotals() = runBlocking {
        val id = repo.createCategory("阅读", null, 10)
        val midnight = 1440 * minute
        repo.saveEventResolved(null, null, midnight - 30 * minute, midnight + 30 * minute, id, OverlapPlan())
        val full = repo.search(SearchFilter()).first().totals
        assertEquals(60 * minute, full.withinMillis)
        val day = repo.search(SearchFilter(from = midnight, until = 2 * midnight)).first().totals
        assertEquals(60 * minute, day.millis)
        assertEquals(30 * minute, day.withinMillis)
    }

    @Test fun crossingMidnightIsAtomicAndReversible() = runBlocking {
        val id = repo.createCategory("测试", null, 10)
        val midnight = java.time.LocalDate.of(2026, 9, 22).atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        suspend fun insert(start: Long, end: Long): Event {
            val row = repo.saveEventResolved(null, null, start, end, id, OverlapPlan()) as SaveEventResult.Saved
            return repo.getEvent(row.id)!!
        }
        val first = insert(midnight - 40 * minute, midnight - 10 * minute)
        val second = insert(first.endAt, midnight + 420 * minute)
        val pair = SharedBoundary.from(first, second)!!
        val target = pair.shifted(20)
        val change = repo.moveBoundary(pair, target)!!
        assertEquals(midnight + 10 * minute, repo.getEvent(first.id)!!.endAt)
        assertEquals(target, repo.getEvent(second.id)!!.startAt)
        assertTrue(repo.undo(change))
        assertEquals(first, repo.getEvent(first.id))
        assertEquals(second, repo.getEvent(second.id))
    }
}
