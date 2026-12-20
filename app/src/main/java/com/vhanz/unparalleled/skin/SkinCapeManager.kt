package com.vhanz.unparalleled.skin

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

class SkinCapeManager(
    context: Context,
    private val onImportSkin: () -> Unit,
    private val onImportCape: () -> Unit,
    private val onRemoveSkin: () -> Unit,
    private val onRemoveCape: () -> Unit
) : LinearLayout(context) {

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun makeButton(label: String, action: () -> Unit): Button {
        return Button(context).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener { action() }

            background = GradientDrawable().apply {
                setColor(Color.rgb(0, 65, 90))
                setStroke(dp(1), Color.rgb(0, 220, 255))
                cornerRadius = dp(14).toFloat()
            }

            layoutParams = LayoutParams(
                LayoutParams.MATCH_PARENT,
                dp(54)
            ).apply {
                bottomMargin = dp(12)
            }
        }
    }

    private fun makePreview(title: String, file: File): LinearLayout {
        return LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(14))

            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 24, 40))
                setStroke(dp(1), Color.rgb(0, 100, 130))
                cornerRadius = dp(18).toFloat()
            }

            addView(TextView(context).apply {
                text = title
                setTextColor(Color.rgb(0, 220, 255))
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })

            val bitmap = if (file.isFile) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                null
            }

            if (bitmap != null) {
                addView(ImageView(context).apply {
                    setImageBitmap(bitmap)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    adjustViewBounds = true
                    contentDescription = "$title texture preview"
                    layoutParams = LayoutParams(dp(120), dp(82))
                })

                addView(TextView(context).apply {
                    text = "Imported: ${file.name}"
                    setTextColor(Color.LTGRAY)
                    textSize = 12f
                    gravity = Gravity.CENTER
                })
            } else {
                addView(TextView(context).apply {
                    text = if (file.exists()) {
                        "Texture could not be previewed"
                    } else {
                        "No ${title.lowercase()} imported yet"
                    }
                    setTextColor(Color.LTGRAY)
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setPadding(0, dp(12), 0, dp(8))
                })
            }

            layoutParams = LayoutParams(
                LayoutParams.MATCH_PARENT,
                dp(155)
            ).apply {
                bottomMargin = dp(14)
            }
        }
    }

    init {
        orientation = VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(18))
        setBackgroundColor(Color.rgb(5, 10, 20))

        val skinFile = File(context.filesDir, "skins/skin.png")
        val capeFile = File(context.filesDir, "capes/cape.png")

        addView(TextView(context).apply {
            text = "SKIN & CAPE MANAGER"
            setTextColor(Color.rgb(0, 220, 255))
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
        })

        addView(TextView(context).apply {
            text = "PERSONALIZE YOUR MINECRAFT IDENTITY"
            setTextColor(Color.LTGRAY)
            textSize = 11f
            setPadding(0, dp(5), 0, dp(22))
        })

        addView(makePreview("SKIN PREVIEW", skinFile))
        addView(makeButton("IMPORT SKIN (PNG)", onImportSkin))
        if (skinFile.exists()) addView(makeButton("REMOVE SKIN", onRemoveSkin))

        addView(makePreview("CAPE PREVIEW", capeFile))
        addView(makeButton("IMPORT CAPE (PNG)", onImportCape))
        if (capeFile.exists()) addView(makeButton("REMOVE CAPE", onRemoveCape))

        addView(TextView(context).apply {
            text = "Imported files are stored locally. In-game display requires compatible Minecraft client support."
            setTextColor(Color.GRAY)
            textSize = 11f
            setPadding(0, dp(12), 0, 0)
        })
    }
}
