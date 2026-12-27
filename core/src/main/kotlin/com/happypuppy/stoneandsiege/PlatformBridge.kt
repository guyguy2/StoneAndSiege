package com.happypuppy.stoneandsiege

data class SafeInsets(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
)

enum class HapticStyle {
    LIGHT,
    MEDIUM,
    HEAVY,
}

interface HapticDriver {
    fun pulse(style: HapticStyle)
}

object NoOpHapticDriver : HapticDriver {
    override fun pulse(style: HapticStyle) = Unit
}

object AppStoreLinks {
    const val PRIVACY_POLICY_URL = "https://guyguy2.github.io/StoneAndSiege/privacy.html"

    fun playStoreMarketUri(packageName: String): String = "market://details?id=$packageName"
    fun playStoreWebUrl(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"
}

data class PlatformBridge(
    val hapticDriver: HapticDriver = NoOpHapticDriver,
    val safeInsetsPxProvider: () -> SafeInsets = { SafeInsets() },
    val systemReducedMotionProvider: () -> Boolean = { false },
    val appVersionName: String = "1.0.0",
    val appVersionCode: Int = 1,
    val onRateApp: () -> Unit = {},
    val onOpenPrivacyPolicy: () -> Unit = {},
    val rateAppSubtitle: String = "Rate on Google Play",
    val onFirstFrameRendered: () -> Unit = {},
)
