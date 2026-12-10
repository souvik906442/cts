package dev.t225.circlesearch

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

class OverlayActivity : Activity() {

    private lateinit var dv: DrawView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val d = resources.displayMetrics.density
        val root = FrameLayout(this)
        dv = DrawView(this)
        root.addView(
            dv,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val hint = TextView(this).apply {
            text = "Circle or scribble over what you want to search"
            setTextColor(Color.WHITE)
            textSize = 14f
            setBackgroundColor(0x99000000.toInt())
            setPadding((14 * d).toInt(), (8 * d).toInt(), (14 * d).toInt(), (8 * d).toInt())
        }
        root.addView(
            hint,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = (48 * d).toInt() }
        )

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val whole = Button(this).apply {
            text = "Whole screen"
            setOnClickListener { dv.bitmap?.let { sendToLens(it) } }
        }
        val close = Button(this).apply {
            text = "Close"
            setOnClickListener { finish() }
        }
        bar.addView(whole)
        bar.addView(close)
        root.addView(
            bar,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            ).apply { bottomMargin = (24 * d).toInt() }
        )

        setContentView(root)
        dv.onCrop = { sendToLens(it) }
        hideBars()
        load()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        load()
    }

    override fun onResume() {
        super.onResume()
        hideBars()
    }

    private fun load() {
        val bmp = BitmapFactory.decodeFile(File(cacheDir, "shot.png").path)
        if (bmp == null) {
            finish()
            return
        }
        dv.bitmap = bmp
    }

    @Suppress("DEPRECATION")
    private fun hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        }
    }

    @Suppress("DEPRECATION")
    private fun sendToLens(bmp: Bitmap) {
        try {
            val dir = File(cacheDir, "share").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val f = File(dir, "crop_${System.currentTimeMillis()}.png")
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            var target: Intent? = null
            if (!Prefs.ask(this)) {
                for (pkg in listOf("com.google.android.googlequicksearchbox", "com.google.ar.lens")) {
                    val list = packageManager.queryIntentActivities(Intent(send).setPackage(pkg), 0)
                    if (list.isNotEmpty()) {
                        val ai = list[0].activityInfo
                        target = Intent(send).setClassName(ai.packageName, ai.name)
                        break
                    }
                }
            }
            startActivity(target ?: Intent.createChooser(send, "Search with"))
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open search: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
