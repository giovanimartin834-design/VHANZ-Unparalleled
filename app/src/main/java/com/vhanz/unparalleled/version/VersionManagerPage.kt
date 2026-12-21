package com.vhanz.unparalleled.version

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import com.vhanz.unparalleled.core.VersionManifest
import com.vhanz.unparalleled.core.MinecraftDownloader
import com.vhanz.unparalleled.core.MinecraftInstaller
import com.vhanz.unparalleled.core.MinecraftAssetDownloader
import com.vhanz.unparalleled.core.JavaRuntimeManager
import java.io.File

class VersionManagerPage(private val activity: Activity) {

    fun create(): View {
        val page = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 24)
        }

        val title = TextView(activity).apply {
            text = "MINECRAFT VERSIONS"
            textSize = 21f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        }

        val status = TextView(activity).apply {
            text = "Ready to connect to Mojang"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 20)
        }

        val progress = ProgressBar(
            activity,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            visibility = View.GONE
        }

        val spinner = Spinner(activity)

        val selected = TextView(activity).apply {
            text = "No version selected"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }

        val refresh = Button(activity).apply {
            text = "LOAD VERSIONS"
        }

        val install = Button(activity).apply {
            text = "INSTALL VERSION"
            isEnabled = false
        }

        page.addView(title)
        page.addView(status)
        page.addView(progress)
        page.addView(spinner)
        page.addView(selected)
        page.addView(refresh)
        page.addView(install)

        var versions = emptyList<com.vhanz.unparalleled.core.MinecraftVersion>()

        refresh.setOnClickListener {
            refresh.isEnabled = false
            install.isEnabled = false
            progress.visibility = View.VISIBLE
            progress.isIndeterminate = true
            status.text = "Connecting to Mojang..."

            Thread {
                try {
                    val loaded = VersionManifest().fetchVersions()

                    activity.runOnUiThread {
                        versions = loaded

                        val adapter = ArrayAdapter(
                            activity,
                            android.R.layout.simple_spinner_item,
                            versions.map { "${it.id}  (${it.type})" }
                        )

                        adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item
                        )

                        spinner.adapter = adapter

                        val savedVersion = activity
                            .getSharedPreferences(
                                "vhanz_settings",
                                Activity.MODE_PRIVATE
                            )
                            .getString("selected_version", null)

                        val savedPosition = versions.indexOfFirst {
                            it.id == savedVersion
                        }

                        if (savedPosition >= 0) {
                            spinner.setSelection(savedPosition)
                        }

                        spinner.onItemSelectedListener =
                            object : android.widget.AdapterView.OnItemSelectedListener {

                                override fun onNothingSelected(
                                    parent: android.widget.AdapterView<*>?
                                ) {}

                                override fun onItemSelected(
                                    parent: android.widget.AdapterView<*>?,
                                    view: View?,
                                    position: Int,
                                    id: Long
                                ) {
                                    val version = versions[position]

                                    activity.getSharedPreferences(
                                        "vhanz_settings",
                                        Activity.MODE_PRIVATE
                                    ).edit()
                                        .putString(
                                            "selected_version",
                                            version.id
                                        )
                                        .apply()

                                    selected.text =
                                        "Selected: ${version.id}\n" +
                                        "Type: ${version.type}\n" +
                                        "Released: ${version.releaseTime}"

                                    install.isEnabled = true
                                }
                            }

                        status.text =
                            "${versions.size} versions loaded from Mojang"

                        progress.visibility = View.GONE
                        progress.isIndeterminate = false
                        refresh.isEnabled = true
                    }

                } catch (e: Exception) {
                    activity.runOnUiThread {
                        status.text = "Connection failed: ${e.message}"
                        progress.visibility = View.GONE
                        refresh.isEnabled = true
                    }
                }
            }.start()
        }

        install.setOnClickListener {
            val version = versions.getOrNull(
                spinner.selectedItemPosition
            )

            if (version == null) {
                status.text = "Please select a version first"
                return@setOnClickListener
            }

            install.isEnabled = false
            refresh.isEnabled = false
            progress.visibility = View.VISIBLE
            progress.isIndeterminate = false
            progress.progress = 0

            status.text = "Preparing ${version.id}..."

            Thread {
                try {
                    val gameDir = File(activity.filesDir, "minecraft")

                    val downloader = MinecraftDownloader(gameDir)

                    val jar = downloader.downloadClient(
                        version.url,
                        version.id
                    ) { downloaded, total ->

                        val percent = if (total > 0) {
                            ((downloaded * 100) / total).toInt()
                        } else {
                            0
                        }

                        activity.runOnUiThread {
                            progress.progress = percent

                            status.text =
                                "Downloading ${version.id}: $percent%"
                        }
                    }

                    val installer = MinecraftInstaller(gameDir)
                    val metadata = installer.getVersionMetadata(version.url)

                    val javaMajor = installer.getJavaMajorVersion(metadata)
                                                    val runtimeManager = JavaRuntimeManager(gameDir)
                                                    val runtime = runtimeManager.getRequirement(metadata)

                    val libraries = installer.downloadLibraryArtifacts(
                        metadata = metadata,
                        librariesDir = File(gameDir, "libraries"),
                        osName = "android",
                        osVersion = android.os.Build.VERSION.RELEASE,
                        osArch = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "aarch64"
                    ) { update ->
                        activity.runOnUiThread {
                            status.text = "Downloading libraries: ${update.current}/${update.total}"
                        }
                    }

                    val assetDownloader = MinecraftAssetDownloader(gameDir)
                    val assetIndex = assetDownloader.downloadAssetIndex(metadata)

                    val assets = assetDownloader.downloadAssetObjects(assetIndex) { update ->
                        activity.runOnUiThread {
                            status.text = "Downloading assets: ${update.current}/${update.total}"
                        }
                    }

                    activity.runOnUiThread {
                        status.text =
                            "Files downloaded (not launch-ready)\n" +
                            "Client: ${jar.name}\n" +
                            "Required Java: $javaMajor\n" +
                            "Java Runtime: ${if (runtime.isInstalled) "Executable detected" else "Not installed"}\n" +
                            "Libraries: ${libraries.size}\n" +
                            "Assets: ${assets.size}"

                        progress.progress = 100
                        install.isEnabled = true
                        refresh.isEnabled = true
                    }

                } catch (e: Exception) {
                    activity.runOnUiThread {
                        status.text =
                            "Download failed: ${e.message}"

                        install.isEnabled = true
                        refresh.isEnabled = true
                    }
                }
            }.start()
        }

        return page
    }
}
