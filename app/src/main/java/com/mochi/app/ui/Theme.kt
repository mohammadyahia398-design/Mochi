package com.mochi.app.ui

import androidx.compose.runtime.Composable

/**
 * Entry point for MOCHI's independent design language.
 * Visual tokens and components are owned by this app; no Material theme is installed.
 */
@Composable
fun MochiTheme(content: @Composable () -> Unit) {
    content()
}
