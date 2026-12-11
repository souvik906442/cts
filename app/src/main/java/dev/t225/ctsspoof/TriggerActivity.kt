package dev.t225.ctsspoof

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/** Invisible activity: the tile opens it, the panel collapses, then it fires Circle to Search. */
class TriggerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
        Handler(Looper.getMainLooper()).postDelayed({
            val err = Trigger.fire()
            if (err != null) Toast.makeText(this, "Circle to Search failed: $err", Toast.LENGTH_LONG).show()
            finish()
            @Suppress("DEPRECATION") overridePendingTransition(0, 0)
        }, 400)
    }
}
