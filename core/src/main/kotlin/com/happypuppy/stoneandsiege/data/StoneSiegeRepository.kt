package com.happypuppy.stoneandsiege.data

import com.badlogic.gdx.Gdx
import com.happypuppy.stoneandsiege.sim.CampaignProgress
import com.happypuppy.stoneandsiege.sim.GameSettings
import com.happypuppy.stoneandsiege.sim.StoneSiegeSaveCodec

class StoneSiegeRepository {
    private val prefs by lazy { Gdx.app.getPreferences(PREFS_NAME) }

    fun loadSettings(systemReducedMotion: Boolean): GameSettings = try {
        val hasReduced = prefs.contains(KEY_REDUCED_MOTION)
        GameSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            reducedMotion = if (hasReduced) prefs.getBoolean(KEY_REDUCED_MOTION, false) else systemReducedMotion,
            fantasyMode = prefs.getBoolean(KEY_FANTASY, false),
        )
    } catch (_: Exception) {
        GameSettings(reducedMotion = systemReducedMotion)
    }

    fun saveSettings(settings: GameSettings) {
        try {
            prefs.putBoolean(KEY_SOUND, settings.soundEnabled)
            prefs.putBoolean(KEY_MUSIC, settings.musicEnabled)
            prefs.putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            prefs.putBoolean(KEY_REDUCED_MOTION, settings.reducedMotion)
            prefs.putBoolean(KEY_FANTASY, settings.fantasyMode)
            prefs.flush()
        } catch (_: Exception) {
            // Safe ignore on storage error
        }
    }

    fun loadProgress(): CampaignProgress = try {
        StoneSiegeSaveCodec.decodeProgress(prefs.getString(KEY_PROGRESS, ""))
    } catch (_: Exception) {
        CampaignProgress()
    }

    fun saveProgress(progress: CampaignProgress) {
        try {
            prefs.putString(KEY_PROGRESS, StoneSiegeSaveCodec.encodeProgress(progress))
            prefs.flush()
        } catch (_: Exception) {
            // Safe ignore on storage error
        }
    }

    companion object {
        private const val PREFS_NAME = "stone_and_siege_prefs"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_REDUCED_MOTION = "reduced_motion"
        private const val KEY_FANTASY = "fantasy_mode"
        private const val KEY_PROGRESS = "campaign_progress"
    }
}
