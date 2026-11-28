package com.mochi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mochi.app.data.DataStoreSettingsRepository
import com.mochi.app.ui.MochiTheme
import com.mochi.app.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    private val settingsRepository by lazy {
        DataStoreSettingsRepository(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MochiTheme {
                SettingsScreen(repository = settingsRepository)
            }
        }
    }
}
