package dev.t225.circlesearch

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

/**
 * Root foreground service:
 *  - reads raw key events with "su -c getevent -l" (works for volume + power keys)
 *  - when the chosen combo is pressed it takes a screenshot with "screencap -p"
 *    and opens OverlayActivity (started through root so Android's background
 *    activity start limits do not apply).
 */
class CaptureService : Service() {

    @Volatile private var running = false
    @Volatile private var busy = false
    private var proc: Process? = null
    private val down = HashMap<String, Long>()
    private var lastTrigger = 0L
    private val keyRe = Regex("EV_KEY\\s+(KEY_[A-Z0-9_]+)\\s+(DOWN|UP)")

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground()
        if (intent?.action == ACTION_CAPTURE) {
            Thread {
                SystemClock.sleep(3000)
                capture()
            }.start()
        }
        if (!running) {
            running = true
            Thread { listen() }.apply { isDaemon = true }.start()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        try { proc?.destroy() } catch (e: Exception) {}
        Thread {
            try {
                Runtime.getRuntime().exec(arrayOf("su", "-c", "pkill getevent")).waitFor()
            } catch (e: Exception) {}
        }.start()
        super.onDestroy()
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Circle Search", NotificationManager.IMPORTANCE_MIN)
            )
        }
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Circle Search is on")
            .setContentText("Press your key combo to search the screen")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }

    private fun listen() {
        while (running) {
            try {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "getevent -l"))
                proc = p
                val r = BufferedReader(InputStreamReader(p.inputStream))
                while (running) {
                    val line = r.readLine() ?: break
                    onLine(line)
                }
                p.destroy()
            } catch (e: Exception) {
            }
            if (running) SystemClock.sleep(2000)
        }
    }

    private fun onLine(line: String) {
        val m = keyRe.find(line) ?: return
        val key = m.groupValues[1]
        if (key != "KEY_POWER" && key != "KEY_VOLUMEUP" && key != "KEY_VOLUMEDOWN") return
        if (m.groupValues[2] == "DOWN") {
            down[key] = SystemClock.uptimeMillis()
            check()
        } else {
            down.remove(key)
        }
    }

    private fun check() {
        val need = if (Prefs.combo(this) == 1) {
            listOf("KEY_POWER", "KEY_VOLUMEUP")
        } else {
            listOf("KEY_VOLUMEUP", "KEY_VOLUMEDOWN")
        }
        val now = SystemClock.uptimeMillis()
        val all = need.all { k ->
            val t = down[k]
            t != null && now - t < 700
        }
        if (all && now - lastTrigger > 2500) {
            lastTrigger = now
            Thread { capture() }.start()
        }
    }

    private fun capture() {
        if (busy) return
        busy = true
        try {
            SystemClock.sleep(150)
            val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "screencap -p 2>/dev/null"))
            val bytes = p.inputStream.readBytes()
            p.waitFor()
            if (bytes.size < 2000) return
            File(cacheDir, "shot.png").writeBytes(bytes)
            Runtime.getRuntime().exec(
                arrayOf("su", "-c", "am start -n $packageName/.OverlayActivity")
            ).waitFor()
        } catch (e: Exception) {
        } finally {
            busy = false
        }
    }

    companion object {
        const val CHANNEL = "cs_service"
        const val ACTION_CAPTURE = "dev.t225.circlesearch.CAPTURE"
    }
}
