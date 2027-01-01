
package com.filespro.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.graphics.Color
import android.widget.*

class MainActivity : Activity() {

    private val bg = Color.rgb(12, 16, 30)
    private val blue = Color.rgb(65, 145, 255)
    private val panel = Color.rgb(25, 32, 53)

    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        showHome()
    }

    private fun addText(
        value: String,
        size: Float,
        color: Int = Color.WHITE
    ) {
        val t = TextView(this)
        t.text = value
        t.textSize = size
        t.setTextColor(color)
        t.setPadding(16, 12, 16, 12)
        root.addView(t)
    }

    private fun addCard(
        title: String,
        subtitle: String,
        action: () -> Unit
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(12, 12, 12, 12)
        card.setBackgroundColor(panel)

        val t = TextView(this)
        t.text = title
        t.textSize = 18f
        t.setTextColor(Color.WHITE)

        val s = TextView(this)
        s.text = subtitle
        s.textSize = 13f
        s.setTextColor(Color.LTGRAY)

        card.addView(t)
        card.addView(s)

        val params = LinearLayout.LayoutParams(
            -1, -2
        )
        params.setMargins(10, 7, 10, 7)

        card.setOnClickListener {
            action()
        }

        root.addView(card, params)
    }

    private fun showHome() {

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(8, 16, 8, 16)
        root.setBackgroundColor(bg)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        addText("FILES PRO", 26f, blue)
        addText("Your files, beautifully organized.", 15f)

        addCard("📁 File Manager",
            "Browse all files") {
            openFiles("*/*")
        }

        addCard("🖼 Photos",
            "Browse images") {
            openFiles("image/*")
        }

        addCard("🎬 Videos",
            "Browse videos") {
            openFiles("video/*")
        }

        addCard("🎵 Audio",
            "Browse music") {
            openFiles("audio/*")
        }

        addCard("📊 Storage Analyzer",
            "View phone storage") {
            startActivity(
                Intent(Settings.ACTION_SETTINGS)
            )
        }

        addCard("🧹 Junk Cleaner",
            "Review storage settings") {
            startActivity(
                Intent(Settings.ACTION_SETTINGS)
            )
        }

        addCard("🔒 Private Folder",
            "Coming soon") {
            message("Coming soon!")
        }

        addCard("☁️ 64GB Cloud Drive",
            "Online storage preview") {
            message("Cloud server connection required.")
        }

        addText("Files Pro v1.0", 12f, Color.GRAY)
    }

    private fun openFiles(type: String) {
        val intent = Intent(
            Intent.ACTION_OPEN_DOCUMENT
        )
        intent.addCategory(
            Intent.CATEGORY_OPENABLE
        )
        intent.type = type
        intent.putExtra(
            Intent.EXTRA_ALLOW_MULTIPLE,
            true
        )
        startActivityForResult(intent, 100)
    }

    private fun message(msg: String) {
        Toast.makeText(
            this,
            msg,
            Toast.LENGTH_LONG
        ).show()
    }
}
