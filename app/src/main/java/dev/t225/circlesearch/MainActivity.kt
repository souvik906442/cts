package dev.t225.circlesearch

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var toggle: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        fun label(t: String, size: Float = 15f) = TextView(this).apply {
            text = t
            textSize = size
            setPadding(0, pad / 2, 0, pad / 2)
        }

        col.addView(label("Circle Search (root)", 22f))
        status = label("Checking root...")
        col.addView(status)

        col.addView(label("Trigger"))
        val rg = RadioGroup(this)
        val r0 = RadioButton(this).apply {
            text = "Volume Up + Volume Down (recommended)"; id = 100
        }
        val r1 = RadioButton(this).apply {
            text = "Power + Volume Up (experimental, screen may turn off)"; id = 101
        }
        rg.addView(r0)
        rg.addView(r1)
        rg.check(if (Prefs.combo(this) == 1) 101 else 100)
        rg.setOnCheckedChangeListener { _, id -> Prefs.setCombo(this, if (id == 101) 1 else 0) }
        col.addView(rg)

        col.addView(CheckBox(this).apply {
            text = "Start on boot"
            isChecked = Prefs.boot(this@MainActivity)
            setOnCheckedChangeListener { _, v -> Prefs.setBoot(this@MainActivity, v) }
        })
        col.addView(CheckBox(this).apply {
            text = "Always ask which app to open (instead of Google app / Lens)"
            isChecked = Prefs.ask(this@MainActivity)
            setOnCheckedChangeListener { _, v -> Prefs.setAsk(this@MainActivity, v) }
        })

        toggle = Button(this)
        toggle.setOnClickListener {
            if (Prefs.running(this)) {
                stopService(Intent(this, CaptureService::class.java))
                Prefs.setRunning(this, false)
            } else {
                if (Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                }
                startForegroundService(Intent(this, CaptureService::class.java))
                Prefs.setRunning(this, true)
            }
            refresh()
        }
        col.addView(toggle)

        col.addView(Button(this).apply {
            text = "Test now (captures in 3 seconds)"
            setOnClickListener {
                Prefs.setRunning(this@MainActivity, true)
                startForegroundService(
                    Intent(this@MainActivity, CaptureService::class.java)
                        .setAction(CaptureService.ACTION_CAPTURE)
                )
                Toast.makeText(
                    this@MainActivity,
                    "Go to the screen you want to search",
                    Toast.LENGTH_LONG
                ).show()
                refresh()
            }
        })

        col.addView(
            label(
                "Tips: allow root for this app in KernelSU/Magisk, and turn off battery " +
                        "optimization for it. The volume panel may appear in the capture."
            )
        )

        setContentView(ScrollView(this).apply { addView(col) })
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        Thread {
            val ok = try {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
                val s = p.inputStream.bufferedReader().readText()
                p.waitFor()
                s.contains("uid=0")
            } catch (e: Exception) {
                false
            }
            runOnUiThread {
                status.text = if (ok) "Root: OK" else "Root: not granted - allow this app in KernelSU/Magisk"
            }
        }.start()
    }

    private fun refresh() {
        toggle.text = if (Prefs.running(this)) "Stop service" else "Start service"
    }
}
