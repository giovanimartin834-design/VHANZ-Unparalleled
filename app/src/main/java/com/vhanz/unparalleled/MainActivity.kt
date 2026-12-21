package com.vhanz.unparalleled

import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import java.io.File
import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.Toast
import com.vhanz.unparalleled.ui.NavigationDrawer
import com.vhanz.unparalleled.skin.SkinCapeManager
import com.vhanz.unparalleled.version.VersionManagerPage
class MainActivity : Activity() {

    private val bg by lazy { getColor(R.color.vhanz_background) }
    private val cyan by lazy { getColor(R.color.vhanz_cyan) }

    private lateinit var content: LinearLayout
    private lateinit var drawer: NavigationDrawer

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun panel(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(getColor(R.color.vhanz_surface))
            setStroke(dp(1), getColor(R.color.vhanz_cyan_dark))
            cornerRadius = dp(22).toFloat()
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

        val root = FrameLayout(this).apply {
            setBackgroundColor(bg)
        }

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(22), dp(18), dp(22), dp(20))
        }

        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }

        val menu = text("☰", 28f, cyan, true)
        menu.setOnClickListener { drawer.open() }
        header.addView(menu, LinearLayout.LayoutParams(dp(50), dp(55)))

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        brand.addView(text("VHANZ", 23f, cyan, true))
        brand.addView(text("UNPARALLELED", 10f, Color.WHITE, true))

        header.addView(brand)
        main.addView(header)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(12), 0, dp(12))
        }

        scroll.addView(content)

        main.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        root.addView(
            main,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        drawer = NavigationDrawer(this) { page ->
            showPage(page)
        }

        root.addView(
            drawer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)
        showPage("Home")
    }

    private fun showPage(page: String) {
        content.removeAllViews()

        val screen = when (page) {
            "Home" -> buildHome()
            "Account Manager" -> buildAccountPage()
            "Skin & Cape" -> buildSkinCapePage()
            "Version Manager" -> VersionManagerPage(this).create()
            else -> buildSection(page)
        }

        content.addView(
            screen,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || (requestCode != 101 && requestCode != 102)) return

        val uri = data?.data ?: return
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        try {
            contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }

            val width = options.outWidth
            val height = options.outHeight

            val valid = if (requestCode == 101) {
                width > 0 && height > 0 &&
                    width % 64 == 0 &&
                    (width == height || width == height * 2)
            } else {
                width > 0 && height > 0 &&
                    width % 64 == 0 &&
                    height % 32 == 0 &&
                    width == height * 2
            }

            if (!valid) {
                Toast.makeText(
                    this,
                    "Invalid Minecraft texture dimensions: ${width}x${height}",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val folderName = if (requestCode == 101) "skins" else "capes"
            val fileName = if (requestCode == 101) "skin.png" else "cape.png"
            val folder = File(filesDir, folderName)
            folder.mkdirs()

            val destination = File(folder, fileName)

            contentResolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Cannot read selected image")

            Toast.makeText(
                this,
                "$folderName PNG imported successfully!",
                Toast.LENGTH_LONG
            ).show()

            showPage("Skin & Cape")

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Import failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun buildSkinCapePage(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(12), dp(4), dp(20))
        }

        page.addView(
            text("VHANZ  /  SKIN & CAPE", 21f, cyan, true)
        )

        page.addView(
            SkinCapeManager(
                this,
                onImportSkin = { openImagePicker(101) },
                onImportCape = { openImagePicker(102) },
                onRemoveSkin = {
                    val removed = File(filesDir, "skins/skin.png").delete()
                    Toast.makeText(this, if (removed) "Skin removed." else "Could not remove skin.", Toast.LENGTH_SHORT).show()
                    showPage("Skin & Cape")
                },
                onRemoveCape = {
                    val removed = File(filesDir, "capes/cape.png").delete()
                    Toast.makeText(this, if (removed) "Cape removed." else "Could not remove cape.", Toast.LENGTH_SHORT).show()
                    showPage("Skin & Cape")
                }
            ),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        return page
    }

    private fun openImagePicker(requestCode: Int) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/png"
        }
        startActivityForResult(intent, requestCode)
    }

    private fun buildHome(): View {
        val home = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val artwork = ImageView(this).apply {
            setImageResource(R.drawable.vhanz_quantum_core)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
        }

        home.addView(
            artwork,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(270)
            )
        )

        home.addView(text("QUANTUM CORE", 25f, cyan, true))
        home.addView(
            text("THE POWER BEYOND LIMITS", 11f, Color.LTGRAY)
        )

        val versionPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel()
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        versionPanel.addView(text("GAME VERSION", 11f, cyan, true))
        versionPanel.addView(
            text(
    getSharedPreferences("vhanz_settings", MODE_PRIVATE)
        .getString("selected_version", null)
        ?.let { "Selected: $it" } ?: "No version selected",
    17f, Color.WHITE, true
)
        )
        versionPanel.addView(
            text("Version Manager coming soon", 10f, Color.LTGRAY)
        )

        home.addView(
            versionPanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dp(24), 0, dp(14))
            }
        )

        val play = Button(this).apply {
            text = "PLAY"
            textSize = 18f
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(cyan)
                cornerRadius = dp(18).toFloat()
            }
            isEnabled = false
            alpha = 0.65f
        }

        home.addView(
            play,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(58)
            )
        )

        val statusPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel()
            setPadding(dp(12), dp(16), dp(12), dp(16))
        }

        statusPanel.addView(text("VHANZ CORE", 14f, cyan, true))
        statusPanel.addView(
            text("Launcher interface online", 11f, Color.WHITE)
        )
        statusPanel.addView(
            text("Game engine not connected", 10f, Color.LTGRAY)
        )

        home.addView(
            statusPanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dp(20), 0, dp(18))
            }
        )

        home.addView(
            text("VHANZ UNPARALLELED • VERSION 1.0", 9f, Color.GRAY)
        )

        return home
    }


    private fun buildAccountPage(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(30), dp(18), dp(24))
        }

        page.addView(text("VHANZ / ACCOUNT MANAGER", 21f, cyan, true))

        val prefs = getSharedPreferences("vhanz_accounts", MODE_PRIVATE)
        val savedName = prefs.getString("offline_username", "") ?: ""

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel()
            setPadding(dp(18), dp(20), dp(18), dp(20))
        }

        card.addView(text("OFFLINE PROFILE", 18f, Color.WHITE, true))
        val description = text(
            "Create a local Minecraft profile using your preferred username.",
            12f, Color.LTGRAY
        )
        description.setPadding(0, dp(12), 0, dp(16))
        card.addView(description)

        val username = EditText(this).apply {
            setText(savedName)
            hint = "Enter Minecraft username"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 24, 40))
                setStroke(dp(1), cyan)
                cornerRadius = dp(12).toFloat()
            }
        }
        card.addView(username, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
        ))

        val status = text(
            if (savedName.isBlank()) "No offline profile saved."
            else "Saved profile: $savedName",
            12f, Color.LTGRAY
        )
        status.setPadding(0, dp(14), 0, dp(14))
        card.addView(status)

        val saveButton = Button(this).apply {
            text = "SAVE OFFLINE PROFILE"
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(cyan)
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener {
                val name = username.text.toString().trim()
                if (!name.matches(Regex("[A-Za-z0-9_]{3,16}"))) {
                    status.text = "Use 3–16 letters, numbers or underscores."
                    status.setTextColor(Color.RED)
                } else {
                    prefs.edit().putString("offline_username", name).apply()
                    status.text = "Active local profile: $name"
                    status.setTextColor(cyan)
                    Toast.makeText(this@MainActivity, "Offline profile saved.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        card.addView(saveButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
        ))

        page.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(24) })

        val onlineCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel()
            setPadding(dp(18), dp(20), dp(18), dp(20))
        }
        onlineCard.addView(text("ONLINE ACCOUNT", 18f, Color.WHITE, true))
        val onlineInfo = text(
            "Ely.by authentication is planned. Secure online login is not active yet.",
            12f, Color.LTGRAY
        )
        onlineInfo.setPadding(0, dp(12), 0, 0)
        onlineCard.addView(onlineInfo)

        page.addView(onlineCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(18) })

        return page
    }

    private fun buildSection(name: String): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(45), 0, dp(20))
        }

        page.addView(
            text("VHANZ  /  $name", 22f, cyan, true)
        )

        val description = when (name) {
            "Version Manager" ->
                "Manage Minecraft versions and game profiles."
            "Mod Manager" ->
                "Manage Fabric mods, configurations and compatibility."
            "Skin & Cape" ->
                "Import and manage your downloaded Minecraft skins and capes."
            "Controls" ->
                "Customize touch controls and input settings."
            "File Manager" ->
                "Browse launcher files, game folders and resources."
            "Settings" ->
                "Configure launcher appearance and preferences."
            "About" ->
                "Learn about VHANZ UNPARALLELED and its development."
            else ->
                "This section is being developed."
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel()
            setPadding(dp(20), dp(30), dp(20), dp(30))
        }

        card.addView(
            text(name.uppercase(), 17f, Color.WHITE, true)
        )

        val info = text(description, 12f, Color.LTGRAY)
        info.setPadding(0, dp(16), 0, dp(20))
        card.addView(info)

        card.addView(
            text("FEATURE UNDER DEVELOPMENT", 10f, cyan, true)
        )

        page.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dp(30), 0, 0)
            }
        )

        val homeButton = Button(this).apply {
            text = "BACK TO HOME"
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(cyan)
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener {
                drawer.select("Home")
                showPage("Home")
            }
        }

        page.addView(
            homeButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply {
                setMargins(0, dp(22), 0, 0)
            }
        )

        return page
    }
}
