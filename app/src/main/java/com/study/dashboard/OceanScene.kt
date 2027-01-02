package com.study.dashboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.sin

/** Animated night-ocean scene used only by the Ocean theme. */
class OceanScene(private val timer: Timer, private val cfg: Cfg, private val radius: Float) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frame = Runnable { invalidateSelf() }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat().coerceAtLeast(1f)
        val h = bounds.height().toFloat().coerceAtLeast(1f)
        val now = SystemClock.uptimeMillis()
        val progress = (1f - timer.remaining(System.currentTimeMillis(), cfg).toFloat() / timer.dur(cfg).coerceAtLeast(1L)).coerceIn(0f, 1f)
        val focus = timer.focus
        val horizon = h * if (focus) 0.69f else 0.47f
        val phase = now / 1000f

        canvas.save()
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) }
        canvas.clipPath(clip)

        // Deep blue night sky.
        paint.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF09142F.toInt(), 0xFF17366D.toInt(), 0xFF2F5CA6.toInt()), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Stars.
        val stars = arrayOf(
            floatArrayOf(.08f,.12f,1.5f), floatArrayOf(.90f,.10f,2.0f), floatArrayOf(.20f,.22f,1.4f),
            floatArrayOf(.82f,.27f,1.5f), floatArrayOf(.06f,.34f,1.8f), floatArrayOf(.94f,.39f,1.4f),
            floatArrayOf(.36f,.08f,1.2f), floatArrayOf(.68f,.07f,1.7f), floatArrayOf(.52f,.28f,1.2f),
            floatArrayOf(.15f,.40f,1.3f), floatArrayOf(.77f,.43f,1.3f), floatArrayOf(.48f,.16f,1.1f)
        )
        stars.forEachIndexed { i, s ->
            val twinkle = (0.58f + 0.42f * sin(phase * (0.7f + i % 4 * .13f) + i).toFloat()).coerceIn(.15f, 1f)
            paint.color = Color.argb((twinkle * 225).toInt(), 226, 238, 255)
            canvas.drawCircle(w * s[0], h * s[1], s[2] * resourcesDensity(w), paint)
        }

        // Moon and soft halo.
        val moonSize = (w * if (focus) .37f else .27f)
        val moonX = w * .50f
        val moonY = horizon - h * (.02f + .11f * progress)
        paint.shader = RadialGradient(moonX, moonY, moonSize * 1.75f,
            intArrayOf(0x66C8DCFF, 0x22A8C6FF, 0x00A8C6FF), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(moonX, moonY, moonSize * 1.75f, paint)
        paint.shader = null
        paint.color = 0xFFF4F7FF.toInt()
        canvas.drawCircle(moonX, moonY, moonSize * .5f, paint)
        paint.color = 0xFFE0E9FC.toInt()
        canvas.drawCircle(moonX - moonSize * .16f, moonY - moonSize * .16f, moonSize * .105f, paint)
        canvas.drawCircle(moonX + moonSize * .12f, moonY + moonSize * .10f, moonSize * .075f, paint)
        canvas.drawCircle(moonX - moonSize * .04f, moonY + moonSize * .22f, moonSize * .05f, paint)

        // Distant mountain ridge.
        val ridge = Path().apply {
            moveTo(0f, horizon + h*.04f)
            lineTo(w*.08f, horizon - h*.04f); lineTo(w*.14f, horizon - h*.01f)
            lineTo(w*.23f, horizon - h*.15f); lineTo(w*.29f, horizon - h*.11f)
            lineTo(w*.39f, horizon + h*.01f); lineTo(w*.48f, horizon - h*.06f)
            lineTo(w*.58f, horizon - h*.03f); lineTo(w*.70f, horizon - h*.19f)
            lineTo(w*.76f, horizon - h*.22f); lineTo(w*.83f, horizon - h*.12f)
            lineTo(w*.92f, horizon - h*.03f); lineTo(w, horizon + h*.01f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        paint.color = 0xFF1D3775.toInt(); canvas.drawPath(ridge, paint)
        val near = Path().apply {
            moveTo(0f, horizon + h*.08f); lineTo(w*.10f, horizon - h*.02f)
            lineTo(w*.18f, horizon + h*.02f); lineTo(w*.24f, horizon - h*.12f)
            lineTo(w*.31f, horizon + h*.06f); lineTo(w*.42f, horizon + h*.12f)
            lineTo(w*.54f, horizon + h*.10f); lineTo(w*.66f, horizon + h*.02f)
            lineTo(w*.78f, horizon + h*.08f); lineTo(w*.90f, horizon + h*.01f)
            lineTo(w, horizon + h*.07f); lineTo(w, h); lineTo(0f, h); close()
        }
        paint.color = 0xFF102B5B.toInt(); canvas.drawPath(near, paint)

        // Ocean base and three moving wave bands.
        val waterTop = horizon + h * .08f
        paint.shader = LinearGradient(0f, waterTop, 0f, h, 0xFF1C4083.toInt(), 0xFF071A3B.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, waterTop, w, h, paint)
        paint.shader = null
        val waveColors = intArrayOf(0xFF1C4083.toInt(), 0xFF163269.toInt(), 0xFF0F2250.toInt())
        for (k in 0..2) {
            val y = waterTop + h * (.08f + k * .13f)
            val wave = Path().apply {
                moveTo(0f, y)
                var x = 0f
                while (x <= w + 4f) {
                    val yy = y + (h * .012f) * sin(x / w * 2f * PI.toFloat() * 1.7f + phase * (0.65f + k*.12f) + k).toFloat()
                    lineTo(x, yy); x += w / 32f
                }
                lineTo(w, h); lineTo(0f, h); close()
            }
            paint.color = waveColors[k]
            canvas.drawPath(wave, paint)
        }

        // Moonlight glints on the water.
        val glintAlpha = (75 + 130 * progress).toInt().coerceIn(0, 205)
        for (i in 0..10) {
            val f = i / 10f
            val y = waterTop + h * (.06f + f * .25f)
            val width = w * (.10f + (i % 4) * .035f)
            val drift = sin(phase * .55f + i * 1.7f).toFloat() * w * .08f
            val x = moonX - width/2 + drift
            paint.color = Color.argb((glintAlpha * (1f - f*.45f)).toInt(), 194, 221, 255)
            paint.strokeWidth = (1.5f + (i % 3)) * resourcesDensity(w)
            canvas.drawLine(x, y, x + width, y, paint)
        }
        canvas.restore()
        if (timer.end > 0L) scheduleSelf(frame, now + 90L)
    }

    private fun resourcesDensity(width: Float) = (width / 390f).coerceAtLeast(.7f)
    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}
