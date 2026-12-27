package com.happypuppy.stoneandsiege.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.stoneandsiege.PlatformBridge
import com.happypuppy.stoneandsiege.render.CastleSprites
import com.happypuppy.stoneandsiege.sim.BuildTool
import com.happypuppy.stoneandsiege.sim.CampaignProgress
import com.happypuppy.stoneandsiege.sim.CastleConfig
import com.happypuppy.stoneandsiege.sim.GamePhase
import com.happypuppy.stoneandsiege.sim.GameSettings
import com.happypuppy.stoneandsiege.sim.ScenarioCatalog
import com.happypuppy.stoneandsiege.sim.SimSpeed
import com.happypuppy.stoneandsiege.sim.StoneSiegeEngine
import com.happypuppy.stoneandsiege.sim.StructureType
import kotlin.math.ceil
import kotlin.math.max

enum class ActiveModal {
    NONE,
    SETTINGS,
    HELP,
    ABOUT,
}

/**
 * Option A HappyPuppyApps HUD, Title Screen, Court Dilemma Modal, and Settings/About/Help overlays.
 */
class StoneSiegeHudAndModals(
    private val sprites: CastleSprites,
    private val bridge: PlatformBridge,
) {
    var activeModal: ActiveModal = ActiveModal.NONE
    var selectedScenarioIndex: Int = 0

    // Reusable HitRects (zero per-frame allocations)
    val titlePlayRect = HitRect()
    val titleFantasyRect = HitRect()
    val titleSettingsRect = HitRect()
    val titleAboutRect = HitRect()
    val scenarioCardRects = Array(4) { HitRect() }

    val hudHelpRect = HitRect()
    val hudSpeedRect = HitRect()
    val hudSettingsRect = HitRect()
    val hudPauseRect = HitRect()
    val beginSiegeRect = HitRect()

    val railRects = Array(9) { HitRect() }
    val cmdOilRect = HitRect()
    val cmdVolleyRect = HitRect()
    val cmdPatchRect = HitRect()
    val ctxPrimaryRect = HitRect()
    val ctxSecondaryRect = HitRect()

    val courtChoiceRects = Array(3) { HitRect() }
    val modalCardRect = HitRect()
    val modalCloseRect = HitRect()
    val modalBtn1Rect = HitRect()
    val modalBtn2Rect = HitRect()
    val modalBtn3Rect = HitRect()
    val settingsToggleRects = Array(5) { HitRect() }
    val aboutPrivacyRect = HitRect()
    val aboutRateRect = HitRect()

    fun renderTitleScreen(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
        settings: GameSettings,
        progress: CampaignProgress,
    ) {
        // 1. Cover-aspect 16-bit castle valley backdrop
        batch.begin()
        val bg = sprites.bgTitleKeep
        val scale = max(worldW / bg.width.toFloat(), worldH / bg.height.toFloat())
        val drawW = bg.width * scale
        val drawH = bg.height * scale
        batch.setColor(0.92f, 0.92f, 0.95f, 1f)
        batch.draw(bg, worldLeft + (worldW - drawW) * 0.5f, worldBottom + (worldH - drawH) * 0.5f, drawW, drawH)
        batch.setColor(1f, 1f, 1f, 1f)
        batch.end()

        // 2. Dark readability scrim & cards
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.03f, 0.05f, 0.10f, 0.56f)
        shapes.rect(worldLeft, worldBottom, worldW, worldH)

        // Top-right Settings & About Tier 1 icon buttons
        val topY = worldBottom + worldH - 60f
        titleAboutRect.set(worldLeft + worldW - 60f, topY, 48f, 48f)
        titleSettingsRect.set(titleAboutRect.x - 56f, topY, 48f, 48f)
        GameUiPrimitives.drawButton(shapes, titleSettingsRect, GameUiPalette.SURFACE_HUD, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, titleAboutRect, GameUiPalette.SURFACE_HUD, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawGearIcon(shapes, titleSettingsRect.x + 24f, titleSettingsRect.y + 24f, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_HUD)
        GameUiPrimitives.drawInfoIcon(shapes, titleAboutRect.x + 24f, titleAboutRect.y + 24f, GameUiPalette.TEXT_PRIMARY)

        // 4 Scenario selector cards
        val cardW = 196f
        val cardH = 112f
        val gap = 14f
        val totalW = 4 * cardW + 3 * gap
        val startX = worldLeft + (worldW - totalW) * 0.5f
        val cardY = 170f
        for (i in 0 until 4) {
            val rect = scenarioCardRects[i].set(startX + i * (cardW + gap), cardY, cardW, cardH)
            val isSelected = i == selectedScenarioIndex
            val unlocked = i <= progress.unlockedScenarioIndex
            val border = when {
                isSelected -> GameUiPalette.ACCENT_GOLD
                unlocked -> GameUiPalette.BORDER_SUBTLE
                else -> Color.valueOf("1E293B")
            }
            val fill = if (isSelected) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.SURFACE_CARD
            GameUiPrimitives.drawCard(shapes, rect, fill = fill, border = border, radius = 12f, borderWidth = if (isSelected) 2.5f else 1.5f)
        }

        // Fantasy Mode pill + PLAY CTA
        val cx = worldLeft + worldW * 0.5f
        titleFantasyRect.set(cx - 210f, 76f, 200f, 54f)
        titlePlayRect.set(cx + 10f, 76f, 200f, 54f)

        val fantasyFill = if (settings.fantasyMode) Color.valueOf("4C1D95") else GameUiPalette.SURFACE_HUD
        val fantasyBorder = if (settings.fantasyMode) GameUiPalette.ACCENT_PURPLE else GameUiPalette.BORDER_SUBTLE
        GameUiPrimitives.drawButton(shapes, titleFantasyRect, fantasyFill, fantasyBorder, radius = 12f)
        GameUiPrimitives.drawButton(shapes, titlePlayRect, GameUiPalette.ACCENT_GOLD, Color.valueOf("FEF08A"), radius = 12f)
        shapes.end()

        // 3. Text & crest sprites
        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "STONE & SIEGE",
            centerX = cx, centerY = 444f, scale = 0.82f, color = GameUiPalette.ACCENT_GOLD, shadow = true,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "BUILD YOUR KEEP - RULE THE COURT - HOLD THE WALLS",
            centerX = cx, centerY = 392f, scale = 0.30f, color = GameUiPalette.TEXT_PRIMARY, shadow = true,
        )

        // Small Keep crest (clear of subtitle) + Ogre preview on Fantasy toggle
        batch.draw(sprites.structKeep, cx - 326f, 414f, 64f, 64f)
        if (settings.fantasyMode) {
            batch.draw(sprites.enemyOgre, titleFantasyRect.x + 8f, titleFantasyRect.y + 6f, 40f, 42f)
        }

        for (i in 0 until 4) {
            val spec = ScenarioCatalog.byIndex(i)
            val rect = scenarioCardRects[i]
            val unlocked = i <= progress.unlockedScenarioIndex
            val done = spec.id in progress.completedScenarioIds
            val titleColor = if (unlocked) GameUiPalette.TEXT_PRIMARY else Color.valueOf("64748B")
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, "${i + 1}. ${spec.title}",
                rect.x + rect.w * 0.5f, rect.y + rect.h - 24f, scale = 0.29f, color = titleColor, maxWidth = rect.w - 16f,
            )
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, spec.subtitle,
                rect.x + rect.w * 0.5f, rect.y + 54f, scale = 0.21f, color = GameUiPalette.TEXT_SECONDARY, maxWidth = rect.w - 18f,
            )
            val badge = when {
                done -> "CLAIMED - BEST ${progress.bestScores[spec.id] ?: 0}"
                unlocked -> "${spec.charter.minWalls}W ${spec.charter.minTowers}T ${spec.charter.minGates}G"
                else -> "LOCKED"
            }
            val badgeColor = if (done) GameUiPalette.ACCENT_SUCCESS else if (unlocked) GameUiPalette.ACCENT_PRIMARY else Color.valueOf("64748B")
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, badge,
                rect.x + rect.w * 0.5f, rect.y + 22f, scale = 0.22f, color = badgeColor, maxWidth = rect.w - 14f,
            )
        }

        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            if (settings.fantasyMode) "FANTASY: ON" else "FANTASY: OFF",
            titleFantasyRect.x + titleFantasyRect.w * 0.5f + (if (settings.fantasyMode) 14f else 0f),
            titleFantasyRect.y + 28f,
            scale = 0.30f,
            color = GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "PLAY CASTLE",
            titlePlayRect.x + titlePlayRect.w * 0.5f, titlePlayRect.y + 28f,
            scale = 0.36f, color = Color.valueOf("0B1020"),
        )
        batch.end()

        renderSharedModalsIfAny(shapes, batch, font, layout, worldLeft, worldBottom, worldW, worldH, settings)
    }

    fun renderPlayingHud(
        engine: StoneSiegeEngine,
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
        settings: GameSettings,
        bottomSafeInset: Float = 0f,
    ) {
        val safeBottom = bottomSafeInset.coerceIn(0f, 36f)
        val topControls = StoneSiegeUiControls.topHudControls(worldW, worldH)
        hudHelpRect.set(worldLeft + topControls[0].bounds.x, worldBottom + topControls[0].bounds.y, 48f, 48f)
        hudSpeedRect.set(worldLeft + topControls[1].bounds.x, worldBottom + topControls[1].bounds.y, 48f, 48f)
        hudSettingsRect.set(worldLeft + topControls[2].bounds.x, worldBottom + topControls[2].bounds.y, 48f, 48f)
        hudPauseRect.set(worldLeft + topControls[3].bounds.x, worldBottom + topControls[3].bounds.y, 48f, 48f)

        val railControls = StoneSiegeUiControls.bottomBuildRailControls(worldW, bottomInset = safeBottom)
        for (i in railRects.indices) {
            val b = railControls[i].bounds
            railRects[i].set(worldLeft + b.x, worldBottom + b.y, b.w, b.h)
        }

        val siegeControls = StoneSiegeUiControls.siegeCommandControls(worldW)
        cmdOilRect.set(worldLeft + siegeControls[0].bounds.x, worldBottom + siegeControls[0].bounds.y, siegeControls[0].bounds.w, siegeControls[0].bounds.h)
        cmdVolleyRect.set(worldLeft + siegeControls[1].bounds.x, worldBottom + siegeControls[1].bounds.y, siegeControls[1].bounds.w, siegeControls[1].bounds.h)
        cmdPatchRect.set(worldLeft + siegeControls[2].bounds.x, worldBottom + siegeControls[2].bounds.y, siegeControls[2].bounds.w, siegeControls[2].bounds.h)

        val panelX = cmdOilRect.x
        val panelW = cmdOilRect.w
        ctxPrimaryRect.set(panelX, 344f, panelW, 50f)
        ctxSecondaryRect.set(panelX, 286f, panelW, 50f)

        if (engine.charterStatus.complete && !engine.finalSiegeTriggered) {
            beginSiegeRect.set(panelX - 18f, 404f, panelW + 18f, 54f)
        } else {
            beginSiegeRect.set(0f, 0f, 0f, 0f)
        }

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Top HUD Strip
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(worldLeft, worldBottom + worldH - 58f, worldW, 58f)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(worldLeft, worldBottom + worldH - 59f, worldW, 1.5f)

        // Resource icons (Gold, Stone)
        val topMidY = worldBottom + worldH - 29f
        GameUiPrimitives.drawCoinIcon(shapes, worldLeft + 24f, topMidY, GameUiPalette.ACCENT_GOLD)
        GameUiPrimitives.drawStoneIcon(shapes, worldLeft + 108f, topMidY, GameUiPalette.TEXT_SECONDARY)

        // 3 Faction Meters (Nobles, Church, Peasants)
        drawFactionMeter(shapes, worldLeft + 266f, topMidY, engine.noblesFavor, GameUiPalette.ACCENT_DANGER, 0)
        drawFactionMeter(shapes, worldLeft + 362f, topMidY, engine.churchFavor, GameUiPalette.ACCENT_PRIMARY, 1)
        drawFactionMeter(shapes, worldLeft + 458f, topMidY, engine.peasantsFavor, GameUiPalette.ACCENT_SUCCESS, 2)

        // Charter progress pill
        val charterX = worldLeft + 558f
        GameUiPrimitives.drawRoundedRectFilled(shapes, charterX, topMidY - 17f, 152f, 34f, 10f, GameUiPalette.SURFACE_ELEVATED)
        val barW = 144f * (engine.charterStatus.percent / 100f)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, charterX + 4f, topMidY - 13f, barW, 5f, 2f,
            if (engine.charterStatus.complete) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_GOLD,
        )

        // Top-right Tier 1 icon buttons
        GameUiPrimitives.drawButton(shapes, hudHelpRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawHelpIcon(shapes, hudHelpRect.x + 24f, hudHelpRect.y + 24f, GameUiPalette.TEXT_PRIMARY)

        val speedFill = when (engine.speed) {
            SimSpeed.FAST -> Color.valueOf("0E7490")
            SimSpeed.PAUSED -> Color.valueOf("92400E")
            SimSpeed.NORMAL -> GameUiPalette.SURFACE_ELEVATED
        }
        val speedBorder = if (engine.speed == SimSpeed.PAUSED) GameUiPalette.ACCENT_GOLD else GameUiPalette.BORDER_SUBTLE
        GameUiPrimitives.drawButton(shapes, hudSpeedRect, speedFill, speedBorder)
        when (engine.speed) {
            SimSpeed.FAST -> GameUiPrimitives.drawFastForwardIcon(shapes, hudSpeedRect.x + 24f, hudSpeedRect.y + 24f, GameUiPalette.TEXT_PRIMARY)
            SimSpeed.PAUSED -> GameUiPrimitives.drawPauseIcon(shapes, hudSpeedRect.x + 24f, hudSpeedRect.y + 24f, GameUiPalette.ACCENT_GOLD)
            SimSpeed.NORMAL -> GameUiPrimitives.drawPlayTriangle(shapes, hudSpeedRect.x + 24f, hudSpeedRect.y + 24f, 14f, GameUiPalette.TEXT_PRIMARY)
        }

        GameUiPrimitives.drawButton(shapes, hudSettingsRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawGearIcon(shapes, hudSettingsRect.x + 24f, hudSettingsRect.y + 24f, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED)

        GameUiPrimitives.drawButton(shapes, hudPauseRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawPauseIcon(shapes, hudPauseRect.x + 24f, hudPauseRect.y + 24f, GameUiPalette.TEXT_PRIMARY)

        // Bottom Build & Hire Rail background (cleared above gesture bar, clear of grid at y=96)
        val railBarH = 64f + safeBottom
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(worldLeft, worldBottom, worldW, railBarH)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(worldLeft, worldBottom + railBarH, worldW, 1.5f)

        val toolIndices = listOf(BuildTool.WALL, BuildTool.TOWER, BuildTool.GATEHOUSE, BuildTool.MOAT, BuildTool.ERASE)
        for (i in railRects.indices) {
            val active = i < toolIndices.size && engine.selectedTool == toolIndices[i]
            val fill = if (active) Color.valueOf("1E3A5F") else GameUiPalette.SURFACE_ELEVATED
            val border = if (active) GameUiPalette.ACCENT_GOLD else GameUiPalette.BORDER_SUBTLE
            GameUiPrimitives.drawButton(shapes, railRects[i], fill, border, radius = 9f)
        }

        // Vector icons for Moat (idx 3), Clear (idx 4), and Tax (idx 8) on bottom rail
        run {
            val rm = railRects[3]
            shapes.color = Color.valueOf("216A94")
            shapes.rect(rm.x + 8f, rm.y + 15f, 18f, 20f)
            shapes.color = Color.valueOf("73C7ED")
            shapes.rect(rm.x + 11f, rm.y + 26f, 10f, 2.5f)
            shapes.rect(rm.x + 13f, rm.y + 20f, 9f, 2.5f)

            val rc = railRects[4]
            GameUiPrimitives.drawCloseIcon(shapes, rc.x + 17f, rc.y + 26f, GameUiPalette.ACCENT_DANGER)

            val rt = railRects[8]
            GameUiPrimitives.drawCoinIcon(shapes, rt.x + 17f, rt.y + 26f, GameUiPalette.ACCENT_GOLD)
        }

        // Live Charter Checklist Card (top-right above context stack when Final Siege CTA not active)
        if (beginSiegeRect.w <= 0f) {
            GameUiPrimitives.drawRoundedRectFilled(shapes, panelX - 6f, 402f, panelW + 6f, 70f, 10f, GameUiPalette.SURFACE_HUD)
            shapes.color = GameUiPalette.BORDER_SUBTLE
            shapes.rect(panelX - 6f, 402f, panelW + 6f, 1.5f)
        }

        // Right-side Siege Command Buttons
        val oilReady = engine.hasReadyBoilingOil()
        GameUiPrimitives.drawButton(
            shapes, cmdOilRect,
            if (oilReady) Color.valueOf("9A3412") else GameUiPalette.SURFACE_HUD,
            if (oilReady) GameUiPalette.ACCENT_GOLD else GameUiPalette.BORDER_SUBTLE,
        )
        val volleyReady = engine.volleyCooldown <= 0f && engine.enemies.isNotEmpty()
        GameUiPrimitives.drawButton(
            shapes, cmdVolleyRect,
            if (volleyReady) Color.valueOf("1E3A8A") else GameUiPalette.SURFACE_HUD,
            if (volleyReady) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE,
        )
        val patchReady = engine.patchCooldown <= 0f && engine.stone >= CastleConfig.PATCH_STONE_COST
        GameUiPrimitives.drawButton(
            shapes, cmdPatchRect,
            if (patchReady) Color.valueOf("065F46") else GameUiPalette.SURFACE_HUD,
            if (patchReady) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.BORDER_SUBTLE,
        )

        // Context tile upgrade/prioritize buttons
        val sel = engine.selectedCell()
        if (sel != null && sel.structure != StructureType.NONE && sel.structure != StructureType.KEEP && sel.structure != StructureType.MOAT) {
            if (!sel.isComplete) {
                val fill = if (sel.prioritized) GameUiPalette.ACCENT_GOLD else GameUiPalette.SURFACE_ELEVATED
                GameUiPrimitives.drawButton(shapes, ctxPrimaryRect, fill, GameUiPalette.ACCENT_GOLD)
            } else {
                if (sel.structure == StructureType.WALL && sel.wallTier < 2) {
                    GameUiPrimitives.drawButton(shapes, ctxPrimaryRect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
                }
                if ((sel.structure == StructureType.WALL || sel.structure == StructureType.GATEHOUSE) && !sel.hasBoilingOil) {
                    GameUiPrimitives.drawButton(shapes, ctxSecondaryRect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_GOLD)
                }
            }
        }

        // BEGIN FINAL SIEGE glowing CTA
        if (beginSiegeRect.w > 0f) {
            GameUiPrimitives.drawButton(shapes, beginSiegeRect, GameUiPalette.ACCENT_GOLD, Color.valueOf("FEF08A"), radius = 12f)
        }

        // Top floating alert banner (raid warning, build-pause indicator, or status message)
        val bannerText = when {
            engine.raidWarningTimer > 0f -> "RAID FROM ${engine.raidWarningEdge?.name} IN ${ceil(engine.raidWarningTimer).toInt()}s!"
            engine.speed == SimSpeed.PAUSED -> "BUILD PAUSED - PAINT BLUEPRINTS (TAP SPEED TO RESUME)"
            engine.bannerMessageTimer > 0f -> engine.bannerBannerMessage
            else -> ""
        }
        if (bannerText.isNotEmpty()) {
            val pillW = 480f
            val pillX = worldLeft + (worldW - pillW) * 0.5f - 40f
            val pillBg = when {
                engine.raidWarningTimer > 0f -> Color(0.55f, 0.11f, 0.18f, 0.92f)
                engine.speed == SimSpeed.PAUSED -> Color(0.52f, 0.28f, 0.04f, 0.92f)
                else -> Color(0.07f, 0.10f, 0.19f, 0.90f)
            }
            GameUiPrimitives.drawRoundedRectFilled(shapes, pillX, worldBottom + worldH - 96f, pillW, 30f, 10f, pillBg)
        }
        shapes.end()

        // HUD text & mini sprites
        batch.begin()
        GameUiPrimitives.drawLeftText(batch, font, layout, "${engine.gold}g", worldLeft + 38f, topMidY, 0.34f, GameUiPalette.ACCENT_GOLD)
        GameUiPrimitives.drawLeftText(batch, font, layout, "${engine.stone}s", worldLeft + 122f, topMidY, 0.34f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, font, layout, "M:${engine.masons.size}/${CastleConfig.MAX_MASONS}", worldLeft + 186f, topMidY, 0.30f, GameUiPalette.ACCENT_PRIMARY)

        val charterText = if (engine.charterStatus.complete) {
            "CHARTER 100%"
        } else {
            val enc = if (engine.charterStatus.enclosed) "OK" else "OPEN"
            "CHARTER ${engine.charterStatus.percent}% ($enc)"
        }
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, charterText, charterX + 76f, topMidY + 3f, 0.24f,
            if (engine.charterStatus.complete) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_PRIMARY,
            maxWidth = 144f,
        )

        // Bottom rail mini 16-bit sprites + concise Tier 2 labels
        val railLabels = arrayOf(
            "WALL" to "8s 6g",
            "TOWER" to "18s 16g",
            "GATE" to "16s 18g",
            "MOAT" to "10g",
            "CLEAR" to "REFUND",
            "ARCHER" to "20g",
            "GUARD" to "18g",
            "MASON" to "25g",
            "TAX" to engine.taxRate.label,
        )
        for (i in railRects.indices) {
            val r = railRects[i]
            val (top, sub) = railLabels[i]
            when (i) {
                0 -> {
                    val tw = sprites.structWallStone.width
                    val sw = (tw * 0.52f).toInt().coerceAtLeast(1)
                    batch.draw(sprites.structWallStone, r.x + 6f, r.y + 13f, 22f, 22f, (tw - sw) / 2, 0, sw, sprites.structWallStone.height, false, false)
                }
                1 -> batch.draw(sprites.structTower, r.x + 10f, r.y + 9f, 14f, 32f)
                2 -> batch.draw(sprites.structGatehouse, r.x + 5f, r.y + 14f, 24f, 20f)
                5 -> batch.draw(sprites.unitArcher, r.x + 7f, r.y + 11f, 20f, 28f)
                6 -> batch.draw(sprites.unitGuard, r.x + 6f, r.y + 11f, 23f, 27f)
                7 -> batch.draw(sprites.unitMason, r.x + 7f, r.y + 11f, 20f, 27f)
            }
            val subColor = if (i == 8) GameUiPalette.ACCENT_GOLD else GameUiPalette.TEXT_SECONDARY
            val textCx = r.x + 57f
            GameUiPrimitives.drawCenteredText(batch, font, layout, top, textCx, r.y + 35f, 0.22f, GameUiPalette.TEXT_PRIMARY, maxWidth = 54f)
            GameUiPrimitives.drawCenteredText(batch, font, layout, sub, textCx, r.y + 15f, 0.19f, subColor, maxWidth = 54f)
        }

        // Live Charter Checklist Card text
        if (beginSiegeRect.w <= 0f) {
            val req = engine.scenario.charter
            val st = engine.charterStatus
            GameUiPrimitives.drawCenteredText(batch, font, layout, "CHARTER GOALS", panelX + panelW * 0.5f - 3f, 460f, 0.20f, GameUiPalette.ACCENT_GOLD)
            val line1 = "W:${st.builtWalls}/${req.minWalls}  T:${st.builtTowers}/${req.minTowers}"
            val line2 = if (req.minMoats > 0) {
                "G:${st.builtGates}/${req.minGates}  M:${st.builtMoats}/${req.minMoats}"
            } else {
                "G:${st.builtGates}/${req.minGates}  ${if (st.enclosed) "RING: OK" else "RING: OPEN"}"
            }
            val line3 = if (req.minMoats > 0) (if (st.enclosed) "RING: CLOSED" else "RING: OPEN") else "KEEP: ${engine.keepHp.toInt()} HP"
            GameUiPrimitives.drawCenteredText(batch, font, layout, line1, panelX + panelW * 0.5f - 3f, 442f, 0.20f, GameUiPalette.TEXT_PRIMARY, maxWidth = panelW - 4f)
            GameUiPrimitives.drawCenteredText(batch, font, layout, line2, panelX + panelW * 0.5f - 3f, 425f, 0.19f, if (st.enclosed) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY, maxWidth = panelW - 4f)
            GameUiPrimitives.drawCenteredText(batch, font, layout, line3, panelX + panelW * 0.5f - 3f, 410f, 0.18f, if (st.enclosed) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_PRIMARY, maxWidth = panelW - 4f)
        }

        // Right-side Siege Command labels
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BOILING OIL", cmdOilRect.x + cmdOilRect.w * 0.5f, cmdOilRect.y + 34f, 0.24f, GameUiPalette.TEXT_PRIMARY, maxWidth = cmdOilRect.w - 8f)
        GameUiPrimitives.drawCenteredText(batch, font, layout, if (oilReady) "READY" else "EQUIP / WAIT", cmdOilRect.x + cmdOilRect.w * 0.5f, cmdOilRect.y + 15f, 0.20f, GameUiPalette.ACCENT_GOLD, maxWidth = cmdOilRect.w - 8f)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "VOLLEY", cmdVolleyRect.x + cmdVolleyRect.w * 0.5f, cmdVolleyRect.y + 34f, 0.24f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            if (engine.volleyCooldown > 0f) "${ceil(engine.volleyCooldown).toInt()}s" else "FOCUS FIRE",
            cmdVolleyRect.x + cmdVolleyRect.w * 0.5f, cmdVolleyRect.y + 15f, 0.20f, GameUiPalette.ACCENT_PRIMARY,
        )

        GameUiPrimitives.drawCenteredText(batch, font, layout, "PATCH WALL", cmdPatchRect.x + cmdPatchRect.w * 0.5f, cmdPatchRect.y + 34f, 0.24f, GameUiPalette.TEXT_PRIMARY, maxWidth = cmdPatchRect.w - 8f)
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            if (engine.patchCooldown > 0f) "${ceil(engine.patchCooldown).toInt()}s" else "8s STONE",
            cmdPatchRect.x + cmdPatchRect.w * 0.5f, cmdPatchRect.y + 15f, 0.20f, GameUiPalette.ACCENT_SUCCESS,
        )

        // Context tile action labels
        if (sel != null && sel.structure != StructureType.NONE && sel.structure != StructureType.KEEP && sel.structure != StructureType.MOAT) {
            if (!sel.isComplete) {
                GameUiPrimitives.drawCenteredText(
                    batch, font, layout,
                    if (sel.prioritized) "PRIORITIZED" else "PRIORITIZE",
                    ctxPrimaryRect.x + ctxPrimaryRect.w * 0.5f, ctxPrimaryRect.y + 25f, 0.24f,
                    if (sel.prioritized) Color.valueOf("0B1020") else GameUiPalette.TEXT_PRIMARY,
                    maxWidth = ctxPrimaryRect.w - 8f,
                )
            } else {
                if (sel.structure == StructureType.WALL && sel.wallTier < 2) {
                    GameUiPrimitives.drawCenteredText(batch, font, layout, "STONE T2", ctxPrimaryRect.x + ctxPrimaryRect.w * 0.5f, ctxPrimaryRect.y + 33f, 0.23f, GameUiPalette.TEXT_PRIMARY)
                    GameUiPrimitives.drawCenteredText(batch, font, layout, "10s 10g", ctxPrimaryRect.x + ctxPrimaryRect.w * 0.5f, ctxPrimaryRect.y + 14f, 0.20f, GameUiPalette.ACCENT_PRIMARY)
                }
                if ((sel.structure == StructureType.WALL || sel.structure == StructureType.GATEHOUSE) && !sel.hasBoilingOil) {
                    GameUiPrimitives.drawCenteredText(batch, font, layout, "+ OIL POT", ctxSecondaryRect.x + ctxSecondaryRect.w * 0.5f, ctxSecondaryRect.y + 33f, 0.23f, GameUiPalette.TEXT_PRIMARY)
                    GameUiPrimitives.drawCenteredText(batch, font, layout, "18g", ctxSecondaryRect.x + ctxSecondaryRect.w * 0.5f, ctxSecondaryRect.y + 14f, 0.20f, GameUiPalette.ACCENT_GOLD)
                }
            }
        }

        if (beginSiegeRect.w > 0f) {
            GameUiPrimitives.drawCenteredText(batch, font, layout, "BEGIN SIEGE", beginSiegeRect.x + beginSiegeRect.w * 0.5f, beginSiegeRect.y + 28f, 0.28f, Color.valueOf("0B1020"), maxWidth = beginSiegeRect.w - 10f)
        }

        if (bannerText.isNotEmpty()) {
            val pillX = worldLeft + (worldW - 480f) * 0.5f - 40f
            GameUiPrimitives.drawCenteredText(batch, font, layout, bannerText, pillX + 240f, worldBottom + worldH - 81f, 0.25f, GameUiPalette.TEXT_PRIMARY, maxWidth = 460f)
        }
        batch.end()

        // Active overlays (Court Event, Pause, Victory, Defeat, Settings/Help/About)
        when {
            activeModal != ActiveModal.NONE -> renderSharedModalsIfAny(shapes, batch, font, layout, worldLeft, worldBottom, worldW, worldH, settings)
            engine.phase == GamePhase.COURT_EVENT -> renderCourtModal(engine, shapes, batch, font, layout, worldLeft, worldBottom, worldW, worldH)
            engine.phase == GamePhase.PAUSED -> renderPauseModal(shapes, batch, font, layout, worldLeft, worldBottom, worldW, worldH)
            engine.phase == GamePhase.VICTORY -> renderEndModal(engine, true, shapes, batch, font, layout, worldLeft, worldBottom, worldW, worldH)
            engine.phase == GamePhase.DEFEAT -> renderEndModal(engine, false, shapes, batch, font, layout, worldLeft, worldBottom, worldW, worldH)
        }
    }

    private fun drawFactionMeter(shapes: ShapeRenderer, x: Float, cy: Float, value: Int, color: Color, kind: Int) {
        when (kind) {
            0 -> GameUiPrimitives.drawCrownIcon(shapes, x, cy, color)
            1 -> GameUiPrimitives.drawCrossIcon(shapes, x, cy, color)
            else -> GameUiPrimitives.drawWheatIcon(shapes, x, cy, color)
        }
        val bx = x + 14f
        GameUiPrimitives.drawRoundedRectFilled(shapes, bx, cy - 5f, 64f, 10f, 4f, GameUiPalette.SURFACE_ELEVATED)
        val fillW = 60f * (value / 100f).coerceIn(0f, 1f)
        val barColor = when {
            value < 30 -> GameUiPalette.ACCENT_DANGER
            value > 75 -> GameUiPalette.ACCENT_SUCCESS
            else -> color
        }
        GameUiPrimitives.drawRoundedRectFilled(shapes, bx + 2f, cy - 3f, fillW, 6f, 2f, barColor)
    }

    private fun renderCourtModal(
        engine: StoneSiegeEngine,
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val dilemma = engine.activeDilemma ?: return
        val cw = 620f
        val ch = 368f
        val cx = worldLeft + (worldW - cw) * 0.5f
        val cy = worldBottom + (worldH - ch) * 0.5f
        modalCardRect.set(cx, cy, cw, ch)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(worldLeft, worldBottom, worldW, worldH)
        GameUiPrimitives.drawCard(shapes, modalCardRect, GameUiPalette.SURFACE_CARD, GameUiPalette.ACCENT_GOLD, radius = 16f, borderWidth = 2.5f)

        // Portrait frame
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + 22f, cy + ch - 134f, 100f, 100f, 12f, GameUiPalette.SURFACE_ELEVATED)

        // Choice buttons
        val choiceCount = dilemma.choices.size.coerceAtMost(3)
        for (i in 0 until 3) {
            if (i < choiceCount) {
                val by = cy + 20f + (choiceCount - 1 - i) * 62f
                courtChoiceRects[i].set(cx + 24f, by, cw - 48f, 52f)
                GameUiPrimitives.drawButton(shapes, courtChoiceRects[i], GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE, radius = 10f)
            } else {
                courtChoiceRects[i].set(0f, 0f, 0f, 0f)
            }
        }
        shapes.end()

        batch.begin()
        val portrait = sprites.portraitTexture(dilemma.portrait)
        batch.draw(portrait, cx + 28f, cy + ch - 128f, 88f, 88f)

        GameUiPrimitives.drawLeftText(batch, font, layout, "ROYAL COURT - ${dilemma.envoyName.uppercase()}", cx + 136f, cy + ch - 46f, 0.31f, GameUiPalette.ACCENT_GOLD, maxWidth = cw - 156f)
        GameUiPrimitives.drawLeftText(batch, font, layout, dilemma.promptLine1, cx + 136f, cy + ch - 82f, 0.27f, GameUiPalette.TEXT_PRIMARY, maxWidth = cw - 156f)
        GameUiPrimitives.drawLeftText(batch, font, layout, dilemma.promptLine2, cx + 136f, cy + ch - 110f, 0.27f, GameUiPalette.TEXT_SECONDARY, maxWidth = cw - 156f)

        for (i in 0 until choiceCount) {
            val chItem = dilemma.choices[i]
            val r = courtChoiceRects[i]
            GameUiPrimitives.drawLeftText(batch, font, layout, chItem.label, r.x + 16f, r.y + 26f, 0.30f, GameUiPalette.TEXT_PRIMARY, maxWidth = 220f)
            GameUiPrimitives.drawLeftText(batch, font, layout, chItem.effectHint, r.x + 248f, r.y + 26f, 0.25f, GameUiPalette.ACCENT_PRIMARY, maxWidth = r.w - 260f)
        }
        batch.end()
    }

    private fun renderPauseModal(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cw = 390f
        val ch = 300f
        val cx = worldLeft + (worldW - cw) * 0.5f
        val cy = worldBottom + (worldH - ch) * 0.5f
        modalCardRect.set(cx, cy, cw, ch)
        modalBtn1Rect.set(cx + 30f, cy + 162f, cw - 60f, 52f)
        modalBtn2Rect.set(cx + 30f, cy + 96f, cw - 60f, 52f)
        modalBtn3Rect.set(cx + 30f, cy + 30f, cw - 60f, 52f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(worldLeft, worldBottom, worldW, worldH)
        GameUiPrimitives.drawCard(shapes, modalCardRect)
        GameUiPrimitives.drawButton(shapes, modalBtn1Rect, GameUiPalette.ACCENT_GOLD, Color.valueOf("FEF08A"))
        GameUiPrimitives.drawButton(shapes, modalBtn2Rect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButton(shapes, modalBtn3Rect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "PAUSED", cx + cw * 0.5f, cy + ch - 42f, 0.46f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESUME", modalBtn1Rect.x + modalBtn1Rect.w * 0.5f, modalBtn1Rect.y + 26f, 0.34f, Color.valueOf("0B1020"))
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESTART CASTLE", modalBtn2Rect.x + modalBtn2Rect.w * 0.5f, modalBtn2Rect.y + 26f, 0.32f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", modalBtn3Rect.x + modalBtn3Rect.w * 0.5f, modalBtn3Rect.y + 26f, 0.32f, GameUiPalette.TEXT_SECONDARY)
        batch.end()
    }

    private fun renderEndModal(
        engine: StoneSiegeEngine,
        victory: Boolean,
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cw = 440f
        val ch = 320f
        val cx = worldLeft + (worldW - cw) * 0.5f
        val cy = worldBottom + (worldH - ch) * 0.5f
        modalCardRect.set(cx, cy, cw, ch)
        modalBtn1Rect.set(cx + 30f, cy + 96f, cw - 60f, 52f)
        modalBtn2Rect.set(cx + 30f, cy + 30f, cw - 60f, 52f)
        modalBtn3Rect.set(0f, 0f, 0f, 0f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(worldLeft, worldBottom, worldW, worldH)
        GameUiPrimitives.drawCard(shapes, modalCardRect, border = if (victory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawButton(shapes, modalBtn1Rect, if (victory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_GOLD)
        GameUiPrimitives.drawButton(shapes, modalBtn2Rect, GameUiPalette.SURFACE_ELEVATED)
        shapes.end()

        batch.begin()
        val title = if (victory) "SHIRE CLAIMED!" else "KEEP FALLEN"
        val titleColor = if (victory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
        GameUiPrimitives.drawCenteredText(batch, font, layout, title, cx + cw * 0.5f, cy + ch - 44f, 0.48f, titleColor)
        val summary = if (victory) {
            "Score: ${engine.finalScore}  -  Raiders Defeated: ${engine.enemiesDefeated}"
        } else {
            "Your Inner Keep fell during the assault."
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, summary, cx + cw * 0.5f, cy + ch - 96f, 0.28f, GameUiPalette.TEXT_PRIMARY, maxWidth = cw - 36f)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "Keep HP: ${engine.keepHp.toInt()}/${engine.keepMaxHp.toInt()}  -  Gold: ${engine.gold}g", cx + cw * 0.5f, cy + ch - 130f, 0.25f, GameUiPalette.TEXT_SECONDARY)

        val primaryLabel = if (victory && engine.scenario.index < ScenarioCatalog.scenarios.lastIndex) "NEXT CASTLE" else "PLAY AGAIN"
        GameUiPrimitives.drawCenteredText(batch, font, layout, primaryLabel, modalBtn1Rect.x + modalBtn1Rect.w * 0.5f, modalBtn1Rect.y + 26f, 0.34f, Color.valueOf("0B1020"))
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", modalBtn2Rect.x + modalBtn2Rect.w * 0.5f, modalBtn2Rect.y + 26f, 0.32f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderSharedModalsIfAny(
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
        settings: GameSettings,
    ) {
        if (activeModal == ActiveModal.NONE) return

        val cw = 480f
        val ch = 410f
        val cx = worldLeft + (worldW - cw) * 0.5f
        val cy = worldBottom + (worldH - ch) * 0.5f
        modalCardRect.set(cx, cy, cw, ch)
        val closeSpec = StoneSiegeUiControls.modalCloseControl(cx, cy, cw, ch)
        modalCloseRect.set(closeSpec.bounds)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(worldLeft, worldBottom, worldW, worldH)
        GameUiPrimitives.drawCard(shapes, modalCardRect)
        GameUiPrimitives.drawButton(shapes, modalCloseRect, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawCloseIcon(shapes, modalCloseRect.x + 24f, modalCloseRect.y + 24f, GameUiPalette.TEXT_PRIMARY)

        if (activeModal == ActiveModal.SETTINGS) {
            for (i in 0 until 5) {
                val ry = cy + ch - 122f - i * 56f
                settingsToggleRects[i].set(cx + 24f, ry, cw - 48f, 48f)
                GameUiPrimitives.drawButton(shapes, settingsToggleRects[i], GameUiPalette.SURFACE_ELEVATED)
            }
        } else if (activeModal == ActiveModal.ABOUT) {
            aboutPrivacyRect.set(cx + 28f, cy + 92f, cw - 56f, 48f)
            aboutRateRect.set(cx + 28f, cy + 34f, cw - 56f, 48f)
            GameUiPrimitives.drawButton(shapes, aboutPrivacyRect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
            GameUiPrimitives.drawButton(shapes, aboutRateRect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_GOLD)
        }
        shapes.end()

        batch.begin()
        when (activeModal) {
            ActiveModal.SETTINGS -> {
                GameUiPrimitives.drawCenteredText(batch, font, layout, "SETTINGS", cx + cw * 0.5f, cy + ch - 34f, 0.42f, GameUiPalette.TEXT_PRIMARY, maxWidth = cw - 130f)
                val rows = listOf(
                    "Sound Effects" to settings.soundEnabled,
                    "Medieval Music" to settings.musicEnabled,
                    "Haptic Feedback" to settings.hapticsEnabled,
                    "Reduced Motion" to settings.reducedMotion,
                    "Fantasy Mode (Ogres & Goblins)" to settings.fantasyMode,
                )
                rows.forEachIndexed { idx, (label, on) ->
                    val r = settingsToggleRects[idx]
                    GameUiPrimitives.drawLeftText(batch, font, layout, label, r.x + 16f, r.y + 24f, 0.28f, GameUiPalette.TEXT_PRIMARY, maxWidth = r.w - 110f)
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        if (on) "ON" else "OFF",
                        r.x + r.w - 64f, r.y + 24f, 0.30f,
                        if (on) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
                    )
                }
            }
            ActiveModal.HELP -> {
                GameUiPrimitives.drawCenteredText(batch, font, layout, "HOW TO PLAY", cx + cw * 0.5f, cy + ch - 34f, 0.42f, GameUiPalette.ACCENT_GOLD, maxWidth = cw - 130f)
                val tips = listOf(
                    "1. Drag Walls, Towers, Gates & Moats to enclose your Keep.",
                    "2. Tap any blueprint to Prioritize; idle Masons mine Quarries.",
                    "3. Tap a finished Wall/Gate to reinforce (T2) or add Boiling Oil.",
                    "4. Balance Nobles, Church & Peasants in Royal Court audiences.",
                    "5. Station Archers on Towers and Guards at Gates before raids.",
                    "6. Hit 100% Charter, then tap BEGIN SIEGE to claim the shire!",
                )
                tips.forEachIndexed { idx, line ->
                    GameUiPrimitives.drawLeftText(batch, font, layout, line, cx + 24f, cy + ch - 96f - idx * 46f, 0.25f, GameUiPalette.TEXT_PRIMARY, maxWidth = cw - 48f)
                }
            }
            ActiveModal.ABOUT -> {
                GameUiPrimitives.drawCenteredText(batch, font, layout, "ABOUT", cx + cw * 0.5f, cy + ch - 34f, 0.42f, GameUiPalette.TEXT_PRIMARY, maxWidth = cw - 130f)
                batch.draw(sprites.happyPuppyLogo, cx + cw * 0.5f - 36f, cy + ch - 134f, 72f, 72f)
                GameUiPrimitives.drawCenteredText(batch, font, layout, "Stone & Siege  v${bridge.appVersionName} (${bridge.appVersionCode})", cx + cw * 0.5f, cy + ch - 156f, 0.31f, GameUiPalette.ACCENT_GOLD)
                GameUiPrimitives.drawCenteredText(batch, font, layout, "16-bit castle builder & siege strategy inspired by Castles (1991)", cx + cw * 0.5f, cy + ch - 186f, 0.22f, GameUiPalette.TEXT_SECONDARY, maxWidth = cw - 40f)
                GameUiPrimitives.drawCenteredText(batch, font, layout, "Offline - Ad-free - No data collected", cx + cw * 0.5f, cy + ch - 216f, 0.25f, GameUiPalette.ACCENT_SUCCESS)
                GameUiPrimitives.drawCenteredText(batch, font, layout, "PRIVACY POLICY", aboutPrivacyRect.x + aboutPrivacyRect.w * 0.5f, aboutPrivacyRect.y + 24f, 0.30f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, font, layout, bridge.rateAppSubtitle.uppercase(), aboutRateRect.x + aboutRateRect.w * 0.5f, aboutRateRect.y + 24f, 0.30f, GameUiPalette.TEXT_PRIMARY)
                GameUiPrimitives.drawCenteredText(batch, font, layout, "Happy Puppy Apps", cx + cw * 0.5f, cy + 16f, 0.22f, GameUiPalette.TEXT_SECONDARY)
            }
            ActiveModal.NONE -> Unit
        }
        batch.end()
    }
}
