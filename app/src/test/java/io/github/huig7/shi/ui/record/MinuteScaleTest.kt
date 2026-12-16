package io.github.huig7.shi.ui.record

import org.junit.Assert.*
import org.junit.Test

class MinuteScaleTest {
    @Test fun rightEdgeIsNowEvenAfterDraggingBackwards() {
        val scale = MinuteScale.around(740, 745, 760, true)
        assertEquals(760L, scale.right)
        assertEquals(760L, scale.minute(scale.span + 0.0001f))
        assertEquals(scale.left, scale.minute(-0.0001f))
        assertEquals(scale.left + 1, scale.minute(.9f))
    }
    @Test fun sameMinuteCanGrowInEitherDirectionWithoutMovingTheOtherThumb() {
        val scale = MinuteScale.around(900, 900, 905, true)
        val at = (900 - scale.left).toFloat()
        assertEquals(897L to 900L, scale.resolve(at - 3, at, 900, 900))
        assertEquals(900L to 905L, scale.resolve(at, scale.span, 900, 900))
        assertEquals(899L to 900L, scale.resolve(at, at, 899, 900))
    }

    @Test fun swipeRequiresHorizontalIntentAndAllowsBothEdges() {
        assertTrue(isReturnSwipe(10f, 150f, 5f, 400f, 1f))
        assertTrue(isReturnSwipe(390f, -150f, 5f, 400f, 1f))
        assertFalse(isReturnSwipe(10f, 24f, 3f, 400f, 1f))
        assertFalse(isReturnSwipe(10f, 150f, 150f, 400f, 1f))
        assertFalse(isReturnSwipe(200f, -150f, 5f, 400f, 1f))
    }

    @Test fun historicalAndCrossDayRangesRetainTheirEndpoints() {
        val scale = MinuteScale.around(1440 - 5L, 1440 + 6L, 5000L, false)
        assertTrue(scale.right < 5000L)
        assertTrue(scale.left < 1435L && scale.right > 1446L)
        val future = MinuteScale.around(5000L, 5020L, 4990L, true)
        assertEquals(5020L, future.right)
    }
}
