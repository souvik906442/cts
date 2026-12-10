package dev.t225.ctsspoof

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings tile. Tap it to start Circle to Search on the current screen.
 *
 * With root: closes the panel, waits a moment, then sends the assist key
 * (KEYCODE_ASSIST = 219), the same thing a hardware assist key does.
 * Without root: closes the panel and starts the default assistant.
 */
class CtsTileService : TileService() {

    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        unlockAndRun {
            if (!viaRoot()) viaAssistIntent()
        }
    }

    private fun viaRoot(): Boolean {
        return try {
            val p = Runtime.getRuntime().exec(
                arrayOf("su", "-c", "cmd statusbar collapse; sleep 0.5; input keyevent 219")
            )
            // Do not wait for it: the command takes about a second.
            Thread { try { p.waitFor() } catch (_: Throwable) {} }.start()
            true
        } catch (_: Throwable) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun viaAssistIntent() {
        val intent = Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                val pi = PendingIntent.getActivity(
                    this, 0, intent, PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pi)
            } else {
                startActivityAndCollapse(intent)
            }
        } catch (_: Throwable) {
        }
    }
}
