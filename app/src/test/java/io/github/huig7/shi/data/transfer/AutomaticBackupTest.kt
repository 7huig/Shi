package io.github.huig7.shi.data.transfer

import io.github.huig7.shi.domain.model.ExportedCategory
import io.github.huig7.shi.domain.model.ExportedEvent
import io.github.huig7.shi.domain.model.LedgerSnapshot
import java.io.StringReader
import java.io.StringWriter
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AutomaticBackupTest {
    @Test
    fun suppressImmediateAndSameDayJobs() {
        val last = 1700000000000L
        assertFalse(AutomaticBackup.recentlyBackedUp(last, 0))
        assertTrue(AutomaticBackup.recentlyBackedUp(last, last))
        assertTrue(AutomaticBackup.recentlyBackedUp(last + 86_399_999, last))
        assertFalse(AutomaticBackup.recentlyBackedUp(last + 86_400_000, last))
        assertFalse(AutomaticBackup.recentlyBackedUp(last - 1, last))
    }

    @Test
    fun digestIgnoresExportTimeButDetectsNoteAndCategoryEdits() = runBlocking {
        suspend fun fingerprint(time: Long, category: String, note: String): List<Byte> {
            val digest = MessageDigest.getInstance("SHA-256")
            val metadata = LedgerSnapshot(time, listOf(ExportedCategory(1, category, null, 0, 1)), emptyList())
            val event = ExportedEvent(note, 10L, 20L, 1, 10L, 10L)
            val out = StringWriter()
            BackupStream.write(out, metadata, digest) { cursor ->
                if (cursor == 0L) listOf(1L to event) else emptyList()
            }
            val restored = BackupStream.read(StringReader(out.toString()))
            assertEquals(time, restored.exportedAt)
            assertEquals(note, restored.events.single().note)
            return digest.digest().toList()
        }
        val original = fingerprint(1, "阅读", "艺术")
        assertEquals(original, fingerprint(2, "阅读", "艺术"))
        assertNotEquals(original, fingerprint(2, "读书", "艺术"))
        assertNotEquals(original, fingerprint(2, "阅读", "音乐"))
    }
}
