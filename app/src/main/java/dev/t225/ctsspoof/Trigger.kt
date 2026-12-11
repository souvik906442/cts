package dev.t225.ctsspoof

import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * Starts Circle to Search the same way MiCTS does (its "VIS" mode):
 * ask the system's voice interaction service to show the default assistant
 * session (Google app) with the Circle to Search entry point.
 * Returns null on success, or an error text.
 */
object Trigger {
    private const val ENTRY_POINT = 7
    private const val FLAGS = 7
    private const val TAG = "hyperOS_home"

    fun fire(): String? {
        return try {
            if (Build.VERSION.SDK_INT >= 28) HiddenApiBypass.addHiddenApiExemptions("L")
            val binder = Class.forName("android.os.ServiceManager")
                .getMethod("getService", String::class.java)
                .invoke(null, "voiceinteraction") as IBinder
            val iface = Class.forName("com.android.internal.app.IVoiceInteractionManagerService")
            val svc = Class.forName("com.android.internal.app.IVoiceInteractionManagerService\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, binder)
            val args = Bundle().apply {
                putLong("invocation_time_ms", SystemClock.elapsedRealtime())
                putInt("omni.entry_point", ENTRY_POINT)
                putBoolean("micts_trigger", true)
            }
            val m = iface.declaredMethods.first { it.name == "showSessionFromSession" }
            val params = m.parameterTypes.map { t ->
                when (t) {
                    IBinder::class.java -> null
                    Bundle::class.java -> args
                    Int::class.javaPrimitiveType -> FLAGS
                    String::class.java -> TAG
                    else -> null
                }
            }.toTypedArray()
            val ok = m.invoke(svc, *params)
            if (ok == false) "Google is not the default assistant (showSession returned false)" else null
        } catch (t: Throwable) {
            (t.cause ?: t).toString()
        }
    }
}
