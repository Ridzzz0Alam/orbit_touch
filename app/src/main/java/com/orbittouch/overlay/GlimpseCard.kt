package com.orbittouch.overlay

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

/** What the Glimpse card shows for one notification. */
data class GlimpsePreview(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String?,
    val text: String?,
    val postTime: Long,
    val contentIntent: PendingIntent?,
    val autoCancel: Boolean,
)

/**
 * The Glimpse preview card: a small dark card near the top of the lock screen showing the app,
 * title and text of the notification that woke the screen. Tap opens the notification (Android
 * asks to unlock first), swipe sideways or up dismisses it. Created from the accessibility
 * service so TYPE_ACCESSIBILITY_OVERLAY works over the lock screen.
 */
@SuppressLint("ClickableViewAccessibility")
class GlimpseCard(
    private val context: Context,
    private val wm: WindowManager,
    private val onOpen: (GlimpsePreview) -> Unit,
    private val onDismiss: () -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private var current: GlimpsePreview? = null
    private var attached = false

    private val icon = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
    }
    private val appName = TextView(context).apply {
        setTextColor(Color.argb(170, 255, 255, 255))
        textSize = 12f
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    private val title = TextView(context).apply {
        setTextColor(Color.WHITE)
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    private val body = TextView(context).apply {
        setTextColor(Color.argb(220, 255, 255, 255))
        textSize = 14f
        maxLines = 3
        ellipsize = TextUtils.TruncateAt.END
    }

    private val root = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = GradientDrawable().apply {
            cornerRadius = dp(24).toFloat()
            setColor(Color.rgb(28, 28, 30)) // opaque, so the lock screen clock can't show through
            setStroke(dp(1), Color.argb(40, 255, 255, 255))
        }
        elevation = dp(8).toFloat()
        addView(icon)
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), 0, 0, 0)
                addView(appName)
                addView(title)
                addView(body)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        setOnTouchListener(SwipeOrTap())
    }

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        // Just below the status bar, above where most lock screens put the clock.
        y = statusBarHeight() + dp(8)
        horizontalMargin = 0f
        setTitle("OrbitTouchGlimpseCard")
    }

    private val frame = android.widget.FrameLayout(context).apply {
        setPadding(dp(14), 0, dp(14), 0)
        clipToPadding = false
        clipChildren = false
        addView(root)
    }

    val isShowing: Boolean get() = attached

    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    private fun statusBarHeight(): Int {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else dp(28)
    }

    fun show(preview: GlimpsePreview, appIcon: Drawable?) {
        current = preview
        icon.setImageDrawable(appIcon)
        appName.text = buildString {
            append(preview.appLabel)
            append(" · ")
            append(DateFormat.getTimeFormat(context).format(Date(preview.postTime)))
        }
        title.text = preview.title.orEmpty()
        title.visibility = if (preview.title.isNullOrBlank()) View.GONE else View.VISIBLE
        body.text = preview.text.orEmpty()
        body.visibility = if (preview.text.isNullOrBlank()) View.GONE else View.VISIBLE

        root.animate().cancel()
        if (!attached) {
            try {
                wm.addView(frame, params)
                attached = true
            } catch (e: RuntimeException) {
                android.util.Log.w("OrbitTouch", "Glimpse card could not be shown", e)
                return
            }
            root.alpha = 0f
            root.translationY = -dp(24).toFloat()
            root.translationX = 0f
        }
        // Clear any pending detach() from a previous hide() or swipe-dismiss animation.
        root.animate().withEndAction(null).alpha(1f).translationY(0f).translationX(0f)
            .setDuration(220).setInterpolator(DecelerateInterpolator()).start()
    }

    fun hide(animate: Boolean = true) {
        if (!attached) return
        current = null
        if (!animate) {
            detach()
            return
        }
        root.animate().alpha(0f).translationY(-dp(20).toFloat()).setDuration(160)
            .withEndAction { detach() }.start()
    }

    private fun detach() {
        root.animate().cancel()
        if (attached) {
            runCatching { wm.removeView(frame) }
            attached = false
        }
    }

    /** Tap = open, horizontal or upward swipe = dismiss; anything else snaps back. */
    private inner class SwipeOrTap : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var moved = false
        private val slop = dp(10)

        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; moved = false
                    root.animate().cancel()
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) moved = true
                    root.translationX = dx
                    root.translationY = dy.coerceAtMost(0f)
                    root.alpha = (1f - abs(dx) / (v.width.coerceAtLeast(1))).coerceIn(0.3f, 1f)
                }
                MotionEvent.ACTION_UP -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    when {
                        !moved -> current?.let(onOpen)
                        abs(dx) > v.width / 3f -> {
                            root.animate().translationX(if (dx > 0) v.width.toFloat() else -v.width.toFloat())
                                .alpha(0f).setDuration(150).withEndAction { detach() }.start()
                            current = null
                            onDismiss()
                        }
                        dy < -dp(40) -> {
                            hide()
                            onDismiss()
                        }
                        else -> root.animate().withEndAction(null).translationX(0f).translationY(0f).alpha(1f)
                            .setDuration(150).start()
                    }
                }
                MotionEvent.ACTION_CANCEL ->
                    root.animate().withEndAction(null).translationX(0f).translationY(0f).alpha(1f)
                        .setDuration(150).start()
            }
            return true
        }
    }
}
