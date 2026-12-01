package com.orbittouch.overlay

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.core.graphics.PathParser

/** Draws a 24x24 SVG-style path scaled to its bounds. Used for the menu icons. */
class GlyphDrawable(pathData: String, color: Int) : Drawable() {

    private val source: Path = PathParser.createPathFromPathData(pathData)
    private val scaled = Path()
    private val matrix = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    override fun onBoundsChange(bounds: Rect) {
        matrix.setScale(bounds.width() / 24f, bounds.height() / 24f)
        matrix.postTranslate(bounds.left.toFloat(), bounds.top.toFloat())
        scaled.reset()
        source.transform(matrix, scaled)
        scaled.fillType = Path.FillType.EVEN_ODD
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(scaled, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
