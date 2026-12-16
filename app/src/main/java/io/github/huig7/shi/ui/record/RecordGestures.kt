package io.github.huig7.shi.ui.record

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/** 只读取布局结果。时间条和备注里的横向手势留给控件自身。 */
internal class EditorControls {
    var slider = Rect.Zero
    var note = Rect.Zero
}

internal fun isReturnSwipe(start: Float, dx: Float, dy: Float, width: Float, density: Float): Boolean {
    val inward = dx > 0f || start >= width - 36f * density
    return inward && abs(dx) >= minOf(width * .25f, 96f * density) && abs(dx) > 2f * abs(dy)
}

@Composable
internal fun Modifier.recordSwipe(controls: EditorControls, dismiss: () -> Unit): Modifier {
    val onDismiss by rememberUpdatedState(dismiss)
    return pointerInput(controls) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (controls.note.contains(down.position) || controls.slider.contains(down.position)) return@awaitEachGesture
            while (true) {
                // 先让列表、输入框和系统返回处理手势，已消费的移动不会触发退出。
                val change = awaitPointerEvent(PointerEventPass.Final).changes.singleOrNull() ?: break
                if (change.id != down.id) break
                val delta = change.position - down.position
                if (!change.pressed) {
                    if (isReturnSwipe(down.position.x, delta.x, delta.y, size.width.toFloat(), density)) onDismiss()
                    break
                }
                if (change.isConsumed && change.position != down.position) break
                if (abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) > abs(delta.x)) break
            }
        }
    }
}
