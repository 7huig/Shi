package io.github.huig7.shi

import android.graphics.*
import androidx.core.graphics.withSave
import kotlin.math.*

/** B 版的逻辑坐标为 390 × 844，退场目标按设备的导航栏和悬浮按钮计算。 */
internal class ArrivalScene(private val date: String) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val hill = Path()
    private val bold = Typeface.DEFAULT_BOLD
    private val serif = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private fun gradient(x: Float, y: Float, u: Float, v: Float, vararg colors: Int) =
        LinearGradient(x, y, u, v, colors.map { it or Color.BLACK }.toIntArray(), null, Shader.TileMode.CLAMP)
    private val sky = gradient(0f, 0f, 0f, 844f, 0x073735, 0x22685e, 0x9ec6ac, 0xe7eed5)
    private val rim = gradient(-86f, -96f, 87f, 92f, 0xfffcdd, 0xffc264, 0xfff4bd, 0xaa581b,
        0xffd276, 0xfff5b1, 0xc16a18)
    private val face = gradient(-65f, -92f, 85f, 90f, 0xffc564, 0xfff2b8, 0xef9e3a, 0xffde87, 0xf39832)
    private val edge = gradient(0f, -101f, 0f, 101f, 0xffed99, 0xa24f13, 0xf4b545, 0xfffdc6, 0xa34f0c, 0xf5b348)
    private val light = RadialGradient(265f, 440f, 365f, 0xa6fff1a7.toInt(), 0x00fff1a7, Shader.TileMode.CLAMP)

    private fun ink(rgb: Int, alpha: Float = 1f, stroke: Float = 0f): Paint {
        paint.shader = null
        paint.style = if (stroke > 0) Paint.Style.STROKE else Paint.Style.FILL
        paint.strokeWidth = stroke
        paint.color = rgb or Color.BLACK
        paint.alpha = (255 * alpha).roundToInt().coerceIn(0, 255)
        return paint
    }

    private fun shade(shader: Shader, alpha: Float = 1f) = ink(0, alpha).also { it.shader = shader }
    private fun phase(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
    private fun ease(t: Float) = 1f - (1 - t).pow(3)
    private fun Canvas.label(text: String, x: Float, y: Float, size: Float, rgb: Int,
                             alpha: Float, font: Typeface = bold) {
        ink(rgb, alpha)
        paint.typeface = font
        paint.textSize = size
        drawText(text, x, y - (paint.ascent() + paint.descent()) / 2, paint)
    }

    fun draw(canvas: Canvas, w: Float, h: Float, t: Float, inset: Float, bottom: Int) = canvas.withSave {
        val k = min(w / 390, h / 800)
        val x = (w / k - 390) / 2
        val y = (h / k - 844) / 2
        val p = phase(t, 2.4f, 3.02f)
        val exit = p * p * (3 - 2 * p)
        val opacity = 1 - exit
        scale(k, k)
        translate(x, y)
        drawPaint(shade(sky, opacity))
        drawPaint(shade(light, opacity))
        for (i in 0..3) {
            hill.rewind()
            hill.moveTo(-x, 844 + y)
            var u = -x
            while (u < 398 + x) {
                val a = u + 8 * t * (i + 1)
                hill.lineTo(u, 615 + i * 58 + 34 * sin(a / 107 + i * 5) + 13 * cos(a / 61 + i * 3) + 4 * sin(a / 23 + i))
                u += 6
            }
            hill.lineTo(390 + x, 844 + y)
            drawPath(hill, ink(0x17594c, .13f * opacity))
        }
        repeat(47) { i ->
            drawCircle(i * 223.75f % 390, (i * 111.82f + 900 - 14 * t * (1 + i % 3)) % 900,
                .35f + sin(i * 7 + t * 2).pow(4), ink(0xfffcef, .65f * opacity))
        }
        val show = phase(t, .84f, 1.12f) * opacity
        label("時", 195f, 111f, 30f, 0xffffff, show, serif)
        label(date, 195f, 151f, 14f, 0xffffff, show, Typeface.DEFAULT)
        val fall = phase(t, .24f, .87f)
        val bounce = phase(t, .87f, 1.24f)
        val cy = 331 - 280 * (1 - fall * fall) - 128 * bounce * (1 - bounce)
        drawOval(126f, 437f, 264f, 453f, ink(0x14372a, .17f * fall * opacity))
        repeat(3) { i ->
            val q = phase(t - i * .115f, .87f, 1.84f)
            val r = 40 + 168 * ease(q)
            drawOval(195 - r, 445 - r * .2f, 195 + r, 445 + r * .2f,
                ink(0xffffce, sin(PI.toFloat() * q) * opacity, 2 - q))
        }
        repeat(23) { i ->
            val q = phase(t, .87f, 1.41f + i % 5 * .14f)
            val dx = 195 + (135 + i % 3 * 22) * cos(i * 2.4f) * ease(q)
            val dy = 422 + sin(i * 2.4f) * 90 * ease(q) - 420 * q * (1 - q)
            star(dx, dy, sin(PI.toFloat() * q) * (i % 4 + 2))
        }
        label("+24", 164f, 539f, 65f, 0x19483e, show)
        label("小时", 261f, 547f, 24f, 0x193f39, show)
        label("今天的时间，已到账", 195f, 601f, 18f, 0x193f39, show)
        val arc = sin(PI.toFloat() * exit)
        translate(195 + (195 + x - inset / k) * exit - 32 * arc,
            cy + (844 + y - (bottom + inset) / k - cy) * exit - 82 * arc)
        val scale = (.7f + .3f * ease(phase(t, 0f, .35f))) * (1 - .75f * exit)
        scale(scale, scale)
        val angle = ((1 - phase(t, .02f, 1.18f)).pow(1.36f) * 3.7f + exit * 2) * PI.toFloat()
        coin(angle)
        val shine = sin(PI.toFloat() * phase(t, 1.24f, 1.89f))
        star(66f, -73f, 20 * shine)
    }

    private fun Canvas.star(x: Float, y: Float, r: Float) {
        if (r < .01f) return
        drawOval(x - r, y - r * .18f, x + r, y + r * .18f, ink(0xfff9cf))
        drawOval(x - r * .18f, y - r, x + r * .18f, y + r, paint)
    }

    private fun Canvas.coin(angle: Float) {
        rotate(-5 * sin(angle * .6f))
        val ax = abs(cos(angle)).coerceAtLeast(.005f)
        val side = 14 * sin(angle)
        val r = 101 * ax
        drawRect(-abs(side) / 2, -101f, abs(side) / 2, 101f, shade(edge))
        drawOval(side / 2 - r, -101f, side / 2 + r, 101f, paint)
        for (j in -48..48) {
            val a = j * PI.toFloat() / 100
            val u = cos(a) * r * sign(side)
            val v = sin(a) * 101
            drawLine(u - side / 2, v, u + side / 2, v, ink(0x794210, .6f, .8f))
        }
        translate(-side / 2, 0f)
        scale(ax, 1f)
        drawCircle(0f, 0f, 101f, shade(rim))
        drawCircle(0f, 0f, 96f, ink(0xae651d))
        drawCircle(0f, 0f, 93f, shade(face))
        drawCircle(0f, 0f, 89f, ink(0xfff1a3, 1f, 1.4f))
        repeat(72) { i ->
            val len = if (i % 6 == 0) 10f else if (i % 3 == 0) 6f else 2f
            val width = if (i % 6 == 0) 3f else 1f
            drawLine(.6f, -83f, .6f, -83 + len, ink(0xfff9bc, 1f, width))
            drawLine(-.4f, -84f, -.4f, -84 + len, ink(0xae6217, 1f, width))
            rotate(5f)
        }
        drawCircle(0f, 0f, 68f, ink(0xbc721c, 1f, 1.5f))
        drawCircle(0f, 1f, 67f, ink(0xfff9b3, 1f, 1.6f))
        label("時", 0f, 3.3f, 88f, 0x9c520f, 1f, serif)
        label("時", 0f, -1.5f, 88f, 0xfffcd5, 1f, serif)
        label("時", 0f, 0f, 88f, 0xffd477, 1f, serif)
    }
}
