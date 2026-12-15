package com.orbittouch.overlay

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.format.DateFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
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
    private val onExpandChanged: (Boolean) -> Unit = {},
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()
    private fun screenWidth(): Int = context.resources.displayMetrics.widthPixels

    private var current: GlimpsePreview? = null
    private var attached = false
    private var expanded = false

    // Samsung-style compact pop-up: a pill with a round app icon, the sender in bold and the
    // message on one line, and a chevron that expands it to show the whole message.
    private val icon = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(dp(32), dp(32))
        scaleType = ImageView.ScaleType.CENTER_CROP
        outlineProvider = ViewOutlineProvider.BACKGROUND
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
        clipToOutline = true
    }
    private val line = TextView(context).apply {
        setTextColor(Color.WHITE)
        textSize = 14f
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { marginStart = dp(10) }
    }
    private val chevron = ImageView(context).apply {
        setImageDrawable(GlyphDrawable(CHEVRON_DOWN, Color.argb(200, 255, 255, 255)))
        layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(4) }
        setPadding(dp(4), dp(4), dp(4), dp(4))
    }
    private val pill = GradientDrawable().apply {
        cornerRadius = dp(28).toFloat()
        setColor(Color.argb(242, 52, 52, 58))
    }

    private val root = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(7), dp(10), dp(7))
        background = pill
        elevation = dp(6).toFloat()
        addView(icon)
        addView(line)
        addView(chevron)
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
        y = statusBarHeight() + dp(4)
        horizontalMargin = 0f
        setTitle("OrbitTouchGlimpseCard")
    }

    private val frame = android.widget.FrameLayout(context).apply {
        setPadding(dp(14), 0, dp(14), 0)
        clipToPadding = false
        clipChildren = false
        addView(
            root,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL,
            ),
        )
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
        // Recompute width dynamically so rotation or resolution changes stay accurate.
        line.maxWidth = (screenWidth() * MAX_WIDTH_FRACTION).roundToInt() - dp(8 + 32 + 10 + 4 + 28 + 10)
        expanded = false
        render()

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

    /** Collapsed: "Sender  message" on one line. Expanded: sender, then the whole message. */
    private fun render() {
        val p = current ?: return
        val rawHead = p.title?.takeIf { it.isNotBlank() } ?: p.appLabel
        val head = if (expanded) rawHead else rawHead.replace('\n', ' ')
        val text = p.text?.takeIf { it.isNotBlank() }?.let {
            if (expanded) it else it.replace('\n', ' ')
        }
        val sb = SpannableStringBuilder()
        sb.append(head, StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (text != null) sb.append(if (expanded) "\n" else "  ").append(text)
        if (expanded) {
            val time = DateFormat.getTimeFormat(context).format(Date(p.postTime))
            val footer = if (rawHead == p.appLabel) time else "${p.appLabel} · $time"
            sb.append("\n")
            sb.append(
                footer,
                ForegroundColorSpan(Color.argb(160, 255, 255, 255)),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        line.text = sb
        line.maxLines = if (expanded) 8 else 1
        line.setLineSpacing(if (expanded) dp(2).toFloat() else 0f, 1f)
        chevron.rotation = if (expanded) 180f else 0f
        root.gravity = if (expanded) Gravity.TOP else Gravity.CENTER_VERTICAL
        pill.cornerRadius = dp(if (expanded) 22 else 28).toFloat()
        root.setPadding(dp(8), dp(if (expanded) 10 else 7), dp(10), dp(if (expanded) 12 else 7))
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
            // Ignore touches once the card is already dismissing so we don't cancel detach().
            if (current == null) return false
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
                    val pad = dp(8)
                    val hitChevron = e.x >= chevron.left - pad && e.x <= chevron.right + pad &&
                        e.y >= chevron.top - pad && e.y <= chevron.bottom + pad
                    when {
                        !moved && hitChevron -> {
                            expanded = !expanded
                            render()
                            onExpandChanged(expanded)
                        }
                        !moved -> current?.let(onOpen)
                        abs(dx) > v.width / 3f -> {
                            val off = screenWidth().toFloat()
                            root.animate().translationX(if (dx > 0) off else -off)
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

private const val MAX_WIDTH_FRACTION = 0.74f
private const val CHEVRON_DOWN = "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6 -6,-6z"
