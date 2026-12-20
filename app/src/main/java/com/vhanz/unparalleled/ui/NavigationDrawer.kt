package com.vhanz.unparalleled.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class NavigationDrawer(
    context: Context,
    private val onNavigate: (String) -> Unit
) : FrameLayout(context) {

    private val cyan = getContext().getColor(com.vhanz.unparalleled.R.color.vhanz_cyan)
    private val drawerColor = getContext().getColor(com.vhanz.unparalleled.R.color.vhanz_drawer)
    private var activeItem = "Home"
    private val menuItems = mutableListOf<Pair<String, TextView>>()

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    init {
        setBackgroundColor(Color.TRANSPARENT)
        visibility = GONE
        alpha = 0f
        isClickable = true

        val scrim = View(context).apply {
            setBackgroundColor(Color.argb(190, 0, 0, 0))
            setOnClickListener { close() }
        }

        addView(
            scrim,
            LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT
            )
        )

        val drawer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(25), dp(16), dp(20))
            background = GradientDrawable().apply {
                setColor(drawerColor)
                setStroke(dp(1), getContext().getColor(com.vhanz.unparalleled.R.color.vhanz_cyan_dark))
                cornerRadii = floatArrayOf(
                    0f, 0f, dp(22).toFloat(), dp(22).toFloat(),
                    dp(22).toFloat(), dp(22).toFloat(), 0f, 0f
                )
            }
            elevation = dp(18).toFloat()
            isClickable = true
        }

        val drawerParams = LayoutParams(
            dp(290),
            LayoutParams.MATCH_PARENT,
            Gravity.START
        )

        addView(drawer, drawerParams)
        drawer.translationX = -dp(300).toFloat()

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(28))
        }

        val brand = TextView(context).apply {
            text = "VHANZ"
            textSize = 27f
            setTextColor(cyan)
            setTypeface(null, Typeface.BOLD)
        }

        val subtitle = TextView(context).apply {
            text = "UNPARALLELED"
            textSize = 11f
            setTextColor(Color.WHITE)
            letterSpacing = 0.22f
        }

        header.addView(brand)
        header.addView(subtitle)
        drawer.addView(header)

        val divider = View(context).apply {
            setBackgroundColor(getContext().getColor(com.vhanz.unparalleled.R.color.vhanz_cyan_dark))
        }

        drawer.addView(
            divider,
            LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                dp(1)
            )
        )

        val title = TextView(context).apply {
            text = "MAIN NAVIGATION"
            textSize = 10f
            setTextColor(Color.GRAY)
            setPadding(0, dp(22), 0, dp(12))
            letterSpacing = 0.15f
        }

        drawer.addView(title)

        val names = listOf(
            "Home",
            "Account Manager",
            "Version Manager",
            "Mod Manager",
            "Skin & Cape",
            "Controls",
            "File Manager",
            "Settings",
            "About"
        )

        names.forEach { name ->
            val item = TextView(context).apply {
                text = "   $name"
                textSize = 15f
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), 0, dp(8), 0)
                setTextColor(Color.LTGRAY)
                isClickable = true
                background = GradientDrawable().apply {
                    setColor(Color.TRANSPARENT)
                    cornerRadius = dp(12).toFloat()
                }

                setOnClickListener {
                    select(name)
                    close()
                    onNavigate(name)
                }
            }

            menuItems.add(name to item)

            drawer.addView(
                item,
                LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT,
                    dp(52)
                ).apply {
                    bottomMargin = dp(5)
                }
            )
        }

        val footer = TextView(context).apply {
            text = "VHANZ CORE  •  SYSTEM UI"
            textSize = 9f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
        }

        drawer.addView(
            footer,
            LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        select("Home")
    }

    fun select(name: String) {
        activeItem = name

        menuItems.forEach { (itemName, view) ->
            val selected = itemName == activeItem

            view.setTextColor(
                if (selected) cyan else Color.LTGRAY
            )

            view.background = GradientDrawable().apply {
                setColor(
                    if (selected) getContext().getColor(com.vhanz.unparalleled.R.color.vhanz_surface)
                    else Color.TRANSPARENT
                )
                cornerRadius = dp(12).toFloat()
                if (selected) {
                    setStroke(dp(1), getContext().getColor(com.vhanz.unparalleled.R.color.vhanz_cyan_dark))
                }
            }

            view.text = if (selected) {
                "  ▌  $itemName"
            } else {
                "     $itemName"
            }
        }
    }

    fun open() {
        if (visibility == VISIBLE) return

        visibility = VISIBLE
        animate().alpha(1f).setDuration(180).start()

        val drawer = getChildAt(1)
        drawer.animate()
            .translationX(0f)
            .setDuration(250)
            .start()
    }

    fun close() {
        if (visibility != VISIBLE) return

        val drawer = getChildAt(1)

        animate().alpha(0f).setDuration(180).withEndAction {
            visibility = GONE
        }.start()

        drawer.animate()
            .translationX(-dp(300).toFloat())
            .setDuration(220)
            .start()
    }
}
