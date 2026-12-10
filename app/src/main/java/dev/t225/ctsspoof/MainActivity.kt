package dev.t225.ctsspoof

import android.app.Activity
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            setPadding(48, 96, 48, 48)
            textSize = 16f
            text = """
                CTS Spoof

                1. Open LSPosed > Modules > turn on CTS Spoof.
                2. Scope: tick Google (com.google.android.googlequicksearchbox).
                3. Force stop the Google app (or reboot).
                4. Settings > Default apps > Digital assistant > Google.
                5. Long-press home / nav bar,
                   or add the "Circle to Search" tile:
                   swipe down the quick panel > edit (pencil) > drag the tile in,
                   then tap it on any screen.

                The Google app will see: Google Pixel 9 Pro (caiman).
            """.trimIndent()
        }
        setContentView(ScrollView(this).apply { addView(tv) })
    }
}
