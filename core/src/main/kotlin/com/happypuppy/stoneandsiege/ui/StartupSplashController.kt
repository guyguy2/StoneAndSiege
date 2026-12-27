package com.happypuppy.stoneandsiege.ui

/**
 * Pure-Kotlin startup splash timing controller (tap-to-skip ~1.1s Happy Puppy intro, Reduced Motion aware).
 */
class StartupSplashController(
    private val fadeInDuration: Float = 0.22f,
    private val holdDuration: Float = 0.88f,
    private val fadeOutDuration: Float = 0.26f,
    private val reducedMotionHoldDuration: Float = 0.90f,
) {
    private var elapsed: Float = 0f
    private var skipped: Boolean = false
    private var lastReducedMotion: Boolean = false

    val isActive: Boolean
        get() {
            if (skipped) return false
            val target = if (lastReducedMotion) reducedMotionHoldDuration else fadeInDuration + holdDuration + fadeOutDuration
            return elapsed < target
        }

    val contentAlpha: Float
        get() {
            if (!isActive) return 0f
            if (lastReducedMotion) return 1f
            val holdEnd = fadeInDuration + holdDuration
            val outDur = fadeOutDuration * 0.5f
            return when {
                elapsed < fadeInDuration -> (elapsed / fadeInDuration).coerceIn(0f, 1f)
                elapsed < holdEnd -> 1f
                else -> (1f - (elapsed - holdEnd) / outDur).coerceIn(0f, 1f)
            }
        }

    val backdropAlpha: Float
        get() {
            if (!isActive) return 0f
            if (lastReducedMotion) return 1f
            val start = fadeInDuration + holdDuration + fadeOutDuration * 0.5f
            val dur = fadeOutDuration * 0.5f
            return if (elapsed < start) 1f else (1f - (elapsed - start) / dur).coerceIn(0f, 1f)
        }

    val progress: Float
        get() {
            if (skipped) return 1f
            val vis = if (lastReducedMotion) reducedMotionHoldDuration else fadeInDuration + holdDuration
            return (elapsed / vis).coerceIn(0f, 1f)
        }

    fun step(rawDt: Float, reducedMotion: Boolean) {
        lastReducedMotion = reducedMotion
        if (!isActive) return
        elapsed += rawDt.coerceIn(0f, 0.05f)
    }

    fun skip(): Boolean {
        if (!isActive) return false
        skipped = true
        return true
    }
}
