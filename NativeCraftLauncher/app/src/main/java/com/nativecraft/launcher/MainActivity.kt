package com.nativecraft.launcher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var surface: StrictGlesSurface

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            text = "正在检测原生 OpenGL ES 3.2 和 LWJGL…"
            textSize = 16f
            setPadding(24, 18, 24, 18)
        }
        surface = StrictGlesSurface(this) { result ->
            runOnUiThread { status.text = result }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(status, LinearLayout.LayoutParams(-1, -2))
            addView(Button(this@MainActivity).apply {
                text = "启动 SDL + 原生 GLES 测试"
                setOnClickListener {
                    startActivity(Intent(this@MainActivity, NativeCraftGameActivity::class.java))
                }
            }, LinearLayout.LayoutParams(-1, -2))
            addView(surface, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(root)
        Thread {
            val result = runCatching { LwjglNativeSmoke.verify(this) }
                .fold(
                    onSuccess = { it },
                    onFailure = { "LWJGL native test FAILED\n${it.javaClass.simpleName}: ${it.message}" }
                )
            runOnUiThread { status.text = status.text.toString() + "\n\n" + result }
        }.start()
    }

    override fun onResume() { super.onResume(); surface.onResume() }
    override fun onPause() { surface.onPause(); super.onPause() }
}
