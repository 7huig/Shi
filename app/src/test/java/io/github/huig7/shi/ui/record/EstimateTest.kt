package io.github.huig7.shi.ui.record

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EstimateTest {
    private val minute = 60_000L
    private val prefs = ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences("test_estimate", Context.MODE_PRIVATE)

    @Test fun estimateIsComparedWithEditedDuration() {
        val estimate = ActivityEstimate(1, 0L, 30, "")
        assertEquals("预估 30 分钟 · 和预想的一样", estimate.comparison(30 * minute))
        assertEquals("预估 30 分钟 · 比预想多用了 4 分钟", estimate.comparison(34 * minute))
        assertEquals("预估 30 分钟 · 比预想少用了 7 分钟", estimate.comparison(23 * minute))
    }

    @Test fun pendingSurvivesRestartAndCanBeRestoredAfterUndo() {
        val book = EstimateBook(prefs)
        book.begin(1, 30, "读完一章")
        val pending = book.pending.value!!
        assertEquals(0L, pending.startAt % minute)
        val reopened = EstimateBook(prefs)
        assertEquals(pending, reopened.pending.value)
        reopened.clear(pending)
        assertNull(EstimateBook(prefs).pending.value)
        assertFalse(prefs.contains("estimate.note"))
        reopened.restore(pending)
        assertEquals(pending, EstimateBook(prefs).pending.value)
    }

    @Test fun oldSaveAndUndoCannotOverwriteAnotherEstimate() {
        val book = EstimateBook(prefs)
        book.begin(1, 0, "")
        book.begin(1, 1441, "")
        assertNull(book.pending.value)
        book.begin(2, 15, "")
        val old = ActivityEstimate(1, 0L, 30, "")
        book.clear(old)
        book.restore(old)
        book.begin(3, 60, "")
        assertEquals(2L, book.pending.value!!.categoryId)
    }
}
