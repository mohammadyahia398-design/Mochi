package com.mochi.glass

import android.util.Log

/** Tiny logger so rendering failures are visible in logcat under one tag. */
internal object GlassLog {
    private const val TAG = "MochiGlass"

    fun i(message: String) {
        Log.i(TAG, message)
    }

    fun w(message: String, error: Throwable? = null) {
        Log.w(TAG, message, error)
    }
}
