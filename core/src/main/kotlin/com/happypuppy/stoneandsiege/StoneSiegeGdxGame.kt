package com.happypuppy.stoneandsiege

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.stoneandsiege.audio.CastleAudioController
import com.happypuppy.stoneandsiege.data.StoneSiegeRepository
import com.happypuppy.stoneandsiege.render.CastleSprites
import com.happypuppy.stoneandsiege.render.CastleWorldRenderer
import com.happypuppy.stoneandsiege.sim.BuildTool
import com.happypuppy.stoneandsiege.sim.CampaignProgress
import com.happypuppy.stoneandsiege.sim.CastleConfig
import com.happypuppy.stoneandsiege.sim.GamePhase
import com.happypuppy.stoneandsiege.sim.GameSettings
import com.happypuppy.stoneandsiege.sim.ScenarioCatalog
import com.happypuppy.stoneandsiege.sim.SimAudioEvent
import com.happypuppy.stoneandsiege.sim.StoneSiegeEngine
import com.happypuppy.stoneandsiege.sim.StructureType
import com.happypuppy.stoneandsiege.ui.ActiveModal
import com.happypuppy.stoneandsiege.ui.GameUiPalette
import com.happypuppy.stoneandsiege.ui.GameUiPrimitives
import com.happypuppy.stoneandsiege.ui.StartupSplashController
import com.happypuppy.stoneandsiege.ui.StoneSiegeHudAndModals
import kotlin.math.sin

