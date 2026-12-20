package com.vhanz.unparalleled

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import android.widget.Button
import android.widget.ScrollView

class MainActivity : Activity() {

    private val bg = Color.rgb(5, 10, 20)
    private val cyan = Color.rgb(0, 220, 255)

    private fun panel(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.rgb(12, 24, 40))
            setStroke(1, Color.rgb(0, 130, 170))
            cornerRadius = 22f
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(22, 18, 22, 20)
        }

        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }

        val menu = text("☰", 28f, cyan, true)
        header.addView(menu, LinearLayout.LayoutParams(50, 55))

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        brand.addView(text("VHANZ", 23f, cyan, true))
        brand.addView(text("UNPARALLELED", 10f, Color.WHITE, true))

        header.addView(brand)
        root.addView(header)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, 12, 0, 12)
        }

        val artwork = ImageView(this).apply {
            setImageResource(R.drawable.vhanz_quantum_core)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
        }

        content.addView(
            artwork,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                270
            )
        )

        content.addView(
            text("QUANTUM CORE", 25f, cyan, true)
        )

        content.addView(
            text("THE POWER BEYOND LIMITS", 11f, Color.LTGRAY)
        )

        val versionPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel()
            setPadding(18, 16, 18, 16)
        }

        versionPanel.addView(text("GAME VERSION", 11f, cyan, true))
        versionPanel.addView(text("No version selected", 17f, Color.WHITE, true))
        versionPanel.addView(text("Version Manager coming soon", 10f, Color.LTGRAY))

        val versionParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        versionParams.setMargins(0, 24, 0, 14)
        content.addView(versionPanel, versionParams)

        val play = Button(this).apply {
            text = "PLAY"
            textSize = 18f
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(cyan)
                cornerRadius = 18f
            }
        }

        content.addView(
            play,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                58
            )
        )

        val statusPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel()
            setPadding(12, 16, 12, 16)
        }

        statusPanel.addView(text("VHANZ CORE", 14f, cyan, true))
        statusPanel.addView(text("Launcher interface online", 11f, Color.WHITE))
        statusPanel.addView(text("Game engine not connected", 10f, Color.LTGRAY))

        val statusParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        statusParams.setMargins(0, 20, 0, 0)
        content.addView(statusPanel, statusParams)

        content.addView(
            text("VHANZ UNPARALLELED • VERSION 1.0", 9f, Color.GRAY)
        )

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }
}
