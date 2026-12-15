package io.github.huig7.shi.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** 账单中的一张小票，正文允许换行，两侧缺口随分隔线移动。 */
@Composable
internal fun TimeTicket(
    title: String,
    value: String,
    detail: String,
    paper: Color = MaterialTheme.colorScheme.background,
) {
    val theme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(
            Brush.linearGradient(listOf(theme.primary.copy(alpha = 0.13f), theme.tertiary.copy(alpha = 0.09f))),
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, Modifier.padding(start = 16.dp, top = 22.dp, end = 16.dp),
            style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, color = theme.onSurface)
        Text(value, Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, color = theme.primary)
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            val inset = 18.dp.toPx()
            drawLine(theme.primary.copy(alpha = 0.36f), Offset(inset, center.y),
                Offset(size.width - inset, center.y), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
            drawCircle(paper, 10.dp.toPx(), Offset(0f, center.y))
            drawCircle(paper, 10.dp.toPx(), Offset(size.width, center.y))
        }
        Text(detail, Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 22.dp),
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = theme.onSurface)
    }
}