class StoneSiegeGdxGame(
    private val bridge: PlatformBridge = PlatformBridge(),
) : ApplicationAdapter() {

    private lateinit var camera: OrthographicCamera
    private lateinit var viewport: ExtendViewport
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer
    private lateinit var font: BitmapFont
    private val layout = GlyphLayout()
    private val touchWorld = Vector2()

    private val engine = StoneSiegeEngine()
    private val repository = StoneSiegeRepository()
    private val sprites = CastleSprites()
    private val audio = CastleAudioController()
    private val splash = StartupSplashController()

    private lateinit var worldRenderer: CastleWorldRenderer
    private lateinit var hud: StoneSiegeHudAndModals

    private var settings = GameSettings()
    private var progress = CampaignProgress()
    private var notifiedFirstFrame = false
    private var draggingGrid = false
    private var lastDragCol = -1
    private var lastDragRow = -1
    private var lastRecordedVictoryScenario: String? = null
    private val drainedAudio = mutableListOf<SimAudioEvent>()

    override fun create() {
        camera = OrthographicCamera()
        viewport = ExtendViewport(CastleConfig.WORLD_W, CastleConfig.WORLD_H, camera)
        batch = SpriteBatch()
        shapes = ShapeRenderer()

        font = BitmapFont(Gdx.files.internal("fonts/arcade_ui.fnt")).apply {
            region.texture.setFilter(
                com.badlogic.gdx.graphics.Texture.TextureFilter.Linear,
                com.badlogic.gdx.graphics.Texture.TextureFilter.Linear,
            )
            setUseIntegerPositions(false)
        }

        sprites.load()
        audio.load()
        settings = repository.loadSettings(bridge.systemReducedMotionProvider())
        progress = repository.loadProgress()
        applySettingsToControllers()

        worldRenderer = CastleWorldRenderer(sprites)
        hud = StoneSiegeHudAndModals(sprites, bridge)
        hud.selectedScenarioIndex = progress.unlockedScenarioIndex.coerceIn(0, ScenarioCatalog.scenarios.lastIndex)

        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = GameInputProcessor()
    }

    private fun applySettingsToControllers() {
        audio.soundEnabled = settings.soundEnabled
        audio.musicEnabled = settings.musicEnabled
        engine.fantasyMode = settings.fantasyMode
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
        camera.position.set(CastleConfig.WORLD_W * 0.5f, CastleConfig.WORLD_H * 0.5f, 0f)
        camera.update()
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime.coerceIn(0f, CastleConfig.MAX_FRAME_DT)

        if (splash.isActive) {
            splash.step(rawDt, settings.reducedMotion)
        } else if (hud.activeModal == ActiveModal.NONE) {
            engine.step(rawDt)
        }

        // Drain audio & haptic cues
        engine.drainAudioEvents(drainedAudio)
        for (ev in drainedAudio) {
            audio.play(ev)
            if (settings.hapticsEnabled) {
                when (ev) {
                    SimAudioEvent.OIL_SPLASH, SimAudioEvent.WALL_CRUMBLE, SimAudioEvent.RAM_THUD ->
                        bridge.hapticDriver.pulse(HapticStyle.HEAVY)
                    SimAudioEvent.STONE_COMPLETE, SimAudioEvent.HORN_RAID, SimAudioEvent.VICTORY_CHIME ->
                        bridge.hapticDriver.pulse(HapticStyle.MEDIUM)
                    SimAudioEvent.PLACE_BLUEPRINT ->
                        bridge.hapticDriver.pulse(HapticStyle.LIGHT)
                    else -> Unit
                }
            }
        }

        // Persist campaign victory unlock once per run
        if (engine.phase == GamePhase.VICTORY && lastRecordedVictoryScenario != engine.scenario.id) {
            lastRecordedVictoryScenario = engine.scenario.id
            val nextUnlock = (engine.scenario.index + 1).coerceAtMost(ScenarioCatalog.scenarios.lastIndex)
            val prevBest = progress.bestScores[engine.scenario.id] ?: 0
            val updatedScores = progress.bestScores.toMutableMap().apply {
                put(engine.scenario.id, maxOf(prevBest, engine.finalScore))
            }
            progress = progress.copy(
                unlockedScenarioIndex = maxOf(progress.unlockedScenarioIndex, nextUnlock),
                completedScenarioIds = progress.completedScenarioIds + engine.scenario.id,
                bestScores = updatedScores,
            )
            repository.saveProgress(progress)
        }

        // Music routing
        val desiredTrack = when {
            splash.isActive -> CastleAudioController.Track.NONE
            engine.phase == GamePhase.PAUSED || hud.activeModal != ActiveModal.NONE -> CastleAudioController.Track.NONE
            engine.phase == GamePhase.PLAYING && (engine.activeRaidInProgress || engine.finalSiegeTriggered) ->
                CastleAudioController.Track.SIEGE
            engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.TITLE ->
                CastleAudioController.Track.BUILD
            else -> CastleAudioController.Track.NONE
        }
        audio.updateMusic(desiredTrack)

        // Subtle screen shake during heavy impacts (disabled under Reduced Motion)
        val shakeX = if (!settings.reducedMotion && engine.screenShakeTimer > 0f) {
            sin(engine.screenShakeTimer * 65f) * 4f
        } else {
            0f
        }
        camera.position.set(CastleConfig.WORLD_W * 0.5f + shakeX, CastleConfig.WORLD_H * 0.5f, 0f)
        camera.update()

        Gdx.gl.glClearColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = camera.combined
        shapes.projectionMatrix = camera.combined

        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight
        val worldLeft = CastleConfig.WORLD_W * 0.5f - worldW * 0.5f
        val worldBottom = CastleConfig.WORLD_H * 0.5f - worldH * 0.5f
        val screenH = Gdx.graphics.height.coerceAtLeast(1).toFloat()
        val safeInsetsPx = bridge.safeInsetsPxProvider()
        val bottomSafeWorld = (safeInsetsPx.bottom / screenH) * worldH

        if (engine.phase == GamePhase.TITLE) {
            hud.renderTitleScreen(shapes, batch, font, layout, worldLeft, worldBottom, worldW, worldH, settings, progress)
        } else {
            worldRenderer.render(
                engine, shapes, batch, font, layout,
                worldLeft, worldBottom, worldW, worldH, rawDt, settings.reducedMotion,
            )
            hud.renderPlayingHud(
                engine, shapes, batch, font, layout,
                worldLeft, worldBottom, worldW, worldH, settings,
                bottomSafeInset = bottomSafeWorld,
            )
        }

        if (splash.isActive) {
            renderStudioSplash(worldLeft, worldBottom, worldW, worldH)
        }

        if (!notifiedFirstFrame) {
            notifiedFirstFrame = true
            bridge.onFirstFrameRendered()
        }
    }

    private fun renderStudioSplash(worldLeft: Float, worldBottom: Float, worldW: Float, worldH: Float) {
        val bgAlpha = splash.backdropAlpha
        val cAlpha = splash.contentAlpha
        val cx = CastleConfig.WORLD_W * 0.5f
        val cy = CastleConfig.WORLD_H * 0.5f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, bgAlpha)
        shapes.rect(worldLeft, worldBottom, worldW, worldH)

        // Subtle progress bar
        if (cAlpha > 0.05f) {
            val barW = 220f
            shapes.color = Color(0.15f, 0.22f, 0.36f, cAlpha)
            shapes.rect(cx - barW * 0.5f, cy - 126f, barW, 6f)
            shapes.color = Color(GameUiPalette.ACCENT_GOLD.r, GameUiPalette.ACCENT_GOLD.g, GameUiPalette.ACCENT_GOLD.b, cAlpha)
            shapes.rect(cx - barW * 0.5f, cy - 126f, barW * splash.progress, 6f)
        }
        shapes.end()

        if (cAlpha > 0.02f) {
            batch.begin()
            batch.setColor(1f, 1f, 1f, cAlpha)
            batch.draw(sprites.happyPuppyLogo, cx - 54f, cy + 28f, 108f, 108f)
            batch.setColor(1f, 1f, 1f, 1f)
            val gold = Color(GameUiPalette.ACCENT_GOLD.r, GameUiPalette.ACCENT_GOLD.g, GameUiPalette.ACCENT_GOLD.b, cAlpha)
            val white = Color(1f, 1f, 1f, cAlpha)
            val muted = Color(0.75f, 0.82f, 0.90f, cAlpha)
            GameUiPrimitives.drawCenteredText(batch, font, layout, "HAPPY PUPPY APPS PRESENTS", cx, cy + 2f, 0.28f, muted)
            GameUiPrimitives.drawCenteredText(batch, font, layout, "STONE & SIEGE", cx, cy - 48f, 0.62f, gold)
            GameUiPrimitives.drawCenteredText(batch, font, layout, "TAP TO SKIP", cx, cy - 150f, 0.22f, white)
            batch.end()
        }
    }

    override fun pause() {
        audio.pauseAllMusic()
        if (engine.phase == GamePhase.PLAYING) {
            engine.phase = GamePhase.PAUSED
        }
    }

    override fun dispose() {
        batch.dispose()
        shapes.dispose()
        font.dispose()
        sprites.dispose()
        audio.dispose()
    }

    private fun startSelectedScenario(index: Int) {
        lastRecordedVictoryScenario = null
        hud.activeModal = ActiveModal.NONE
        hud.selectedScenarioIndex = index.coerceIn(0, ScenarioCatalog.scenarios.lastIndex)
        engine.startScenario(hud.selectedScenarioIndex, settings.fantasyMode)
        audio.play(SimAudioEvent.UI_CLICK)
    }

    private inner class GameInputProcessor : InputAdapter() {
        override fun keyDown(keycode: Int): Boolean {
            if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                if (splash.isActive) {
                    splash.skip()
                    return true
                }
                if (hud.activeModal != ActiveModal.NONE) {
                    hud.activeModal = ActiveModal.NONE
                    return true
                }
                when (engine.phase) {
                    GamePhase.PLAYING -> engine.phase = GamePhase.PAUSED
                    GamePhase.PAUSED -> engine.phase = GamePhase.PLAYING
                    GamePhase.VICTORY, GamePhase.DEFEAT -> engine.phase = GamePhase.TITLE
                    else -> Unit
                }
                return true
            }
            return false
        }

        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (pointer != 0) return false
            touchWorld.set(screenX.toFloat(), screenY.toFloat())
            viewport.unproject(touchWorld)
            val x = touchWorld.x
            val y = touchWorld.y
            draggingGrid = false

            // 1. Studio Splash (blocks passthrough, tap-to-skip)
            if (splash.isActive) {
                splash.skip()
                return true
            }

            // 2. Shared Settings / Help / About modals (blocks passthrough)
            if (hud.activeModal != ActiveModal.NONE) {
                handleSharedModalTap(x, y)
                return true
            }

            // 3. Title Screen
            if (engine.phase == GamePhase.TITLE) {
                if (hud.titleSettingsRect.contains(x, y)) {
                    hud.activeModal = ActiveModal.SETTINGS
                    audio.play(SimAudioEvent.UI_CLICK)
                    return true
                }
                if (hud.titleAboutRect.contains(x, y)) {
                    hud.activeModal = ActiveModal.ABOUT
                    audio.play(SimAudioEvent.UI_CLICK)
                    return true
                }
                if (hud.titleFantasyRect.contains(x, y)) {
                    settings = settings.copy(fantasyMode = !settings.fantasyMode)
                    repository.saveSettings(settings)
                    applySettingsToControllers()
                    audio.play(SimAudioEvent.UI_CLICK)
                    return true
                }
                if (hud.titlePlayRect.contains(x, y)) {
                    startSelectedScenario(hud.selectedScenarioIndex)
                    return true
                }
                for (i in hud.scenarioCardRects.indices) {
                    if (hud.scenarioCardRects[i].contains(x, y) && i <= progress.unlockedScenarioIndex) {
                        hud.selectedScenarioIndex = i
                        audio.play(SimAudioEvent.UI_CLICK)
                        return true
                    }
                }
                return true
            }

            // 4. Court Dilemma Modal
            if (engine.phase == GamePhase.COURT_EVENT) {
                for (i in hud.courtChoiceRects.indices) {
                    if (hud.courtChoiceRects[i].contains(x, y)) {
                        engine.resolveCourtChoice(i)
                        return true
                    }
                }
                return true
            }

            // 5. Pause / Victory / Defeat Modals
            if (engine.phase == GamePhase.PAUSED) {
                if (hud.modalBtn1Rect.contains(x, y)) {
                    engine.phase = GamePhase.PLAYING
                    audio.play(SimAudioEvent.UI_CLICK)
                } else if (hud.modalBtn2Rect.contains(x, y)) {
                    startSelectedScenario(engine.scenario.index)
                } else if (hud.modalBtn3Rect.contains(x, y)) {
                    engine.phase = GamePhase.TITLE
                    audio.play(SimAudioEvent.UI_CLICK)
                }
                return true
            }

            if (engine.phase == GamePhase.VICTORY || engine.phase == GamePhase.DEFEAT) {
                if (hud.modalBtn1Rect.contains(x, y)) {
                    val nextIdx = if (engine.phase == GamePhase.VICTORY && engine.scenario.index < ScenarioCatalog.scenarios.lastIndex) {
                        engine.scenario.index + 1
                    } else {
                        engine.scenario.index
                    }
                    startSelectedScenario(nextIdx)
                } else if (hud.modalBtn2Rect.contains(x, y)) {
                    engine.phase = GamePhase.TITLE
                    audio.play(SimAudioEvent.UI_CLICK)
                }
                return true
            }

            // 6. Active Playing HUD Buttons
            if (hud.hudPauseRect.contains(x, y)) {
                engine.phase = GamePhase.PAUSED
                audio.play(SimAudioEvent.UI_CLICK)
                return true
            }
            if (hud.hudSettingsRect.contains(x, y)) {
                hud.activeModal = ActiveModal.SETTINGS
                audio.play(SimAudioEvent.UI_CLICK)
                return true
            }
            if (hud.hudHelpRect.contains(x, y)) {
                hud.activeModal = ActiveModal.HELP
                audio.play(SimAudioEvent.UI_CLICK)
                return true
            }
            if (hud.hudSpeedRect.contains(x, y)) {
                engine.toggleFastSpeed()
                return true
            }
            if (hud.beginSiegeRect.contains(x, y)) {
                engine.beginFinalSiege()
                return true
            }

            // Bottom Build & Hire Rail
            val tools = listOf(BuildTool.WALL, BuildTool.TOWER, BuildTool.GATEHOUSE, BuildTool.MOAT, BuildTool.ERASE)
            for (i in hud.railRects.indices) {
                if (hud.railRects[i].contains(x, y)) {
                    when (i) {
                        in 0..4 -> {
                            engine.selectedTool = tools[i]
                            audio.play(SimAudioEvent.UI_CLICK)
                        }
                        5 -> engine.hireArcher(engine.selectedCol, engine.selectedRow)
                        6 -> engine.hireGuard(engine.selectedCol, engine.selectedRow)
                        7 -> engine.hireMason()
                        8 -> engine.cycleTaxRate()
                    }
                    return true
                }
            }

            // Right Siege Command Stack
            if (hud.cmdOilRect.contains(x, y)) {
                engine.triggerBoilingOil(engine.selectedCol, engine.selectedRow)
                return true
            }
            if (hud.cmdVolleyRect.contains(x, y)) {
                engine.triggerFocusVolley()
                return true
            }
            if (hud.cmdPatchRect.contains(x, y)) {
                engine.triggerEmergencyPatch()
                return true
            }

            // Selected tile upgrade / prioritize buttons
            val sel = engine.selectedCell()
            if (sel != null && sel.structure != StructureType.NONE && sel.structure != StructureType.KEEP && sel.structure != StructureType.MOAT) {
                if (!sel.isComplete && hud.ctxPrimaryRect.contains(x, y)) {
                    engine.togglePrioritize(sel.col, sel.row)
                    return true
                }
                if (sel.isComplete && sel.structure == StructureType.WALL && sel.wallTier < 2 && hud.ctxPrimaryRect.contains(x, y)) {
                    engine.upgradeWallToStone(sel.col, sel.row)
                    return true
                }
                if (sel.isComplete && (sel.structure == StructureType.WALL || sel.structure == StructureType.GATEHOUSE) && !sel.hasBoilingOil && hud.ctxSecondaryRect.contains(x, y)) {
                    engine.equipBoilingOil(sel.col, sel.row)
                    return true
                }
            }

            // 7. Tap on 14x10 Castle Playfield Grid (paint blueprints or select tile)
            val col = engine.worldToCol(x)
            val row = engine.worldToRow(y)
            if (engine.isInBounds(col, row)) {
                draggingGrid = true
                lastDragCol = col
                lastDragRow = row
                engine.applyToolAt(col, row, isDrag = false)
                return true
            }

            return true
        }

        override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
            if (!draggingGrid || pointer != 0 || engine.phase != GamePhase.PLAYING || hud.activeModal != ActiveModal.NONE) {
                return false
            }
            touchWorld.set(screenX.toFloat(), screenY.toFloat())
            viewport.unproject(touchWorld)
            val col = engine.worldToCol(touchWorld.x)
            val row = engine.worldToRow(touchWorld.y)
            if (engine.isInBounds(col, row) && (col != lastDragCol || row != lastDragRow)) {
                lastDragCol = col
                lastDragRow = row
                if (engine.selectedTool == BuildTool.WALL || engine.selectedTool == BuildTool.MOAT || engine.selectedTool == BuildTool.ERASE) {
                    engine.applyToolAt(col, row, isDrag = true)
                }
            }
            return true
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (pointer == 0) draggingGrid = false
            return false
        }

        private fun handleSharedModalTap(x: Float, y: Float) {
            if (hud.modalCloseRect.contains(x, y) || !hud.modalCardRect.contains(x, y)) {
                hud.activeModal = ActiveModal.NONE
                audio.play(SimAudioEvent.UI_CLICK)
                return
            }
            if (hud.activeModal == ActiveModal.SETTINGS) {
                for (i in hud.settingsToggleRects.indices) {
                    if (hud.settingsToggleRects[i].contains(x, y)) {
                        settings = when (i) {
                            0 -> settings.copy(soundEnabled = !settings.soundEnabled)
                            1 -> settings.copy(musicEnabled = !settings.musicEnabled)
                            2 -> settings.copy(hapticsEnabled = !settings.hapticsEnabled)
                            3 -> settings.copy(reducedMotion = !settings.reducedMotion)
                            else -> settings.copy(fantasyMode = !settings.fantasyMode)
                        }
                        repository.saveSettings(settings)
                        applySettingsToControllers()
                        audio.play(SimAudioEvent.UI_CLICK)
                        return
                    }
                }
            } else if (hud.activeModal == ActiveModal.ABOUT) {
                if (hud.aboutPrivacyRect.contains(x, y)) {
                    bridge.onOpenPrivacyPolicy()
                    audio.play(SimAudioEvent.UI_CLICK)
                } else if (hud.aboutRateRect.contains(x, y)) {
                    bridge.onRateApp()
                    audio.play(SimAudioEvent.UI_CLICK)
                }
            }
        }
    }
}
