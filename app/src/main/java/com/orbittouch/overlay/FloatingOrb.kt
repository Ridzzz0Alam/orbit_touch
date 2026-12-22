package com.orbittouch.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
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

private const val TAG = "OrbitTouch"

/** How the orb looks and which touches it listens for. */
data class OrbTouchConfig(
    val sizeDp: Int,
    val idleAlpha: Float,
    val fadeDelayMs: Long,
    val doubleTapEnabled: Boolean,
    val doubleTapWindowMs: Long,
    val longPressEnabled: Boolean,
)

/**
 * The floating orb: draggable, snaps to the nearest side edge, fades when idle.
 * Reports single tap, double tap and long press. Must be created from an AccessibilityService
 * context so TYPE_ACCESSIBILITY_OVERLAY works without the "draw over other apps" permission.
 */
class FloatingOrb(
    private val context: Context,
    private val windowManager: WindowManager,
    private var config: OrbTouchConfig,
    private val onSingleTap: () -> Unit,
    private val onDoubleTap: () -> Unit,
    private val onLongPress: () -> Unit,
    /** Where it starts: right edge or not, and its top in pixels (-1 = default spot). */
    private val startOnRight: Boolean = false,
    private val initialY: Int = -1,
    /** Called once after the user drops the orb: which edge it snapped to and its top in pixels. */
    private val onMoved: (onRight: Boolean, y: Int) -> Unit = { _, _ -> },
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private var size = dp(config.sizeDp)
    private val edgeMargin = dp(4)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
    private val handler = Handler(Looper.getMainLooper())

    // With double tap on, a single tap waits for the double-tap window; a second tap cancels it.
    private val singleTapRunnable = Runnable {
        if (config.doubleTapEnabled) Log.d(TAG, "Single tap: no second touch within ${config.doubleTapWindowMs} ms")
        onSingleTap()
    }
    private val longPressRunnable = Runnable {
        longPressFired = true
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        view.scaleX = 1f
        view.scaleY = 1f
        onLongPress()
    }

    private val view = OrbView(context).apply {
        contentDescription = "Orbit Touch menu"
    }

    private val params = WindowManager.LayoutParams(
        size,
        size,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        x = edgeMargin
        y = if (initialY >= 0) initialY else dp(320)
    }

    private var snapAnimator: ValueAnimator? = null

    // Where the user last put it. Only a drag changes these, so rotating the phone and back
    // returns it to the same edge and height.
    private var onRight = startOnRight
    private var homeY = params.y

    private val fadeRunnable = Runnable {
        view.animate().alpha(config.idleAlpha).setDuration(250).start()
    }

    // Touch state
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false
    private var longPressFired = false
    private var secondTap = false // this touch started inside the double-tap window
    private var lastTapUpTime = 0L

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

    /** Temporarily hide (e.g. while the menu is expanded or a screenshot is captured). */
    fun setHidden(hidden: Boolean) {
        view.visibility = if (hidden) View.INVISIBLE else View.VISIBLE
    }

    /** Current orb bounds in screen coordinates, used to morph the menu from/to the orb. */
    fun boundsOnScreen(): Rect = Rect(params.x, params.y, params.x + size, params.y + size)

    /** Brings the orb back at full opacity and starts a fresh idle-fade countdown. */
    fun wakeAndScheduleFade() {
        view.animate().cancel()
        view.alpha = 1f
        scheduleFade()
    }

    /** Applies new settings live: size, idle opacity, fade delay and which touches are used. */
    fun updateConfig(newConfig: OrbTouchConfig) {
        val old = config
        config = newConfig
        if (!newConfig.doubleTapEnabled) handler.removeCallbacks(singleTapRunnable)
        if (newConfig.sizeDp != old.sizeDp) {
            // Keep the orb's centre where it was.
            val newSize = dp(newConfig.sizeDp)
            params.x += (size - newSize) / 2
            params.y += (size - newSize) / 2
            homeY += (size - newSize) / 2
            size = newSize
            params.width = newSize
            params.height = newSize
            if (isShowing) {
                clampToScreen()
                snapToEdge(animate = false)
            }
        }
        // Show the new size/opacity briefly at full strength, then fade with the new settings.
        view.animate().cancel()
        view.alpha = 1f
        scheduleFade()
    }

    /** Call after rotation / screen size change. */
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
                v.scaleX = 0.92f
                v.scaleY = 0.92f
                downRawX = event.rawX
                downRawY = event.rawY
                startX = params.x
                startY = params.y
                dragging = false
                longPressFired = false
                // Like Android's own double-tap detection, the window runs from the first tap's
                // lift to the second tap's touch-down. Waiting for the second lift instead made
                // ordinary double taps miss the window and open the menu.
                secondTap = config.doubleTapEnabled && handler.hasCallbacks(singleTapRunnable)
                if (secondTap) {
                    handler.removeCallbacks(singleTapRunnable)
                    Log.d(TAG, "Double tap: second touch ${event.eventTime - lastTapUpTime} ms after the first")
                } else {
                    val sinceLastTap = event.eventTime - lastTapUpTime
                    if (config.doubleTapEnabled && sinceLastTap < 1000) {
                        Log.d(TAG, "Touch $sinceLastTap ms after the previous tap (too late for the ${config.doubleTapWindowMs} ms double-tap window)")
                    }
                    if (config.longPressEnabled) handler.postDelayed(longPressRunnable, longPressTimeout)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (longPressFired) return true // Long press already acted; ignore the rest.
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && hypot(dx, dy) > touchSlop) {
                    dragging = true
                    handler.removeCallbacks(longPressRunnable)
                    // A tap followed by a drag is not a double tap, and nothing should pop up mid-drag.
                    handler.removeCallbacks(singleTapRunnable)
                }
                if (dragging) {
                    params.x = startX + dx.roundToInt()
                    params.y = startY + dy.roundToInt()
                    clampToScreen()
                }
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                v.scaleX = 1f
                v.scaleY = 1f
                // Touching it mid-snap stopped the animation, so finish the move.
                if (!dragging) snapToEdge(animate = true)
                when {
                    longPressFired -> Unit
                    dragging -> drop()
                    else -> {
                        v.performClick()
                        onTapUp(event.eventTime)
                    }
                }
                scheduleFade()
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                v.scaleX = 1f
                v.scaleY = 1f
                if (dragging) drop() else snapToEdge(animate = true)
                scheduleFade()
            }
        }
        return true
    }

    private fun onTapUp(upTime: Long) {
        when {
            !config.doubleTapEnabled -> onSingleTap() // No double tap configured, so no need to wait.
            secondTap -> {
                secondTap = false
                lastTapUpTime = 0L
                onDoubleTap()
            }
            else -> {
                lastTapUpTime = upTime
                handler.postDelayed(singleTapRunnable, config.doubleTapWindowMs)
            }
        }
    }

    private data class Area(val left: Int, val top: Int, val right: Int, val bottom: Int)

    /** Usable area: full screen minus status/nav bars and cutouts. */
    private fun usableArea(): Area {
        val metrics = windowManager.currentWindowMetrics
        val bounds = metrics.bounds
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
        )
        return Area(
            left = insets.left,
            top = insets.top,
            right = bounds.width() - insets.right - size,
            bottom = bounds.height() - insets.bottom - size,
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
        handler.postDelayed(fadeRunnable, config.fadeDelayMs)
    }

    /** Dark rounded square with three concentric white rings, like the iOS button. */
    private class OrbView(context: Context) : View(context) {
        private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC1C1C1E.toInt()
        }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val corner = w * 0.28f
            canvas.drawRoundRect(0f, 0f, w, h, corner, corner, background)
            val cx = w / 2f
            val cy = h / 2f
            ring.alpha = 60
            canvas.drawCircle(cx, cy, w * 0.36f, ring)
            ring.alpha = 110
            canvas.drawCircle(cx, cy, w * 0.29f, ring)
            ring.alpha = 255
            canvas.drawCircle(cx, cy, w * 0.21f, ring)
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }
}
