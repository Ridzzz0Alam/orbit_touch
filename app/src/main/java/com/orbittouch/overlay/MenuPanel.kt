package com.orbittouch.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.orbittouch.actions.OrbAction
import kotlin.math.roundToInt

/**
 * Full-screen overlay with a dim backdrop and a centred dark panel (3x3 grid).
 * Tapping outside the panel closes it.
 */
class MenuPanel(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onAction: (OrbAction) -> Unit,
    /** Current 3x3 order, read each time the menu opens so edits from settings apply. */
    private val layoutProvider: () -> List<OrbAction>,
) {
    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private lateinit var panel: GridLayout
    private var shownLayout: List<OrbAction> = emptyList()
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

    var isShowing = false
        private set

    fun show() {
        if (isShowing) return
        refreshCells()
        root.alpha = 0f
        panel.scaleX = 0.85f
        panel.scaleY = 0.85f
        windowManager.addView(root, params)
        isShowing = true
        root.animate().alpha(1f).setDuration(150).start()
        panel.animate()
            .scaleX(1f).scaleY(1f)
            .setDuration(200)
            .setInterpolator(OvershootInterpolator(1.2f))
            .start()
    }

    /** Removes immediately so a following action (e.g. screenshot) sees a clean screen. */
    fun dismiss() {
        if (!isShowing) return
        isShowing = false
        root.animate().cancel()
        panel.animate().cancel()
        windowManager.removeViewImmediate(root)
    }

    private fun buildRoot(): FrameLayout {
        val grid = GridLayout(context).apply {
            columnCount = 3
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(28).toFloat()
                setColor(0xF01C1C1E.toInt())
            }
            isClickable = true // swallow taps so they don't close the menu
        }
        panel = grid

        return FrameLayout(context).apply {
            setBackgroundColor(0x40000000)
            setOnClickListener { dismiss() }
            addView(
                grid,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
        }
    }

    /** Rebuilds the 9 cells only when the saved order differs from what is shown. */
    private fun refreshCells() {
        val layout = layoutProvider()
        if (layout == shownLayout) return
        panel.removeAllViews()
        layout.forEach { action ->
            panel.addView(
                buildCell(action),
                GridLayout.LayoutParams().apply {
                    width = dp(88)
                    height = dp(88)
                },
            )
        }
        shownLayout = layout
    }

    private fun buildCell(action: OrbAction): View {
        val mask = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.WHITE)
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, mask)
            isClickable = true
            contentDescription = action.label.replace('\n', ' ')
            setOnClickListener { onAction(action) }

            addView(
                ImageView(context).apply {
                    setImageDrawable(GlyphDrawable(action.pathData, Color.WHITE))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                LinearLayout.LayoutParams(dp(30), dp(30)),
            )
            addView(
                TextView(context).apply {
                    text = action.label
                    setTextColor(Color.WHITE)
                    textSize = 11f
                    gravity = Gravity.CENTER
                    maxLines = 2
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(6) },
            )
        }
    }
}
