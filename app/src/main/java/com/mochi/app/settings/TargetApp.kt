package com.mochi.app.settings

enum class TargetApp(
    val id: String,
    val title: String,
    val packageName: String,
    val supportedInThisBuild: Boolean,
) {
    INSTAGRAM("instagram", "Instagram", "com.instagram.android", true),
    WHATSAPP("whatsapp", "WhatsApp", "com.whatsapp", false),
    YOUTUBE("youtube", "YouTube", "com.google.android.youtube", false),
    TIKTOK("tiktok", "TikTok", "com.zhiliaoapp.musically", false),
    DOUYIN("douyin", "Douyin", "com.ss.android.ugc.aweme", false),
}
