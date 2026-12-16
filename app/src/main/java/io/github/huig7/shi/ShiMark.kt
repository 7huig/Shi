package io.github.huig7.shi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

@Composable
internal fun ShiMark() {
    val green = MaterialTheme.colorScheme.primary
    val trace = remember {
        Path().apply {
            moveTo(20f, 25f)
            lineTo(66f, 25f)
            cubicTo(85f, 25f, 85f, 50f, 66f, 50f)
            lineTo(34f, 50f)
            cubicTo(15f, 50f, 15f, 75f, 34f, 75f)
            lineTo(48f, 75f)
        }
    }
    Canvas(Modifier.size(34.dp)) {
        scale(size.width / 100f, pivot = Offset.Zero) {
            drawPath(trace, green, style = Stroke(width = 14f, cap = StrokeCap.Round))
            drawCircle(Color(0xFFF49C4F), 10.5f, Offset(75f, 75f))
        }
    }
}
