package com.mochi.app.settings

data class MochiSettings(
    val apps: Map<TargetApp, AppGlassSettings> =
        TargetApp.entries.associateWith { app -> AppGlassSettings.defaultsFor(app) },
) {
    operator fun get(app: TargetApp): AppGlassSettings =
        apps[app] ?: AppGlassSettings.defaultsFor(app)
}
