package dev.t225.circlesearch

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("cs", Context.MODE_PRIVATE)

    fun combo(c: Context) = sp(c).getInt("combo", 0)
    fun setCombo(c: Context, v: Int) = sp(c).edit().putInt("combo", v).apply()

    fun boot(c: Context) = sp(c).getBoolean("boot", true)
    fun setBoot(c: Context, v: Boolean) = sp(c).edit().putBoolean("boot", v).apply()

    fun ask(c: Context) = sp(c).getBoolean("ask", false)
    fun setAsk(c: Context, v: Boolean) = sp(c).edit().putBoolean("ask", v).apply()

    fun running(c: Context) = sp(c).getBoolean("running", false)
    fun setRunning(c: Context, v: Boolean) = sp(c).edit().putBoolean("running", v).apply()
}
