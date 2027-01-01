
package com.filespro.app

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.content.ContentUris
import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import android.graphics.Color
import android.widget.*
import android.view.Gravity

class MainActivity : Activity() {

    private val bg = Color.rgb(10, 15, 30)
    private val panel = Color.rgb(25, 34, 56)
    private val blue = Color.rgb(40, 145, 255)

    private lateinit var root: LinearLayout
    private var currentType = "home"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        showHome()
    }

    private fun setup(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 16, 12, 20)
            setBackgroundColor(bg)
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        addText("FILES PRO", 25f, blue)
        addText(title, 21f)
    }

    private fun addText(
        value: String,
        size: Float = 16f,
        color: Int = Color.WHITE
    ) {
        root.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            setPadding(12, 12, 12, 12)
        })
    }

    private fun addCard(
        title: String,
        subtitle: String,
        action: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 15, 16, 15)
            setBackgroundColor(panel)

            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 18f
                setTextColor(Color.WHITE)
            })

            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 13f
                setTextColor(Color.LTGRAY)
            })

            setOnClickListener {
                action()
            }
        }

        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(4, 7, 4, 7)

        root.addView(card, params)
    }

    private fun showHome() {
        currentType = "home"

        setup("Your Files, Your Way")

        addInfo("Welcome to Files Pro",
            "Your personal file manager")

        addCard("📁 File Manager",
            "Browse your phone files") {
            showFiles()
        }

        addCard("🖼 Photos",
            "View your pictures") {
            showMedia("image")
        }

        addCard("🎬 Videos",
            "Browse your videos") {
            showMedia("video")
        }

        addCard("🎵 Audio",
            "Browse your music") {
            showMedia("audio")
        }

        addCard("📊 Storage Analyzer",
            "View storage settings") {
            openSettings()
        }

        addCard("🧹 Junk Cleaner",
            "Storage cleanup settings") {
            openSettings()
        }

        addCard("🔒 Private Folder",
            "Coming soon") {
            message("Private Folder coming soon!")
        }

        addCard("☁️ 64GB Cloud Drive",
            "Online storage preview") {
            showCloud()
        }

        addText("Files Pro v1.0", 12f, Color.GRAY)
    }

    private fun addInfo(title: String, subtitle: String) {
        addCard(title, subtitle) {}
    }

    private fun showFiles() {
        setup("File Manager")

        addCard("🖼 Photos", "Browse images") {
            showMedia("image")
        }

        addCard("🎬 Videos", "Browse videos") {
            showMedia("video")
        }

        addCard("🎵 Audio", "Browse music") {
            showMedia("audio")
        }

        addCard("📂 All Documents",
            "Open Android file picker") {
            openPicker("*/*")
        }

        addCard("← Home", "Back to dashboard") {
            showHome()
        }
    }

    private fun showCloud() {
        setup("Cloud Drive")

        addText("64 GB", 34f, blue)
        addText("Virtual Cloud Storage")

        addInfo("Cloud Storage",
            "A real cloud server is needed for online storage.")

        addCard("← Home", "Back to dashboard") {
            showHome()
        }
    }

    private fun openSettings() {
        startActivity(
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    private fun openPicker(type: String) {
        val intent = Intent(
            Intent.ACTION_OPEN_DOCUMENT
        ).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            this.type = type
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }

        startActivityForResult(intent, 100)
    }

    private fun showMedia(type: String) {

        currentType = type

        val permission = when (type) {
            "image" ->
                if (android.os.Build.VERSION.SDK_INT >= 33)
                    Manifest.permission.READ_MEDIA_IMAGES
                else
                    Manifest.permission.READ_EXTERNAL_STORAGE

            "video" ->
                if (android.os.Build.VERSION.SDK_INT >= 33)
                    Manifest.permission.READ_MEDIA_VIDEO
                else
                    Manifest.permission.READ_EXTERNAL_STORAGE

            else ->
                if (android.os.Build.VERSION.SDK_INT >= 33)
                    Manifest.permission.READ_MEDIA_AUDIO
                else
                    Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (checkSelfPermission(permission) !=
            PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(permission), 101
            )
            return
        }

        loadMedia(type)
    }

    private fun loadMedia(type: String) {

        val title = when(type) {
            "image" -> "Photos"
            "video" -> "Videos"
            else -> "Audio"
        }

        setup(title)

        val collection = when(type) {
            "image" ->
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI

            "video" ->
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI

            else ->
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE
        )

        var count = 0

        try {
            contentResolver.query(
                collection,
                projection,
                null,
                null,
                MediaStore.MediaColumns.DATE_ADDED + " DESC"
            )?.use { cursor ->

                val idColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns._ID
                )

                val nameColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.DISPLAY_NAME
                )

                val sizeColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.SIZE
                )

                while (cursor.moveToNext()) {

                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn)
                    val size = cursor.getLong(sizeColumn)

                    val uri = ContentUris.withAppendedId(
                        collection, id
                    )

                    addCard(
                        name ?: "Unknown file",
                        "${size / 1024} KB"
                    ) {
                        val intent = Intent(
                            Intent.ACTION_VIEW
                        ).apply {
                            setDataAndType(
                                uri,
                                contentResolver.getType(uri)
                            )
                            addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }

                        try {
                            startActivity(intent)
                        } catch (_: Exception) {
                            message("Cannot open this file")
                        }
                    }

                    count++
                }
            }

        } catch (_: Exception) {
            addText("Unable to read files.")
        }

        if (count == 0) {
            addText("No files found.", 16f, Color.LTGRAY)
        }

        addCard("← Home", "Back to dashboard") {
            showHome()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 101 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            loadMedia(currentType)
        } else if (requestCode == 101) {
            message("Media permission required")
        }
    }

    private fun message(value: String) {
        Toast.makeText(
            this,
            value,
            Toast.LENGTH_SHORT
        ).show()
    }
}
