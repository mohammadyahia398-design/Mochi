package com.mochi.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

/** Minimal launcher shell. The settings and per-app controls are reserved for Batch 3. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val message = """
            MOCHI

            Instagram Liquid Glass adapter is included.

            Enable MOCHI for Instagram in a compatible Xposed framework.
            The settings and control panel will be added in Batch 3.

            Runtime compatibility with your device has not yet been verified.
        """.trimIndent()
        setContentView(TextView(this).apply {
            text = message
            textSize = 16f
            setPadding(32, 48, 32, 48)
        })
    }
}
