package io.github.huig7.shi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.geometry.Rect
import androidx.core.graphics.withSave
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** 刻度和字形随币面一起转动，高光沿玉面扫过，最后缩入实测的加号中心。 */
internal class ArrivalScene(private val date: String, dark: Boolean, private val jade: Bitmap) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val background = if (dark) 0xff101513 else 0xfff5f9f6
    private val primary = if (dark) 0xff98e0cd else 0xff066051
    private val ink = if (dark) 0xffe0ebe6 else 0xff14201c
    private val onPrimary = if (dark) 0xff00372d else 0xffffffff
    private val disc = RectF(-117f, -117f, 117f, 117f)
    private val mask = Path().apply { addCircle(0f, 0f, 116f, Path.Direction.CW) }
    private val sheen = LinearGradient(-49f, 0f, 49f, 0f,
        intArrayOf(Color.TRANSPARENT, 0x25ffffed, 0x4cfffffa, 0x14ffffef, Color.TRANSPARENT),
        floatArrayOf(0f, .42f, .60f, .63f, 1f), Shader.TileMode.CLAMP)
    private val shadow = RadialGradient(0f, 0f, 140f, intArrayOf(0x64002116, 0x35003222, 0x00003222),
        floatArrayOf(0f, .69f, 1f), Shader.TileMode.CLAMP)

    private fun pigment(rgb: Long, opacity: Float): Paint = paint.apply {
        shader = null
        color = rgb.toInt()
        alpha = (255 * opacity.coerceIn(0f, 1f)).roundToInt()
    }

    private fun Canvas.label(text: String, y: Float, size: Float, alpha: Float, bold: Boolean = false) {
        paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        paint.textSize = size
        drawText(text, 0f, y - (paint.ascent() + paint.descent()) / 2, pigment(if (bold) primary else ink, alpha))
    }

    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, button: Rect) {
        fun phase(start: Float, length: Float) = ((t - start) / length).coerceIn(0f, 1f)
        fun ease(p: Float) = p * p * (3f - 2f * p)
        val intro = ease(phase(0f, .65f))
        val exit = ease(phase(3.26f, .60f))
        val alpha = 1 - phase(3.83f, .17f)
        val textAlpha = phase(.22f, .34f) * (1 - phase(3.16f, .25f))
        val merge = ease(phase(3.59f, .25f))
        val px = min(w / 390, h / 660)
        canvas.drawPaint(pigment(background, 1 - exit))
        canvas.withSave {
            translate(w / 2, h / 2)
            scale(px, px)
            label(date, -242f, 16f, textAlpha)
            label("今天的 24 小时已到账", 156f, 23f, textAlpha, true)
            label("轻触跳过", 256f, 14f, textAlpha * .64f)
            val targetX = if (button.isEmpty) 0f else (button.center.x - w / 2) / px
            val targetY = if (button.isEmpty) 0f else (button.center.y - h / 2) / px
            val wave = sin(PI.toFloat() * exit)
            translate(targetX * exit + wave * 23f, -20f + (targetY + 20f) * exit - wave * 18f)
            val endScale = if (button.isEmpty) .2f else button.width / (234f * px)
            val zoom = (.69f + .31f * intro + .13f * sin(PI.toFloat() * intro)) * (1 + (endScale - 1) * exit)
            scale(zoom, zoom)
            withSave {
                translate(0f, 14f)
                drawCircle(0f, 0f, 140f, pigment(0xffffffff, (1 - exit) * intro).apply { shader = shadow })
            }
            withSave {
                val tilt = 1 - intro
                translate(0f, -2.2f * sin(PI.toFloat() * phase(.7f, 2.4f)))
                rotate(-17f * tilt + wave * 9f)
                scale(1 - .55f * tilt, 1f)
                val opacity = phase(0f, .18f) * (1 - merge)
                drawCircle(0f, 2.4f, 116f, pigment(0xff075844, opacity))
                drawBitmap(jade, null, disc, pigment(0xffffffff, opacity))
                val sweep = phase(.46f, 1.27f)
                if (sweep > 0 && sweep < 1) {
                    clipPath(mask)
                    rotate(24f)
                    translate(-170f + sweep * 340f, 0f)
                    drawRect(-52f, -123f, 52f, 123f, pigment(0xffffffff, 1f).apply { shader = sheen })
                }
            }
            if (merge > 0f) {
                drawCircle(0f, 0f, 117f, pigment(primary, merge * alpha))
                val plus = pigment(onPrimary, merge * alpha)
                drawRoundRect(-53f, -6f, 53f, 6f, 6f, 6f, plus)
                drawRoundRect(-6f, -53f, 6f, 53f, 6f, 6f, plus)
            }
        }
    }

    companion object {
        const val DURATION_MS = 4000
    }
}
