package com.orbittouch.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-screen transparent overlay hosting a frosted dark rounded-square panel in the style of
 * iPhone's AssistiveTouch, placed beside the orb (its side of the screen, its height) so it can be
 * used one-handed.
 *
 * - Morphs smoothly out of the floating orb's screen position on open and collapses back into it
 *   on close (with instant removal when needed for screenshots, gestures, or rotation).
 * - iOS-style radial ring (see [RadialLayout]): 1–8 around a circle, 9–12 with the fifth entry in
 *   the centre; the Device submenu has a centred Back button.
 */
class MenuPanel(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onEntry: (MenuEntry) -> Unit,
    /** Current main-menu entries, read each time the menu opens so edits from settings apply. */
    private val layoutProvider: () -> List<MenuEntry>,
    /** Current orb bounds in screen pixels, used to morph smoothly from/to the orb. */
    private val orbBoundsProvider: () -> Rect?,
    /** Notified when the panel becomes visible or finishes disappearing, so the orb hides/shows. */
    private val onVisibilityChanged: (visible: Boolean) -> Unit,
) {
    private enum class Page { MAIN, DEVICE }

    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()
    private fun dp(value: Float): Int = (value * density).roundToInt()

    private val openInterpolator = PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f)
    private val closeInterpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)

    private lateinit var panel: FrameLayout
    private lateinit var content: FrameLayout
    private val root: FrameLayout = buildRoot()

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    private var targetWidth = 0
    private var targetHeight = 0
    private var dismissing = false
    /** Tile size of the ring being built; sizes each tile's icon and label. */
    private var cellDp = 76f

    var isShowing = false
        private set

    fun show() = open(Page.MAIN)

    /** Opens straight on the Device submenu, or switches to it if the menu is already open. */
    fun showDevice() = open(Page.DEVICE)

    private fun open(page: Page) {
        val wasAlreadyOpen = isShowing && !dismissing
        panel.animate().cancel()
        content.animate().cancel()
        dismissing = false

        fillContent(page)
        val orb = orbBoundsProvider()
        placeNearOrb(orb)

        if (wasAlreadyOpen) {
            // Stay anchored in place like iOS AssistiveTouch; cross-zoom the inner icons.
            content.alpha = 0f
            content.scaleX = 0.88f
            content.scaleY = 0.88f
            content.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(170)
                .setInterpolator(openInterpolator)
                .start()
            return
        }

        if (!isShowing) {
            windowManager.addView(root, params)
            isShowing = true
            onVisibilityChanged(true)
        }

        panel.pivotX = targetWidth / 2f
        panel.pivotY = targetHeight / 2f

        if (orb != null && targetWidth > 0 && targetHeight > 0) {
            panel.translationX = orb.exactCenterX() - panelCenterX()
            panel.translationY = orb.exactCenterY() - panelCenterY()
            panel.scaleX = (orb.width().toFloat() / targetWidth).coerceIn(0.14f, 1f)
            panel.scaleY = (orb.height().toFloat() / targetHeight).coerceIn(0.14f, 1f)
            panel.alpha = 0.92f
        } else {
            panel.translationX = 0f
            panel.translationY = 0f
            panel.scaleX = 0.78f
            panel.scaleY = 0.78f
            panel.alpha = 0f
        }

        content.alpha = 0f
        content.scaleX = 0.92f
        content.scaleY = 0.92f

        panel.animate()
            .translationX(0f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(240)
            .setInterpolator(openInterpolator)
            .setListener(null)
            .start()

        content.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(45)
            .setDuration(180)
            .setInterpolator(openInterpolator)
            .start()
    }

    /**
     * Dismisses the menu. Pass [animate] = false when the screen must be clean immediately
     * (e.g. screenshot, gesture replay, rotation, or screen off).
     */
    fun dismiss(animate: Boolean = false) {
        if (!isShowing) return
        if (!animate) {
            finishDismiss()
            return
        }
        if (dismissing) return
        dismissing = true

        panel.animate().cancel()
        content.animate().cancel()

        val orb = orbBoundsProvider()
        panel.pivotX = targetWidth / 2f
        panel.pivotY = targetHeight / 2f

        content.animate()
            .alpha(0f)
            .setStartDelay(0)
            .setDuration(85)
            .start()

        val anim = panel.animate()
            .setDuration(190)
            .setInterpolator(closeInterpolator)

        if (orb != null && targetWidth > 0 && targetHeight > 0) {
            anim
                .translationX(orb.exactCenterX() - panelCenterX())
                .translationY(orb.exactCenterY() - panelCenterY())
                .scaleX((orb.width().toFloat() / targetWidth).coerceIn(0.14f, 1f))
                .scaleY((orb.height().toFloat() / targetHeight).coerceIn(0.14f, 1f))
                .alpha(0.85f)
        } else {
            anim
                .scaleX(0.82f)
                .scaleY(0.82f)
                .alpha(0f)
        }

        anim.setListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (dismissing) finishDismiss()
            }
        }).start()
    }

    private fun finishDismiss() {
        dismissing = false
        if (!isShowing) return
        isShowing = false
        panel.animate().setListener(null).cancel()
        content.animate().cancel()
        windowManager.removeViewImmediate(root)
        onVisibilityChanged(false)
    }

    private fun buildRoot(): FrameLayout {
        val inner = FrameLayout(context)
        content = inner

        val container = FrameLayout(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xF524252B.toInt(), 0xF518191E.toInt()),
            ).apply {
                cornerRadius = dp(34).toFloat()
                setStroke(dp(1), 0x2EFFFFFF)
            }
            elevation = dp(20).toFloat()
            clipToOutline = true
            isClickable = true // swallow taps so they don't close the menu
            addView(
                inner,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        panel = container

        return FrameLayout(context).apply {
            // Keep the app behind crisp and un-dimmed, matching iPhone AssistiveTouch.
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { dismiss(animate = true) }
            addView(
                container,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.START,
                ),
            )
        }
    }

    /** Rebuilt on every open: cheap (at most 12 cells) and picks up renamed apps/gestures. */
    private fun fillContent(page: Page) {
        content.removeAllViews()
        when (page) {
            Page.MAIN -> {
                val entries = layoutProvider().filter { it.isAvailable(context) }
                fillRadial(entries.size) { index, centre ->
                    val e = entries[index]
                    buildCell(e.label(context), iconFor(e), centerHighlight = centre) { onEntry(e) }
                }
            }

            Page.DEVICE -> {
                // Back in the centre, the device controls ringed around it.
                val actions = OrbAction.DEVICE_LAYOUT
                val back = minOf(RadialLayout.CENTER_INDEX, actions.size)
                val items = actions.toMutableList<OrbAction?>().apply { add(back, null) }
                fillRadial(items.size) { index, _ ->
                    val action = items[index]
                    if (action == null) {
                        buildCell(
                            "Back",
                            GlyphDrawable(OrbAction.BACK.pathData, Color.WHITE),
                            centerHighlight = true,
                        ) { open(Page.MAIN) }
                    } else {
                        val entry = MenuEntry.Action(action)
                        buildCell(action.label, GlyphDrawable(action.pathData, Color.WHITE)) {
                            onEntry(entry)
                        }
                    }
                }
            }
        }
    }

    /**
     * iPhone AssistiveTouch ring for [count] items (see [RadialLayout]); [cellFor] builds the view
     * for an item index, told whether it sits in the centre.
     */
    private fun fillRadial(count: Int, cellFor: (index: Int, centre: Boolean) -> View) {
        val spec = RadialLayout.forCount(count)
        val full = dp(spec.panelDp)
        val bounds = windowManager.currentWindowMetrics.bounds
        // Never larger than its natural size; shrunk only if the screen is too narrow for it.
        val size = min(full, min(bounds.width(), bounds.height()) - dp(16f))
        setPanelSize(size, size)

        val scale = size.toFloat() / full
        val cellSize = (dp(spec.cellDp) * scale).roundToInt()
        cellDp = cellSize / density
        val radius = dp(spec.ringRadiusDp) * scale
        val cx = size / 2f
        val cy = size / 2f

        spec.centerIndex?.let { addRadialCell(cellFor(it, true), cx, cy, cellSize) }
        val step = (2.0 * PI) / spec.ringIndices.size.coerceAtLeast(1)
        spec.ringIndices.forEachIndexed { pos, index ->
            val angle = -PI / 2.0 + pos * step
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            addRadialCell(cellFor(index, false), x, y, cellSize)
        }
    }

    private fun addRadialCell(cell: View, centerX: Float, centerY: Float, cellSize: Int) {
        content.addView(
            cell,
            FrameLayout.LayoutParams(cellSize, cellSize).apply {
                gravity = Gravity.TOP or Gravity.START
                leftMargin = (centerX - cellSize / 2f).roundToInt()
                topMargin = (centerY - cellSize / 2f).roundToInt()
            },
        )
    }

    private fun setPanelSize(width: Int, height: Int) {
        targetWidth = width
        targetHeight = height
        val lp = panel.layoutParams as FrameLayout.LayoutParams
        if (lp.width != width || lp.height != height) {
            lp.width = width
            lp.height = height
            panel.layoutParams = lp
        }
    }

    /**
     * Puts the panel beside the orb for one-handed use: on the orb's side of the screen, centred on
     * the orb's height, kept clear of the status and navigation bars. Centred if the orb is unknown.
     */
    private fun placeNearOrb(orb: Rect?) {
        val metrics = windowManager.currentWindowMetrics
        val screen = metrics.bounds
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
        )
        val margin = dp(8)
        val minLeft = insets.left + margin
        val maxLeft = (screen.width() - insets.right - margin - targetWidth).coerceAtLeast(minLeft)
        val minTop = insets.top + margin
        val maxTop = (screen.height() - insets.bottom - margin - targetHeight).coerceAtLeast(minTop)

        val left: Int
        val top: Int
        if (orb == null) {
            left = (screen.width() - targetWidth) / 2
            top = (screen.height() - targetHeight) / 2
        } else {
            left = if (orb.exactCenterX() < screen.width() / 2f) minLeft else maxLeft
            top = (orb.exactCenterY() - targetHeight / 2f).roundToInt()
        }
        val lp = panel.layoutParams as FrameLayout.LayoutParams
        val newLeft = left.coerceIn(minLeft, maxLeft)
        val newTop = top.coerceIn(minTop, maxTop)
        if (lp.leftMargin != newLeft || lp.topMargin != newTop) {
            lp.leftMargin = newLeft
            lp.topMargin = newTop
            panel.layoutParams = lp
        }
    }

    private fun panelCenterX(): Float =
        (panel.layoutParams as FrameLayout.LayoutParams).leftMargin + targetWidth / 2f

    private fun panelCenterY(): Float =
        (panel.layoutParams as FrameLayout.LayoutParams).topMargin + targetHeight / 2f

    private fun iconFor(entry: MenuEntry): Drawable = when (entry) {
        is MenuEntry.Action -> GlyphDrawable(entry.action.pathData, Color.WHITE)
        is MenuEntry.Gesture -> GlyphDrawable(MenuEntry.GESTURE_PATH, Color.WHITE)
        is MenuEntry.App -> try {
            context.packageManager.getApplicationIcon(entry.packageName)
        } catch (_: Exception) {
            GlyphDrawable(OrbAction.HOME.pathData, Color.WHITE)
        }
    }

    private fun buildCell(
        label: String,
        icon: Drawable,
        centerHighlight: Boolean = false,
        onClick: () -> Unit,
    ): View {
        val mask = GradientDrawable().apply {
            cornerRadius = dp(38).toFloat()
            setColor(Color.WHITE)
        }
        val tile = RadialLayout.tile(cellDp)
        val iconDiscSize = dp(tile.discDp)
        val iconSize = dp(tile.iconDp)

        val iconHolder = FrameLayout(context).apply {
            if (centerHighlight) {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0x22FFFFFF)
                    setStroke(dp(1), 0x44FFFFFF)
                }
            } else {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0x14FFFFFF)
                }
            }
            addView(
                ImageView(context).apply {
                    setImageDrawable(icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER),
            )
        }

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = RippleDrawable(ColorStateList.valueOf(0x38FFFFFF), null, mask)
            isClickable = true
            contentDescription = label.replace('\n', ' ')
            setOnClickListener { onClick() }

            addView(iconHolder, LinearLayout.LayoutParams(iconDiscSize, iconDiscSize))
            addView(
                TextView(context).apply {
                    text = label
                    setTextColor(0xF0FFFFFF.toInt())
                    // dp, not sp: the tile has a fixed size, so the label must too.
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, tile.textDp)
                    includeFontPadding = false
                    lineHeight = dp(tile.lineDp)
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    topMargin = dp(tile.gapDp)
                },
            )
        }
    }
}
