package co.uk.yourislam.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.min

/**
 * Scalable native Royal Emerald splash artwork.
 * The arch, geometric detailing, minaret emblem and wordmark are drawn locally,
 * so the launch screen does not depend on a network image or WebView content.
 */
class RoyalEmeraldSplashView(context: Context) : View(context) {
    private val deep = Color.rgb(5, 31, 25)
    private val emerald = Color.rgb(11, 48, 40)
    private val gold = Color.rgb(218, 177, 91)
    private val paleGold = Color.rgb(246, 229, 188)
    private val turquoise = Color.rgb(42, 187, 211)
    private val white = Color.rgb(250, 247, 235)
    private var progress = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arch = Path()
    private val archMeasure = PathMeasure()
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1750L
        interpolator = DecelerateInterpolator()
        addUpdateListener {
            progress = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        animator.start()
        contentDescription = "YourIslam — Connect to your Masjid"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val scale = min(w / 420f, h / 760f)
        val cx = w / 2f
        canvas.drawColor(deep)
        paint.shader = LinearGradient(0f, 0f, w, h, intArrayOf(deep, emerald, deep), null, Shader.TileMode.CLAMP)
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = RadialGradient(cx, h * .48f, w * .72f,
            intArrayOf(Color.argb(90, 28, 103, 76), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        drawGeometry(canvas, w, h, scale, (progress * 2.1f).coerceAtMost(1f))
        drawArch(canvas, cx, h, scale)
        drawMinaret(canvas, cx, h, scale)
        drawWordmark(canvas, cx, h, scale)
    }

    private fun drawGeometry(canvas: Canvas, w: Float, h: Float, s: Float, alpha: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.1f * s
        paint.color = Color.argb((alpha * 34).toInt(), Color.red(gold), Color.green(gold), Color.blue(gold))
        val spacing = 54f * s
        val radius = 22f * s
        for (y in -1..(h / spacing).toInt() + 1) {
            for (x in -1..(w / spacing).toInt() + 1) {
                val px = x * spacing + if (y % 2 == 0) 0f else spacing / 2f
                val py = y * spacing
                val path = Path().apply {
                    moveTo(px, py - radius)
                    lineTo(px + radius, py)
                    lineTo(px, py + radius)
                    lineTo(px - radius, py)
                    close()
                }
                canvas.drawPath(path, paint)
                canvas.drawCircle(px, py, radius * .48f, paint)
            }
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawArch(canvas: Canvas, cx: Float, h: Float, s: Float) {
        val top = h * .17f
        val bottom = h * .69f
        val half = 174f * s
        arch.reset()
        arch.moveTo(cx - half, bottom)
        arch.lineTo(cx - half, h * .43f)
        arch.cubicTo(cx - half, h * .36f, cx - 116f * s, h * .32f, cx - 78f * s, h * .29f)
        arch.quadTo(cx, top, cx + 78f * s, h * .29f)
        arch.cubicTo(cx + 116f * s, h * .32f, cx + half, h * .36f, cx + half, h * .43f)
        arch.lineTo(cx + half, bottom)
        archMeasure.setPath(arch, false)
        val visible = archMeasure.length * ((progress - .08f) / .52f).coerceIn(0f, 1f)
        val segment = Path()
        archMeasure.getSegment(0f, visible, segment, true)

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = 5f * s
        paint.color = gold
        paint.setShadowLayer(18f * s, 0f, 0f, Color.argb(150, 226, 177, 75))
        canvas.drawPath(segment, paint)
        paint.clearShadowLayer()
        paint.strokeWidth = 1.3f * s
        paint.color = paleGold
        canvas.drawPath(segment, paint)

        if (progress > .55f) {
            val a = ((progress - .55f) / .3f).coerceIn(0f, 1f)
            paint.color = Color.argb((a * 95).toInt(), Color.red(gold), Color.green(gold), Color.blue(gold))
            paint.strokeWidth = 1f * s
            for (i in 0..8) {
                val yy = h * (.35f + i * .025f)
                val span = (34f + i * 9f) * s
                canvas.drawLine(cx - span, yy, cx + span, yy, paint)
                canvas.drawLine(cx - span, yy, cx - span + 12f * s, yy + 10f * s, paint)
                canvas.drawLine(cx + span, yy, cx + span - 12f * s, yy + 10f * s, paint)
            }
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawMinaret(canvas: Canvas, cx: Float, h: Float, s: Float) {
        val reveal = ((progress - .46f) / .34f).coerceIn(0f, 1f)
        if (reveal <= 0f) return
        val save = canvas.save()
        val baseY = h * .535f
        val iconScale = (.72f + .28f * reveal) * s
        canvas.translate(cx, baseY)
        canvas.scale(iconScale, iconScale)
        paint.alpha = (reveal * 255).toInt()
        paint.color = turquoise
        paint.style = Paint.Style.FILL
        val body = Path().apply {
            moveTo(-37f, 0f); lineTo(-37f, -110f); quadTo(-37f, -145f, 0f, -163f)
            quadTo(37f, -145f, 37f, -110f); lineTo(37f, 0f); close()
        }
        paint.setShadowLayer(16f, 0f, 0f, Color.argb((reveal * 150).toInt(), 33, 184, 203))
        canvas.drawPath(body, paint)
        paint.clearShadowLayer()
        paint.color = paleGold
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawPath(body, paint)
        paint.style = Paint.Style.FILL
        paint.color = white
        val spire = Path().apply {
            moveTo(0f, -147f); lineTo(-9f, -126f); lineTo(-5f, -105f)
            lineTo(-23f, -77f); lineTo(-9f, -70f); lineTo(0f, -91f)
            lineTo(9f, -70f); lineTo(23f, -77f); lineTo(5f, -105f)
            lineTo(9f, -126f); close()
        }
        canvas.drawPath(spire, paint)
        paint.color = gold
        canvas.drawRoundRect(-28f, -5f, 28f, 3f, 3f, 3f, paint)
        paint.alpha = 255
        canvas.restoreToCount(save)
    }

    private fun drawWordmark(canvas: Canvas, cx: Float, h: Float, s: Float) {
        val reveal = ((progress - .68f) / .28f).coerceIn(0f, 1f)
        if (reveal <= 0f) return
        paint.alpha = (reveal * 255).toInt()
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create("serif", Typeface.BOLD)
        paint.textSize = 54f * s
        paint.color = gold
        paint.setShadowLayer(8f * s, 0f, 2f * s, Color.argb(130, 218, 177, 91))
        canvas.drawText("YourIslam", cx, h * .64f, paint)
        paint.clearShadowLayer()
        paint.typeface = Typeface.create("serif", Typeface.ITALIC)
        paint.textSize = 22f * s
        paint.color = paleGold
        canvas.drawText("Connect to your Masjid", cx, h * .685f, paint)

        val lineY = h * .725f
        paint.color = gold
        paint.strokeWidth = 1.4f * s
        canvas.drawLine(cx - 90f * s, lineY, cx - 13f * s, lineY, paint)
        canvas.drawLine(cx + 13f * s, lineY, cx + 90f * s, lineY, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f * s
        val rosette = Path().apply {
            moveTo(cx, lineY - 10f * s); lineTo(cx + 9f * s, lineY)
            lineTo(cx, lineY + 10f * s); lineTo(cx - 9f * s, lineY); close()
        }
        canvas.drawPath(rosette, paint)
        paint.style = Paint.Style.FILL
        paint.alpha = 255
    }
}
