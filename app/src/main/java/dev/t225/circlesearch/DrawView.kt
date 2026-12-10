package dev.t225.circlesearch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

/** Shows the frozen screenshot and lets the user circle / scribble over an area. */
class DrawView(context: Context) : View(context) {

    private val path = Path()
    private val dst = RectF()
    private var minX = 0f
    private var maxX = 0f
    private var minY = 0f
    private var maxY = 0f

    private val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dpf(14f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0x554285F4
    }
    private val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dpf(5f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val dim = Paint().apply { color = 0x66000000 }
    private val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    var bitmap: Bitmap? = null
        set(value) {
            field = value
            path.reset()
            invalidate()
        }

    var onCrop: ((Bitmap) -> Unit)? = null

    private fun dpf(v: Float) = v * resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        val b = bitmap ?: return
        val s = minOf(width.toFloat() / b.width, height.toFloat() / b.height)
        val w = b.width * s
        val h = b.height * s
        dst.set((width - w) / 2f, (height - h) / 2f, (width + w) / 2f, (height + h) / 2f)
        canvas.drawBitmap(b, null, dst, bmpPaint)
        canvas.drawRect(dst, dim)
        canvas.drawPath(path, outer)
        canvas.drawPath(path, inner)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                path.reset()
                path.moveTo(e.x, e.y)
                minX = e.x; maxX = e.x; minY = e.y; maxY = e.y
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                path.lineTo(e.x, e.y)
                extend(e.x, e.y)
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                path.lineTo(e.x, e.y)
                extend(e.x, e.y)
                invalidate()
                finishDrawing()
            }
        }
        return true
    }

    private fun extend(x: Float, y: Float) {
        if (x < minX) minX = x
        if (x > maxX) maxX = x
        if (y < minY) minY = y
        if (y > maxY) maxY = y
    }

    private fun finishDrawing() {
        val b = bitmap ?: return
        if (maxX - minX < dpf(24f) && maxY - minY < dpf(24f)) {
            path.reset()
            invalidate()
            return
        }
        if (dst.width() <= 0f || dst.height() <= 0f) return
        val pad = dpf(16f)
        val l = maxOf(minX - pad, dst.left)
        val t = maxOf(minY - pad, dst.top)
        val r = minOf(maxX + pad, dst.right)
        val bt = minOf(maxY + pad, dst.bottom)
        if (r <= l || bt <= t) return
        val sx = b.width / dst.width()
        val sy = b.height / dst.height()
        val x = ((l - dst.left) * sx).toInt().coerceIn(0, b.width - 1)
        val y = ((t - dst.top) * sy).toInt().coerceIn(0, b.height - 1)
        val w = ((r - l) * sx).toInt().coerceIn(1, b.width - x)
        val h = ((bt - t) * sy).toInt().coerceIn(1, b.height - y)
        onCrop?.invoke(Bitmap.createBitmap(b, x, y, w, h))
    }
}
