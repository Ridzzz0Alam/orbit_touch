package com.orbittouch.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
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
import com.orbittouch.actions.MenuEntry
import com.orbittouch.actions.OrbAction
import kotlin.math.roundToInt

/**
 * Full-screen overlay with a dim backdrop and a centred dark panel. Shows either the main menu
 * (1-12 entries chosen by the user) or the Device submenu. Tapping outside the panel closes it.
 */
class MenuPanel(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onEntry: (MenuEntry) -> Unit,
    /** Current main-menu entries, read each time the menu opens so edits from settings apply. */
    private val layoutProvider: () -> List<MenuEntry>,
) {
    private enum class Page { MAIN, DEVICE }

    private val density = context.resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()

    private lateinit var panel: GridLayout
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

    fun show() = open(Page.MAIN)

    /** Opens straight on the Device submenu, or switches to it if the menu is already open. */
    fun showDevice() = open(Page.DEVICE)

    private fun open(page: Page) {
        fillCells(page)
        if (isShowing) {
            popIn()
            return
        }
        root.alpha = 0f
        windowManager.addView(root, params)
        isShowing = true
        root.animate().alpha(1f).setDuration(150).start()
        popIn()
    }

    private fun popIn() {
        panel.scaleX = 0.85f
        panel.scaleY = 0.85f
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

    /** Rebuilt on every open: cheap (at most 12 cells) and picks up renamed apps/gestures. */
    private fun fillCells(page: Page) {
        panel.removeAllViews()
        val cells: List<View> = when (page) {
            Page.MAIN -> layoutProvider()
                .filter { it.isAvailable(context) }
                .map { entry -> buildCell(entry.label(context), iconFor(entry)) { onEntry(entry) } }

            Page.DEVICE -> OrbAction.DEVICE_LAYOUT.map { action ->
                val entry = MenuEntry.Action(action)
                buildCell(action.label, GlyphDrawable(action.pathData, Color.WHITE)) { onEntry(entry) }
            } + buildCell("Back", GlyphDrawable(OrbAction.BACK.pathData, Color.WHITE)) {
                fillCells(Page.MAIN)
                popIn()
            }
        }
        panel.columnCount = MenuEntry.columnsFor(cells.size)
        cells.forEach { cell ->
            panel.addView(
                cell,
                GridLayout.LayoutParams().apply {
                    width = dp(88)
                    height = dp(88)
                },
            )
        }
    }

    private fun iconFor(entry: MenuEntry): Drawable = when (entry) {
        is MenuEntry.Action -> GlyphDrawable(entry.action.pathData, Color.WHITE)
        is MenuEntry.Gesture -> GlyphDrawable(MenuEntry.GESTURE_PATH, Color.WHITE)
        is MenuEntry.App -> try {
            context.packageManager.getApplicationIcon(entry.packageName)
        } catch (_: Exception) {
            GlyphDrawable(OrbAction.HOME.pathData, Color.WHITE)
        }
    }

    private fun buildCell(label: String, icon: Drawable, onClick: () -> Unit): View {
        val mask = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.WHITE)
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, mask)
            isClickable = true
            contentDescription = label.replace('\n', ' ')
            setOnClickListener { onClick() }

            addView(
                ImageView(context).apply {
                    setImageDrawable(icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                LinearLayout.LayoutParams(dp(30), dp(30)),
            )
            addView(
                TextView(context).apply {
                    text = label
                    setTextColor(Color.WHITE)
                    textSize = 11f
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    topMargin = dp(6)
                    marginStart = dp(4)
                    marginEnd = dp(4)
                },
            )
        }
    }
}
