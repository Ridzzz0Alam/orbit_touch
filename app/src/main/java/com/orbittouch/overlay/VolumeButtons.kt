package com.orbittouch.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * A floating volume bar with a + and a − button. Drag it anywhere; on release it snaps to the
 * nearest side edge. Tap changes the volume one step, holding keeps changing it. Fades when idle,
 * using the same opacity and delay as the orb. Must be created from the accessibility service
 * context so TYPE_ACCESSIBILITY_OVERLAY works.
 */
class VolumeButtons(
    private val context: Context,
    private val windowManager: WindowManager,
    private var idleAlpha: Float,
    private var fadeDelayMs: Long,
    private val startOnRight: Boolean,
    private val initialY: Int,
    /** Called once after the user drops the bar: which edge it snapped to and its top in pixels. */
    private val onMoved: (onRight: Boolean, y: Int) -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private val audio = context.getSystemService(AudioManager::class.java)
    private val width = dp(48)
    private val height = dp(104)
    private val edgeMargin = dp(4)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val handler = Handler(Looper.getMainLooper())

    private val view = BarView(context).apply {
        contentDescription = "Volume buttons"
    }

    private val params = WindowManager.LayoutParams(
        width,
        height,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        x = edgeMargin
        y = if (initialY >= 0) initialY else dp(180)
    }

    private var snapAnimator: ValueAnimator? = null

    // Where the user last put it. Only a drag changes these, so rotating the phone and back
    // returns it to the same edge and height.
    private var onRight = startOnRight
    private var homeY = params.y

    private val fadeRunnable = Runnable {
        view.animate().alpha(idleAlpha).setDuration(250).start()
    }

    // Touch state
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false
    private var repeated = false
    private var direction = AudioManager.ADJUST_RAISE

    /** Holding a button: first repeat after a short pause, then steadily. */
    private val repeatRunnable = object : Runnable {
        override fun run() {
            repeated = true
            adjust()
            handler.postDelayed(this, REPEAT_MS)
        }
    }

    var isShowing = false
        private set

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (isShowing) return
        view.setOnTouchListener { v, event -> handleTouch(v, event) }
        // Place it before adding: right after addView the view is not attached yet,
        // so updateViewLayout would be skipped.
        val area = usableArea()
        params.x = edgeX(area)
        params.y = params.y.coerceIn(area.top, maxOf(area.top, area.bottom))
        windowManager.addView(view, params)
        isShowing = true
        scheduleFade()
    }

    fun remove() {
        handler.removeCallbacksAndMessages(null)
        snapAnimator?.cancel()
        if (isShowing) {
            windowManager.removeViewImmediate(view)
            isShowing = false
        }
    }

    fun setHidden(hidden: Boolean) {
        if (hidden) handler.removeCallbacks(repeatRunnable)
        view.visibility = if (hidden) View.INVISIBLE else View.VISIBLE
    }

    /** Follows the orb's idle opacity and fade delay. */
    fun updateFade(newIdleAlpha: Float, newFadeDelayMs: Long) {
        idleAlpha = newIdleAlpha
        fadeDelayMs = newFadeDelayMs
        view.animate().cancel()
        view.alpha = 1f
        scheduleFade()
    }

    fun onScreenChanged() {
        if (!isShowing) return
        params.y = homeY
        clampToScreen()
        snapToEdge(animate = false)
    }

    private fun handleTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snapAnimator?.cancel()
                handler.removeCallbacks(fadeRunnable)
                v.animate().cancel()
                v.alpha = 1f
                downRawX = event.rawX
                downRawY = event.rawY
                startX = params.x
                startY = params.y
                dragging = false
                repeated = false
                val plus = event.y < v.height / 2f
                direction = if (plus) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                view.highlighted = if (plus) BarView.PLUS else BarView.MINUS
                handler.postDelayed(repeatRunnable, HOLD_DELAY_MS)
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && !repeated && hypot(dx, dy) > touchSlop) {
                    dragging = true
                    handler.removeCallbacks(repeatRunnable)
                    view.highlighted = BarView.NONE
                }
                if (dragging) {
                    params.x = startX + dx.roundToInt()
                    params.y = startY + dy.roundToInt()
                    clampToScreen()
                }
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(repeatRunnable)
                view.highlighted = BarView.NONE
                // Touching it mid-snap stopped the animation, so finish the move.
                if (!dragging) snapToEdge(animate = true)
                when {
                    dragging -> drop()
                    !repeated -> {
                        v.performClick()
                        adjust()
                    }
                }
                scheduleFade()
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(repeatRunnable)
                view.highlighted = BarView.NONE
                if (dragging) drop() else snapToEdge(animate = true)
                scheduleFade()
            }
        }
        return true
    }

    /** Same as the hardware keys: changes whatever is playing, otherwise the ringer. */
    private fun adjust() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        audio.adjustSuggestedStreamVolume(
            direction,
            AudioManager.USE_DEFAULT_STREAM_TYPE,
            AudioManager.FLAG_SHOW_UI,
        )
    }

    private data class Area(val left: Int, val top: Int, val right: Int, val bottom: Int)

    /** Full screen minus status/nav bars and cutouts. */
    private fun usableArea(): Area {
        val metrics = windowManager.currentWindowMetrics
        val bounds = metrics.bounds
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
        )
        return Area(
            left = insets.left,
            top = insets.top,
            right = bounds.width() - insets.right - width,
            bottom = bounds.height() - insets.bottom - height,
        )
    }

    private fun clampToScreen() {
        val area = usableArea()
        params.x = params.x.coerceIn(area.left, maxOf(area.left, area.right))
        params.y = params.y.coerceIn(area.top, maxOf(area.top, area.bottom))
        updateLayout()
    }

    /** The user let go after a drag: the nearer side edge becomes its new place. */
    private fun drop() {
        val area = usableArea()
        onRight = params.x >= (area.left + area.right) / 2
        homeY = params.y
        snapToEdge(animate = true)
        onMoved(onRight, homeY)
    }

    private fun edgeX(area: Area): Int =
        if (onRight) area.right - edgeMargin else area.left + edgeMargin

    /** Moves to the edge it belongs to. */
    private fun snapToEdge(animate: Boolean) {
        val target = edgeX(usableArea())
        snapAnimator?.cancel()
        if (params.x == target) return
        if (!animate) {
            params.x = target
            updateLayout()
            return
        }
        snapAnimator = ValueAnimator.ofInt(params.x, target).apply {
            duration = 260
            interpolator = OvershootInterpolator(1.1f)
            addUpdateListener {
                params.x = it.animatedValue as Int
                updateLayout()
            }
            start()
        }
    }

    private fun updateLayout() {
        if (isShowing && view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun scheduleFade() {
        handler.removeCallbacks(fadeRunnable)
        handler.postDelayed(fadeRunnable, fadeDelayMs)
    }

    /** Dark pill like the orb, with a gray + disc on top and a − disc below. */
    private class BarView(context: Context) : View(context) {
        private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC1C1C1E.toInt()
        }
        // Same soft white as the orb's outer ring, so the bar reads the same gray as the orb.
        private val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 60
        }
        private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
        }

        var highlighted = NONE
            set(value) {
                if (field != value) {
                    field = value
                    invalidate()
                }
            }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val corner = w / 2f
            canvas.drawRoundRect(0f, 0f, w, h, corner, corner, background)

            val half = h / 2f
            val cx = w / 2f
            val plusY = half / 2f
            val minusY = half + half / 2f
            val r = w * 0.40f
            disc.alpha = if (highlighted == PLUS) 130 else 60
            canvas.drawCircle(cx, plusY, r, disc)
            disc.alpha = if (highlighted == MINUS) 130 else 60
            canvas.drawCircle(cx, minusY, r, disc)

            divider.strokeWidth = w * 0.03f
            canvas.drawLine(w * 0.3f, half, w * 0.7f, half, divider)

            val arm = w * 0.18f
            glyph.strokeWidth = w * 0.07f
            canvas.drawLine(cx - arm, plusY, cx + arm, plusY, glyph)
            canvas.drawLine(cx, plusY - arm, cx, plusY + arm, glyph)
            canvas.drawLine(cx - arm, minusY, cx + arm, minusY, glyph)
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        companion object {
            const val NONE = 0
            const val PLUS = 1
            const val MINUS = 2
        }
    }

    private companion object {
        const val HOLD_DELAY_MS = 400L
        const val REPEAT_MS = 120L
    }
}
