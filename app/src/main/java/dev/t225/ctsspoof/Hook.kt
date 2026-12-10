package dev.t225.ctsspoof

import android.os.Build
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * Runs only inside the Google app. It changes the device identity that the
 * Google app sees, so it treats this phone as a supported Pixel and turns on
 * Circle to Search. All other apps keep the real identity.
 */
class Hook : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.google.android.googlequicksearchbox") return
        // Pixel 9 Pro. Change these four values to spoof another Pixel.
        val values = mapOf(
            "MANUFACTURER" to "Google",
            "BRAND" to "google",
            "MODEL" to "Pixel 9 Pro",
            "DEVICE" to "caiman",
        )
        for ((field, value) in values) {
            try {
                XposedHelpers.setStaticObjectField(Build::class.java, field, value)
            } catch (t: Throwable) {
                XposedBridge.log("CtsSpoof: could not set $field: $t")
            }
        }
        XposedBridge.log("CtsSpoof: Google app now reports ${values["MODEL"]}")
    }
}
