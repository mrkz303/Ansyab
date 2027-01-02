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

/** The Ocean theme scene, drawn in the same illustrated style as the supplied HTML reference. */
class OceanScene(private val timer: Timer, private val cfg: Cfg, private val radius: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frame = Runnable { invalidateSelf() }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat().coerceAtLeast(1f)
        val h = bounds.height().toFloat().coerceAtLeast(1f)
        val sx = w / 390f
        val sy = h / 844f
        val now = SystemClock.uptimeMillis()
        val progress = (1f - timer.remaining(System.currentTimeMillis(), cfg).toFloat() /
            timer.dur(cfg).coerceAtLeast(1L)).coerceIn(0f, 1f)
        val focus = timer.focus
        val phase = now / 1000f
        val horizon = h * if (focus) (600f / 844f) else (374f / 844f)
        val moonSize = w * if (focus) (168f / 390f) else (104f / 390f)
        val moonY = h * if (focus) ((616f - 160f * progress) / 844f) else ((378f - 106f * progress) / 844f)
        val moonX = w * .5f

        canvas.save()
        val clip = Path().apply {
            addRoundRect(RectF(0f, 0f, w, h),
                floatArrayOf(0f, 0f, 0f, 0f, radius, radius, radius, radius), Path.Direction.CW)
        }
        canvas.clipPath(clip)

        // Blue evening sky and the soft night layer from the reference.
        p.shader = LinearGradient(0f, 0f, 0f, h,
            intArrayOf(0xFF172757.toInt(), 0xFF23458F.toInt(), 0xFF3D6CBA.toInt(), 0xFF6C99D9.toInt()),
            floatArrayOf(0f, .45f, .75f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, p)
        p.shader = null
        p.color = Color.argb((127 * (1f - progress)).toInt().coerceIn(0, 127), 7, 13, 42)
        canvas.drawRect(0f, 0f, w, h, p)

        // Small twinkling stars.
        val stars = arrayOf(
            floatArrayOf(30f,84f,2f), floatArrayOf(352f,92f,3f), floatArrayOf(76f,118f,2f),
            floatArrayOf(322f,146f,2f), floatArrayOf(24f,168f,3f), floatArrayOf(366f,196f,2f),
            floatArrayOf(54f,214f,2f), floatArrayOf(338f,228f,2f), floatArrayOf(140f,78f,2f),
            floatArrayOf(262f,66f,3f), floatArrayOf(96f,252f,2f), floatArrayOf(304f,262f,2f),
            floatArrayOf(200f,12f,2f), floatArrayOf(372f,30f,2f)
        )
        stars.forEachIndexed { i, s ->
            val twinkle = (.25f + .75f * (0.5f + 0.5f * sin(phase * (2.4f + (i % 5) * .8f) + i)).toFloat())
            val alpha = (255f * (1f - .55f * progress) * twinkle).toInt().coerceIn(0, 255)
            p.color = Color.argb(alpha, 234, 241, 255)
            canvas.drawCircle(s[0] * sx, s[1] * sy, s[2] * sx, p)
        }

        // Moon glow, rising slowly as the timer progresses.
        val halo = moonSize * 1.45f
        p.shader = RadialGradient(moonX, moonY, halo,
            intArrayOf(0xB3D6E7FF.toInt(), 0x5CAFCBFF, 0x1A96B9FF, 0x0096B9FF), null, Shader.TileMode.CLAMP)
        p.alpha = (255f * (.45f + .55f * progress)).toInt().coerceIn(0, 255)
        canvas.drawCircle(moonX, moonY, halo, p)
        p.shader = null
        p.alpha = 255
        val mr = moonSize * .5f
        p.color = 0xFFF4F7FF.toInt()
        canvas.drawCircle(moonX, moonY, mr, p)
        // Soft shaded half of the moon.
        val shade = Path().apply {
            moveTo(moonX, moonY - mr)
            cubicTo(moonX + mr * 1.15f, moonY - mr * .78f, moonX + mr * 1.15f, moonY + mr * .78f, moonX, moonY + mr)
            cubicTo(moonX + mr * .55f, moonY + mr * .55f, moonX + mr * .62f, moonY - mr * .55f, moonX, moonY - mr)
            close()
        }
        p.color = 0xFFE3ECFD.toInt()
        canvas.drawPath(shade, p)
        p.color = 0xFFDCE6FB.toInt()
        canvas.drawCircle(moonX - mr * .34f, moonY - mr * .34f, mr * .22f, p)
        p.color = 0xFFD3DFF8.toInt()
        canvas.drawCircle(moonX + mr * .24f, moonY + mr * .12f, mr * .15f, p)
        p.color = 0xFFDCE6FB.toInt()
        canvas.drawCircle(moonX - mr * .20f, moonY + mr * .34f, mr * .10f, p)
        canvas.drawCircle(moonX + mr * .22f, moonY - mr * .50f, mr * .07f, p)

        // Clouds drift gently at either side of the mountains.
        val cloudDrift = sin(phase * (2f * PI.toFloat() / 19f)).toFloat() * 10f * sx
        drawCloud(canvas, w * .733f + cloudDrift, horizon - h * (if (focus) 204f else 150f) / 844f, 124f * sx, 38f * sy, 0x809DBBEA.toInt())
        drawCloud(canvas, -14f * sx - cloudDrift * .7f, horizon - h * (if (focus) 232f else 166f) / 844f, 92f * sx, 28f * sy, 0x52B4CCF2.toInt())

        // Angular mountain layers and pale snow caps, matching the original illustration.
        val mountainLeft = if (focus) -55f * sx else 0f
        val mountainTop = horizon - h * (if (focus) 218f else 170f) / 844f
        val mountainWidth = if (focus) 500f * sx else w
        val mountainHeight = h * (if (focus) 219f else 171f) / 844f
        canvas.save()
        canvas.translate(mountainLeft, mountainTop)
        canvas.scale(mountainWidth / 390f, mountainHeight / 171f)
        drawMountains(canvas)
        canvas.restore()

        // Water gradient, then three slowly drifting wave bands.
        val waterTop = horizon
        p.shader = LinearGradient(0f, waterTop, 0f, h,
            intArrayOf(0xFF2F5CA6.toInt(), 0xFF224A92.toInt(), 0xFF183872.toInt()),
            floatArrayOf(0f, .38f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, waterTop, w, h, p)
        p.shader = null
        val bands = arrayOf(0xFF1C4083.toInt(), 0xFF163269.toInt(), 0xFF0F2250.toInt())
        val offsets = if (focus) floatArrayOf(42f, 94f, 156f) else floatArrayOf(20f, 48f, 80f)
        for (k in 0..2) {
            val y = waterTop + offsets[k] * sy
            val path = Path().apply {
                moveTo(0f, y)
                var x = 0f
                while (x <= w + 4f) {
                    val yy = y + 13f * sy * sin(x / w * 2f * PI.toFloat() + phase * (2f * PI.toFloat() / if (k == 0) 17f else if (k == 1) 23f else 13f) * (if (k == 1) -1f else 1f) + k).toFloat()
                    lineTo(x, yy)
                    x += (w / 48f).coerceAtLeast(2f)
                }
                lineTo(w, h); lineTo(0f, h); close()
            }
            p.color = bands[k]
            canvas.drawPath(path, p)
        }

        // Moonlight strips appear gradually across the water as time passes.
        val strips = arrayOf(
            floatArrayOf(.04f,40f,-4f), floatArrayOf(.12f,72f,6f), floatArrayOf(.20f,34f,-16f),
            floatArrayOf(.28f,58f,12f), floatArrayOf(.36f,92f,-6f), floatArrayOf(.44f,42f,24f),
            floatArrayOf(.53f,76f,-14f), floatArrayOf(.62f,104f,8f), floatArrayOf(.72f,48f,-26f),
            floatArrayOf(.83f,88f,14f), floatArrayOf(.95f,62f,-8f)
        )
        val scale = if (focus) 1.3f else 1f
        strips.forEachIndexed { i, s ->
            val f = s[0]
            if (progress + .06f >= f) {
                val alpha = ((0.85f - f * .4f) * 255f).toInt().coerceIn(0, 255)
                val sw = s[1] * scale * sx
                val drift = sin(phase * (2f * PI.toFloat() / (2.6f + (i % 4) * .7f)) + i).toFloat() * 5f * sx
                val x = w * .5f + s[2] * scale * sx - sw * .5f + drift
                val y = waterTop + (5f + f * (if (focus) 140f else 100f)) * sy
                p.color = Color.argb(alpha, 207, 224, 255)
                canvas.drawRoundRect(x, y, x + sw, y + (if (f < .3f) 3f else 4f) * sy, 3f * sy, 3f * sy, p)
            }
        }

        canvas.restore()
        // Keep the illustrated clouds, stars and water gently animated even while paused.
        if (isVisible) scheduleSelf(frame, now + 90L)
    }

    private fun drawCloud(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, color: Int) {
        p.color = color
        val path = Path().apply {
            moveTo(x + w * .04f, y + h * .97f)
            cubicTo(x + w * .02f, y + h * .72f, x + w * .11f, y + h * .52f, x + w * .24f, y + h * .62f)
            cubicTo(x + w * .27f, y + h * .22f, x + w * .48f, y + h * .05f, x + w * .59f, y + h * .40f)
            cubicTo(x + w * .73f, y + h * .18f, x + w * .86f, y + h * .36f, x + w * .87f, y + h * .66f)
            cubicTo(x + w * .99f, y + h * .60f, x + w * 1.02f, y + h * .87f, x + w * .94f, y + h * .97f)
            close()
        }
        canvas.drawPath(path, p)
    }

    private fun drawMountains(canvas: Canvas) {
        p.color = 0xFF4A75BC.toInt()
        val far = Path().apply {
            moveTo(-10f,171f); lineTo(-10f,122f)
            cubicTo(8f,116f,20f,104f,34f,104f); cubicTo(50f,106f,58f,120f,72f,122f)
            cubicTo(90f,118f,104f,98f,120f,96f); cubicTo(136f,100f,148f,124f,166f,126f)
            cubicTo(178f,128f,186f,134f,198f,132f); cubicTo(212f,128f,220f,108f,234f,106f)
            cubicTo(248f,108f,256f,120f,270f,118f); cubicTo(292f,112f,310f,92f,330f,92f)
            cubicTo(348f,94f,356f,110f,372f,110f); lineTo(400f,100f); lineTo(400f,171f); close()
        }
        canvas.drawPath(far, p)

        p.color = 0xFF1D3775.toInt()
        val right = Path().apply {
            moveTo(176f,171f); lineTo(214f,128f); lineTo(232f,120f); lineTo(252f,94f); lineTo(262f,90f)
            lineTo(276f,62f); lineTo(284f,54f); lineTo(296f,60f); lineTo(304f,55f); lineTo(311f,66f)
            lineTo(318f,51f); lineTo(327f,60f); lineTo(344f,90f); lineTo(362f,112f); lineTo(376f,119f)
            lineTo(400f,138f); lineTo(400f,171f); close()
        }
        canvas.drawPath(right, p)
        p.color = 0xFF2B4E97.toInt()
        val rightShade = Path().apply {
            moveTo(176f,171f); lineTo(214f,128f); lineTo(232f,120f); lineTo(252f,94f); lineTo(262f,90f)
            lineTo(276f,62f); lineTo(284f,54f); lineTo(296f,60f); lineTo(286f,84f); lineTo(292f,104f)
            lineTo(276f,128f); lineTo(270f,150f); lineTo(252f,171f); close()
        }
        canvas.drawPath(rightShade, p)
        p.color = 0xFFE6EEFF.toInt()
        val snow = Path().apply {
            moveTo(262f,90f); lineTo(276f,62f); lineTo(284f,54f); lineTo(296f,60f); lineTo(304f,55f)
            lineTo(311f,66f); lineTo(318f,51f); lineTo(327f,60f); lineTo(344f,90f); lineTo(334f,85f)
            lineTo(329f,101f); lineTo(320f,79f); lineTo(313f,97f); lineTo(304f,81f); lineTo(296f,108f)
            lineTo(289f,83f); lineTo(279f,100f); lineTo(273f,85f); close()
        }
        canvas.drawPath(snow, p)
        p.color = 0xFFA6BEEC.toInt()
        canvas.drawPath(Path().apply {
            moveTo(304f,55f); lineTo(311f,66f); lineTo(318f,51f); lineTo(327f,60f); lineTo(344f,90f)
            lineTo(334f,85f); lineTo(329f,101f); lineTo(320f,79f); lineTo(313f,97f); lineTo(304f,81f); lineTo(308f,70f); close()
        }, p)
        p.color = 0xFF8FAADF.toInt()
        p.alpha = 190
        canvas.drawPath(Path().apply { moveTo(283f,101f); lineTo(279f,122f); lineTo(287f,103f); close() }, p)
        canvas.drawPath(Path().apply { moveTo(312f,104f); lineTo(316f,128f); lineTo(318f,100f); close() }, p)
        canvas.drawPath(Path().apply { moveTo(298f,110f); lineTo(296f,126f); lineTo(302f,108f); close() }, p)
        p.alpha = 255

        p.color = 0xFF152B60.toInt()
        val left = Path().apply {
            moveTo(-10f,171f); lineTo(-10f,80f); lineTo(8f,66f); lineTo(17f,74f); lineTo(30f,53f); lineTo(43f,61f)
            lineTo(52f,87f); lineTo(59f,80f); lineTo(80f,33f); lineTo(93f,39f); lineTo(104f,70f); lineTo(117f,93f)
            lineTo(126f,112f); lineTo(138f,126f); lineTo(150f,111f); lineTo(161f,107f); lineTo(173f,118f)
            lineTo(186f,136f); lineTo(204f,150f); lineTo(224f,171f); close()
        }
        canvas.drawPath(left, p)
        p.color = 0xFF23417F.toInt()
        canvas.drawPath(Path().apply {
            moveTo(80f,33f); lineTo(93f,39f); lineTo(104f,70f); lineTo(117f,93f); lineTo(126f,112f)
            lineTo(138f,126f); lineTo(150f,158f); lineTo(128f,171f); lineTo(112f,171f); lineTo(104f,128f)
            lineTo(92f,104f); lineTo(96f,78f); lineTo(84f,56f); close()
        }, p)
        canvas.drawPath(Path().apply {
            moveTo(30f,53f); lineTo(43f,61f); lineTo(52f,87f); lineTo(48f,112f); lineTo(38f,90f); lineTo(36f,70f); close()
        }, p)
        canvas.drawPath(Path().apply {
            moveTo(161f,107f); lineTo(173f,118f); lineTo(186f,136f); lineTo(204f,150f); lineTo(212f,171f)
            lineTo(184f,171f); lineTo(172f,140f); close()
        }, p)
        p.color = 0xFF8FADE4.toInt()
        canvas.drawPath(Path().apply {
            moveTo(80f,33f); lineTo(93f,39f); lineTo(97f,50f); lineTo(90f,47f); lineTo(86f,55f); lineTo(83f,44f); lineTo(76f,42f); close()
        }, p)
        p.color = 0xFF0F3354.toInt()
        canvas.drawPath(Path().apply {
            moveTo(-10f,171f); lineTo(-10f,141f); cubicTo(14f,132f,36f,134f,56f,144f)
            cubicTo(76f,155f,98f,152f,118f,161f); cubicTo(130f,165f,144f,168f,160f,171f); close()
        }, p)
        canvas.drawPath(Path().apply {
            moveTo(222f,171f); cubicTo(244f,162f,262f,141f,288f,144f); cubicTo(306f,146f,314f,156f,328f,150f)
            cubicTo(342f,142f,348f,134f,364f,135f); cubicTo(380f,136f,390f,146f,400f,148f); lineTo(400f,171f); close()
        }, p)
        p.color = 0xFF17486A.toInt()
        canvas.drawPath(Path().apply {
            moveTo(288f,144f); cubicTo(306f,146f,314f,156f,328f,150f); cubicTo(320f,160f,300f,162f,272f,171f)
            lineTo(250f,171f); cubicTo(266f,162f,272f,148f,288f,144f); close()
        }, p)
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { p.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}
