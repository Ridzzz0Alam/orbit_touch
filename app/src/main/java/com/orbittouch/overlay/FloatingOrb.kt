package com.orbittouch.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * The floating orb: draggable, snaps to the nearest side edge, fades when idle.
 * Must be created from an AccessibilityService context so TYPE_ACCESSIBILITY_OVERLAY works
 * without the "draw over other apps" permission.
 */
class FloatingOrb(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onTap: () -> Unit,
    private val onDoubleTap: () -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private val size = dp(56)
    private val edgeMargin = dp(4)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val handler = Handler(Looper.getMainLooper())

    // A single tap is delayed by the double-tap timeout; a second tap in that window cancels it.
    private val singleTapRunnable = Runnable { onTap() }

    private val view = OrbView(context).apply {
        contentDescription = "OrbitTouch menu"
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
        y = dp(320)
    }

    private var snapAnimator: ValueAnimator? = null
    private val fadeRunnable = Runnable {
        view.animate().alpha(IDLE_ALPHA).setDuration(250).start()
    }

    // Drag state
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false

    var isShowing = false
        private set

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (isShowing) return
        view.setOnTouchListener { v, event -> handleTouch(v, event) }
        windowManager.addView(view, params)
        isShowing = true
        clampToScreen()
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

    /** Temporarily hide (e.g. so it does not appear in a screenshot). */
    fun setHidden(hidden: Boolean) {
        view.visibility = if (hidden) View.INVISIBLE else View.VISIBLE
    }

    /** Call after rotation / screen size change. */
    fun onScreenChanged() {
        if (!isShowing) return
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
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && hypot(dx, dy) > touchSlop) {
                    dragging = true
                    // A tap followed by a drag is not a double tap, and the menu should not pop up mid-drag.
                    handler.removeCallbacks(singleTapRunnable)
                }
                if (dragging) {
                    params.x = startX + dx.roundToInt()
                    params.y = startY + dy.roundToInt()
                    clampToScreen()
                }
            }

            MotionEvent.ACTION_UP -> {
                v.scaleX = 1f
                v.scaleY = 1f
                if (dragging) {
                    snapToEdge(animate = true)
                } else {
                    v.performClick()
                    if (handler.hasCallbacks(singleTapRunnable)) {
                        handler.removeCallbacks(singleTapRunnable)
                        onDoubleTap()
                    } else {
                        handler.postDelayed(singleTapRunnable, DOUBLE_TAP_WINDOW_MS)
                    }
                }
                scheduleFade()
            }

            MotionEvent.ACTION_CANCEL -> {
                v.scaleX = 1f
                v.scaleY = 1f
                if (dragging) snapToEdge(animate = true)
                scheduleFade()
            }
        }
        return true
    }

    private data class Area(val left: Int, val top: Int, val right: Int, val bottom: Int)

    /** Usable area: full screen minus status/nav bars and cutouts (vertically). */
    private fun usableArea(): Area {
        val metrics = windowManager.currentWindowMetrics
        val bounds = metrics.bounds
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
        )
        return Area(
            left = 0,
            top = insets.top,
            right = bounds.width() - size,
            bottom = bounds.height() - insets.bottom - size,
        )
    }

    private fun clampToScreen() {
        val area = usableArea()
        params.x = params.x.coerceIn(area.left, maxOf(area.left, area.right))
        params.y = params.y.coerceIn(area.top, maxOf(area.top, area.bottom))
        updateLayout()
    }

    private fun snapToEdge(animate: Boolean) {
        val area = usableArea()
        val screenWidth = area.right + size
        val target = if (params.x + size / 2 < screenWidth / 2) {
            area.left + edgeMargin
        } else {
            area.right - edgeMargin
        }
        snapAnimator?.cancel()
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
        handler.postDelayed(fadeRunnable, FADE_DELAY_MS)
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

    companion object {
        private const val IDLE_ALPHA = 0.4f
        private const val FADE_DELAY_MS = 3000L

        /** How long a single tap waits for a second tap. Android's default (300 ms) felt slow. */
        private const val DOUBLE_TAP_WINDOW_MS = 200L
    }
}
