package com.happypuppy.stoneandsiege.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.Disposable
import com.happypuppy.stoneandsiege.sim.SimAudioEvent
import java.util.EnumMap

class CastleAudioController : Disposable {
    private val sounds = EnumMap<SimAudioEvent, Sound>(SimAudioEvent::class.java)
    private val lastPlayedMs = EnumMap<SimAudioEvent, Long>(SimAudioEvent::class.java)
    private var buildMusic: Music? = null
    private var siegeMusic: Music? = null
    private var activeTrack: Track = Track.NONE

    var soundEnabled: Boolean = true
    var musicEnabled: Boolean = true

    enum class Track {
        NONE,
        BUILD,
        SIEGE,
    }

    fun load() {
        loadSound(SimAudioEvent.UI_CLICK, "sfx/ui_click.wav")
        loadSound(SimAudioEvent.PLACE_BLUEPRINT, "sfx/place_blueprint.wav")
        loadSound(SimAudioEvent.HAMMER_TICK, "sfx/hammer_tick.wav")
        loadSound(SimAudioEvent.STONE_COMPLETE, "sfx/stone_complete.wav")
        loadSound(SimAudioEvent.COIN_TAX, "sfx/coin_tax.wav")
        loadSound(SimAudioEvent.HORN_RAID, "sfx/horn_raid.wav")
        loadSound(SimAudioEvent.BOW_TWANG, "sfx/bow_twang.wav")
        loadSound(SimAudioEvent.OIL_SPLASH, "sfx/oil_splash.wav")
        loadSound(SimAudioEvent.RAM_THUD, "sfx/ram_thud.wav")
        loadSound(SimAudioEvent.WALL_CRUMBLE, "sfx/wall_crumble.wav")
        loadSound(SimAudioEvent.COURT_FANFARE, "sfx/court_fanfare.wav")
        loadSound(SimAudioEvent.VICTORY_CHIME, "sfx/victory_chime.wav")

        buildMusic = loadMusic("music/build_march.wav")
        siegeMusic = loadMusic("music/siege_drums.wav")
    }

    private fun loadSound(event: SimAudioEvent, path: String) {
        try {
            val file = Gdx.files.internal(path)
            if (file.exists()) {
                sounds[event] = Gdx.audio.newSound(file)
            }
        } catch (_: Exception) {
        }
    }

    private fun loadMusic(path: String): Music? = try {
        val file = Gdx.files.internal(path)
        if (file.exists()) {
            Gdx.audio.newMusic(file).apply {
                isLooping = true
                volume = 0.55f
            }
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }

    fun play(event: SimAudioEvent) {
        if (!soundEnabled) return
        val now = System.currentTimeMillis()
        val prev = lastPlayedMs[event] ?: 0L
        if (now - prev < 45L) return
        lastPlayedMs[event] = now
        val vol = when (event) {
            SimAudioEvent.HAMMER_TICK -> 0.50f
            SimAudioEvent.BOW_TWANG -> 0.55f
            else -> 0.85f
        }
        sounds[event]?.play(vol)
    }

    fun updateMusic(desired: Track) {
        if (!musicEnabled || desired == Track.NONE) {
            pauseAllMusic()
            activeTrack = Track.NONE
            return
        }
        if (activeTrack == desired) {
            val current = if (desired == Track.BUILD) buildMusic else siegeMusic
            if (current != null && !current.isPlaying) current.play()
            return
        }
        pauseAllMusic()
        activeTrack = desired
        val next = if (desired == Track.BUILD) buildMusic else siegeMusic
        next?.play()
    }

    fun pauseAllMusic() {
        try {
            buildMusic?.pause()
            siegeMusic?.pause()
        } catch (_: Exception) {
        }
    }

    override fun dispose() {
        sounds.values.forEach { it.dispose() }
        sounds.clear()
        buildMusic?.dispose()
        siegeMusic?.dispose()
        buildMusic = null
        siegeMusic = null
    }
}
