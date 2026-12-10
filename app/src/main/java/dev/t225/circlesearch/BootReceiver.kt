package dev.t225.circlesearch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED &&
            Prefs.running(context) && Prefs.boot(context)
        ) {
            context.startForegroundService(Intent(context, CaptureService::class.java))
        }
    }
}
