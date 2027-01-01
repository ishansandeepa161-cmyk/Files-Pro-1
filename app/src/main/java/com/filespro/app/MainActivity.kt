
package com.filespro.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.StatFs
import android.provider.DocumentsContract
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {

    private val background = Color.rgb(10, 15, 30)
    private val panel = Color.rgb(24, 34, 56)
    private val blue = Color.rgb(55, 145, 255)
    private val white = Color.WHITE
    private val grey = Color.LTGRAY

    private lateinit var root: LinearLayout
    private var treeUri: Uri? = null
    private var currentId = ""
    private val folderStack = mutableListOf<String>()

    companion object {
        private const val REQUEST_FOLDER = 501
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        treeUri = getPreferences(MODE_PRIVATE)
            .getString("tree_uri", null)?.let { Uri.parse(it) }

        if (treeUri != null) {
            currentId = getPreferences(MODE_PRIVATE)
                .getString("root_id", "") ?: ""
        }

        showHome()
    }

    private fun setup(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 24)
            setBackgroundColor(background)
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        text("FILES PRO", 25f, blue)
        text(title, 21f, white)
    }

    private fun text(
        value: String,
        size: Float = 16f,
        color: Int = white
    ) {
        root.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            setPadding(12, 10, 12, 10)
        })
    }

    private fun button(
        title: String,
        subtitle: String = "",
        action: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 15, 17, 15)
            setBackgroundColor(panel)

            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 17f
                setTextColor(white)
            })

            if (subtitle.isNotEmpty()) {
                addView(TextView(this@MainActivity).apply {
                    text = subtitle
                    textSize = 12f
                    setTextColor(grey)
                    setPadding(0, 5, 0, 0)
                })
            }

            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(2, 6, 2, 6)
        root.addView(card, params)
    }

    private fun showHome() {
        setup("Your personal file manager")

        text("Welcome to Files Pro", 19f)
        text("Manage your files in one place.", 13f, grey)

        button("📁  File Manager", "Browse folders and files") {
            if (treeUri == null) chooseFolder()
            else showFiles()
        }

        button("📊  Storage Analyzer", "Check available phone storage") {
            showStorage()
        }

        button("🖼  Photos", "Choose images") {
            openPicker("image/*")
        }

        button("🎬  Videos", "Choose videos") {
            openPicker("video/*")
        }

        button("🎵  Audio", "Choose audio files") {
            openPicker("audio/*")
        }

        button("🔒  Private Folder", "Private folder feature is not enabled yet") {
            message("Private Folder is not available in this version.")
        }

        button("☁️  Cloud Drive", "Cloud storage requires an online server") {
            showCloud()
        }

        text("FILES PRO  •  Version 1.0", 11f, grey)
    }

    private fun chooseFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        startActivityForResult(intent, REQUEST_FOLDER)
    }

    @Deprecated("Deprecated Android callback kept for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_FOLDER &&
            resultCode == RESULT_OK &&
            data?.data != null
        ) {
            val uri = data.data!!

            val flags = data.flags and
                (Intent.FLAG_GRANT_READ_URI_PERMISSION or
                 Intent.FLAG_GRANT_WRITE_URI_PERMISSION)

            try {
                contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: Exception) {
                message("Folder permission could not be saved.")
            }

            treeUri = uri
            currentId = DocumentsContract.getTreeDocumentId(uri)
            folderStack.clear()

            getPreferences(MODE_PRIVATE).edit()
                .putString("tree_uri", uri.toString())
                .putString("root_id", currentId)
                .apply()

            showFiles()
        }
    }

    private fun showFiles() {
        val uri = treeUri

        if (uri == null) {
            chooseFolder()
            return
        }

        setup("File Manager")

        button("＋  Create New Folder", "Create a folder here") {
            createFolder()
        }

        button("↻  Refresh", "Reload this folder") {
            showFiles()
        }

        button("←  Back", "Return to previous folder or Home") {
            if (folderStack.isNotEmpty()) {
                currentId = folderStack.removeAt(folderStack.lastIndex)
                showFiles()
            } else {
                showHome()
            }
        }

        val parentUri = DocumentsContract.buildDocumentUriUsingTree(
            uri, currentId
        )

        try {
            val childrenUri =
                DocumentsContract.buildChildDocumentsUriUsingTree(
                    uri, currentId
                )

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )

            var count = 0

            contentResolver.query(
                childrenUri,
                projection,
                null,
                null,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME + " ASC"
            )?.use { cursor ->

                val idIndex = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID
                )
                val nameIndex = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                )
                val mimeIndex = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                )
                val sizeIndex = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_SIZE
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getString(idIndex)
                    val name = cursor.getString(nameIndex) ?: "Unknown"
                    val mime = cursor.getString(mimeIndex) ?: ""
                    val size = if (sizeIndex >= 0 &&
                        !cursor.isNull(sizeIndex)
                    ) cursor.getLong(sizeIndex) else 0L

                    val isFolder =
                        mime == DocumentsContract.Document.MIME_TYPE_DIR

                    val itemUri =
                        DocumentsContract.buildDocumentUriUsingTree(uri, id)

                    val subtitle = if (isFolder) {
                        "Folder"
                    } else {
                        readableSize(size)
                    }

                    button(
                        (if (isFolder) "📁  " else "📄  ") + name,
                        subtitle
                    ) {
                        if (isFolder) {
                            folderStack.add(currentId)
                            currentId = id
                            showFiles()
                        } else {
                            openFile(itemUri, mime)
                        }
                    }

                    val last = root.getChildAt(root.childCount - 1)
                    last.setOnLongClickListener {
                        showFileOptions(itemUri, name)
                        true
                    }

                    count++
                }
            }

            if (count == 0) {
                text("This folder is empty.", 15f, grey)
            }

        } catch (e: Exception) {
            text("Unable to read this folder.", 15f, grey)
            text(e.message ?: "", 11f, grey)
        }
    }

    private fun createFolder() {
        val input = EditText(this).apply {
            hint = "Folder name"
            setSingleLine(true)
        }

        AlertDialog.Builder(this)
            .setTitle("Create Folder")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()

                if (name.isEmpty()) {
                    message("Enter a folder name.")
                    return@setPositiveButton
                }

                try {
                    val uri = treeUri ?: return@setPositiveButton
                    val parent = DocumentsContract.buildDocumentUriUsingTree(
                        uri, currentId
                    )

                    DocumentsContract.createDocument(
                        contentResolver,
                        parent,
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        name
                    )

                    message("Folder created.")
                    showFiles()

                } catch (_: Exception) {
                    message("Could not create folder.")
                }
            }
            .show()
    }

    private fun showFileOptions(uri: Uri, oldName: String) {
        val options = arrayOf("Rename", "Delete", "Cancel")

        AlertDialog.Builder(this)
            .setTitle(oldName)
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> renameFile(uri, oldName)
                    1 -> confirmDelete(uri, oldName)
                    else -> dialog.dismiss()
                }
            }
            .show()
    }

    private fun renameFile(uri: Uri, oldName: String) {
        val input = EditText(this).apply {
            setText(oldName)
            setSingleLine(true)
        }

        AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val newName = input.text.toString().trim()

                if (newName.isEmpty()) {
                    message("Enter a name.")
                    return@setPositiveButton
                }

                try {
                    DocumentsContract.renameDocument(
                        contentResolver, uri, newName
                    )
                    message("Renamed.")
                    showFiles()
                } catch (_: Exception) {
                    message("Rename failed.")
                }
            }
            .show()
    }

    private fun confirmDelete(uri: Uri, name: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete file?")
            .setMessage("Delete \"$name\"?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                try {
                    DocumentsContract.deleteDocument(
                        contentResolver, uri
                    )
                    message("Deleted.")
                    showFiles()
                } catch (_: Exception) {
                    message("Delete failed.")
                }
            }
            .show()
    }

    private fun openFile(uri: Uri, mime: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, if (mime.isBlank()) "*/*" else mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (_: Exception) {
            message("No app available to open this file.")
        }
    }

    private fun openPicker(type: String) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            this.type = type
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        try {
            startActivity(intent)
        } catch (_: Exception) {
            message("File picker unavailable.")
        }
    }

    private fun showStorage() {
        setup("Storage Analyzer")

        try {
            val stats = StatFs(filesDir.absolutePath)
            val total = stats.totalBytes
            val free = stats.availableBytes
            val used = total - free

            text("Phone storage", 19f, blue)
            text("Total: ${readableSize(total)}")
            text("Used: ${readableSize(used)}")
            text("Available: ${readableSize(free)}")

            val percent = if (total > 0) {
                (used * 100 / total).toInt()
            } else 0

            text("Storage used: $percent%")
            
            val bar = ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                progress = percent
            }

            root.addView(bar)

        } catch (_: Exception) {
            text("Storage information unavailable.", 14f, grey)
        }

        button("←  Home") { showHome() }
    }

    private fun showCloud() {
        setup("Cloud Drive")

        text("Cloud Storage", 21f, blue)
        text("A real cloud account and server are required.")
        text("No online storage is connected in this version.", 13f, grey)

        button("←  Home") { showHome() }
    }

    private fun readableSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"

        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0

        return when {
            gb >= 1 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1 -> String.format(Locale.US, "%.2f MB", mb)
            kb >= 1 -> String.format(Locale.US, "%.2f KB", kb)
            else -> "$bytes B"
        }
    }

    private fun message(value: String) {
        Toast.makeText(this, value, Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Deprecated Android callback kept for compatibility")
    override fun onBackPressed() {
        if (folderStack.isNotEmpty()) {
            currentId = folderStack.removeAt(folderStack.lastIndex)
            showFiles()
        } else {
            showHome()
        }
    }
}
