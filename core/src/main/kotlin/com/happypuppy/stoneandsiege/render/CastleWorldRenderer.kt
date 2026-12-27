package com.happypuppy.stoneandsiege.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.stoneandsiege.sim.BuildStage
import com.happypuppy.stoneandsiege.sim.CastleConfig
import com.happypuppy.stoneandsiege.sim.CharterEnclosureSystem
import com.happypuppy.stoneandsiege.sim.DefenderRole
import com.happypuppy.stoneandsiege.sim.EnemyType
import com.happypuppy.stoneandsiege.sim.FxKind
import com.happypuppy.stoneandsiege.sim.GridCell
import com.happypuppy.stoneandsiege.sim.SpawnEdge
import com.happypuppy.stoneandsiege.sim.StoneSiegeEngine
import com.happypuppy.stoneandsiege.sim.StructureType
import com.happypuppy.stoneandsiege.sim.TerrainType
import com.happypuppy.stoneandsiege.ui.GameUiPalette
import com.happypuppy.stoneandsiege.ui.GameUiPrimitives
import kotlin.math.abs
import kotlin.math.sin

/**
 * 3/4 oblique 16-bit world renderer with pixel-dithered terrain tiles, prop sprites,
 * strict back-to-front Y-sorting, and zero per-frame allocations.
 */
class CastleWorldRenderer(
    private val sprites: CastleSprites,
) {
    private val grassBorder = Color.valueOf("294D28")
    private val blueprintFill = Color(0.13f, 0.83f, 0.93f, 0.28f)
    private val blueprintPriority = Color(0.96f, 0.62f, 0.04f, 0.42f)
    private val selectionTint = Color(0.98f, 0.80f, 0.08f, 0.65f)
    private val enclosedGlow = Color(0.20f, 0.83f, 0.60f, 0.30f)
    private val shadowOval = Color(0.03f, 0.05f, 0.08f, 0.38f)
    private val stoneBridgeColor = Color.valueOf("7F8C9B")
    private val stoneBridgeTop = Color.valueOf("AAB6C4")
    private val oilGlowColor = Color(0.98f, 0.45f, 0.09f, 0.95f)
    private val tmpColor = Color()

    private var animClock: Float = 0f

    fun render(
        engine: StoneSiegeEngine,
        shapes: ShapeRenderer,
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
        dt: Float,
        reducedMotion: Boolean,
    ) {
        animClock += dt

        val gx = CastleConfig.GRID_ORIGIN_X
        val gy = CastleConfig.GRID_ORIGIN_Y
        val gw = CastleConfig.GRID_COLS * CastleConfig.TILE_W
        val gh = CastleConfig.GRID_ROWS * CastleConfig.TILE_H

        // 1. Scenic apron + subtle outer frame
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = grassBorder
        shapes.rect(worldLeft, worldBottom, worldW, worldH)
        shapes.color = Color(0.08f, 0.14f, 0.10f, 0.88f)
        shapes.rect(gx - 6f, gy - 6f, gw + 12f, gh + 12f)
        shapes.end()

        // 2. Crisp 16-bit pixel-dithered ground tilemap pass (SpriteBatch)
        val riverFrame = if (reducedMotion) 0 else ((animClock * 1.8f).toInt() and 1)
        batch.begin()
        for (r in CastleConfig.GRID_ROWS - 1 downTo 0) {
            for (c in 0 until CastleConfig.GRID_COLS) {
                val cell = engine.cells[c][r]
                val x = gx + c * CastleConfig.TILE_W
                val y = gy + r * CastleConfig.TILE_H
                val tileTex = when {
                    cell.structure == StructureType.MOAT && cell.stage != BuildStage.BLUEPRINT ->
                        if (cell.floodedMoat) sprites.tileMoatWet else sprites.tileMoatDry
                    cell.terrain == TerrainType.RIVER ->
                        if (riverFrame == 0) sprites.tileRiver0 else sprites.tileRiver1
                    cell.terrain == TerrainType.ROAD -> sprites.tileRoad
                    else -> if ((c + r) % 2 == 0) sprites.tileGrassA else sprites.tileGrassB
                }
                batch.draw(tileTex, x, y, CastleConfig.TILE_W, CastleConfig.TILE_H)
            }
        }
        batch.end()

        // 3. Ground overlays: blueprint chalk, enclosure highlight, selection, raid arrows, wall joins, unit shadows
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        if (engine.charterStatus.enclosed) {
            val kx = gx + engine.scenario.keepCol * CastleConfig.TILE_W - 6f
            val ky = gy + engine.scenario.keepRow * CastleConfig.TILE_H - 6f
            shapes.color = enclosedGlow
            shapes.rect(kx, ky, CastleConfig.TILE_W * 2f + 12f, CastleConfig.TILE_H * 2f + 12f)
        }

        for (r in CastleConfig.GRID_ROWS - 1 downTo 0) {
            for (c in 0 until CastleConfig.GRID_COLS) {
                val cell = engine.cells[c][r]
                val x = gx + c * CastleConfig.TILE_W
                val y = gy + r * CastleConfig.TILE_H
                if (cell.structure != StructureType.NONE && cell.structure != StructureType.KEEP && cell.stage == BuildStage.BLUEPRINT) {
                    shapes.color = if (cell.prioritized) blueprintPriority else blueprintFill
                    shapes.rect(x + 3f, y + 3f, CastleConfig.TILE_W - 6f, CastleConfig.TILE_H - 6f)
                    shapes.color = if (cell.prioritized) GameUiPalette.ACCENT_GOLD else GameUiPalette.ACCENT_PRIMARY
                    shapes.rect(x + 3f, y + 3f, CastleConfig.TILE_W - 6f, 2.5f)
                    shapes.rect(x + 3f, y + CastleConfig.TILE_H - 5.5f, CastleConfig.TILE_W - 6f, 2.5f)
                    shapes.rect(x + 3f, y + 3f, 2.5f, CastleConfig.TILE_H - 6f)
                    shapes.rect(x + CastleConfig.TILE_W - 5.5f, y + 3f, 2.5f, CastleConfig.TILE_H - 6f)
                }
                if (cell.structure == StructureType.WALL && cell.stage != BuildStage.BLUEPRINT) {
                    drawWallConnectors(shapes, cell, c, r)
                }
            }
        }

        if (engine.isInBounds(engine.selectedCol, engine.selectedRow)) {
            val sx = gx + engine.selectedCol * CastleConfig.TILE_W
            val sy = gy + engine.selectedRow * CastleConfig.TILE_H
            shapes.color = selectionTint
            shapes.rect(sx, sy, CastleConfig.TILE_W, 3f)
            shapes.rect(sx, sy + CastleConfig.TILE_H - 3f, CastleConfig.TILE_W, 3f)
            shapes.rect(sx, sy, 3f, CastleConfig.TILE_H)
            shapes.rect(sx + CastleConfig.TILE_W - 3f, sy, 3f, CastleConfig.TILE_H)
        }

        val warnEdge = engine.raidWarningEdge
        if (warnEdge != null && engine.raidWarningTimer > 0f) {
            drawRaidWarningArrows(shapes, warnEdge, reducedMotion)
        }

        shapes.color = shadowOval
        for (m in engine.masons) shapes.ellipse(m.x - 10f, m.y - 4f, 20f, 8f)
        for (d in engine.defenders) shapes.ellipse(d.x - 11f, d.y - 4f, 22f, 9f)
        for (e in engine.enemies) {
            val rad = if (e.type == EnemyType.RAM || e.type == EnemyType.OGRE) 18f else 11f
            shapes.ellipse(e.x - rad, e.y - 5f, rad * 2f, 10f)
        }
        shapes.end()

        // 4. Back-to-front Y-sorted 3/4 oblique terrain props, structures, and units pass
        batch.begin()
        for (r in CastleConfig.GRID_ROWS - 1 downTo 0) {
            val rowBottomY = gy + r * CastleConfig.TILE_H
            val rowTopY = rowBottomY + CastleConfig.TILE_H

            for (c in 0 until CastleConfig.GRID_COLS) {
                val cell = engine.cells[c][r]
                drawTerrainPropSprite(batch, cell, c, r)
                drawStructureSprite(batch, engine, cell, c, r)
            }

            drawUnitsInBand(batch, engine, rowBottomY, rowTopY, r == CastleConfig.GRID_ROWS - 1, r == 0, reducedMotion)
        }
        batch.end()

        // 5. Vector FX, projectiles, HP bars, oil cauldrons & focus-target rings
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        for (r in 0 until CastleConfig.GRID_ROWS) {
            for (c in 0 until CastleConfig.GRID_COLS) {
                val cell = engine.cells[c][r]
                val cx = engine.tileCenterX(c.toFloat())
                val cy = engine.tileCenterY(r.toFloat())

                if (cell.structure != StructureType.NONE && cell.structure != StructureType.KEEP && cell.structure != StructureType.MOAT) {
                    if (!cell.isComplete && cell.buildProgress > 0.001f) {
                        val bw = 34f
                        shapes.color = Color(0.05f, 0.08f, 0.14f, 0.85f)
                        shapes.rect(cx - bw * 0.5f, cy - 15f, bw, 5f)
                        shapes.color = if (cell.prioritized) GameUiPalette.ACCENT_GOLD else GameUiPalette.ACCENT_PRIMARY
                        shapes.rect(cx - bw * 0.5f + 1f, cy - 14f, (bw - 2f) * cell.buildProgress, 3f)
                    } else if (cell.isComplete && cell.hp < cell.maxHp) {
                        val bw = 34f
                        val ratio = (cell.hp / cell.maxHp).coerceIn(0f, 1f)
                        shapes.color = Color(0.05f, 0.08f, 0.14f, 0.85f)
                        shapes.rect(cx - bw * 0.5f, cy + 22f, bw, 5f)
                        shapes.color = if (ratio > 0.4f) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
                        shapes.rect(cx - bw * 0.5f + 1f, cy + 23f, (bw - 2f) * ratio, 3f)
                    }

                    if (cell.hasBoilingOil && cell.isComplete) {
                        val ready = cell.oilCooldown <= 0f
                        shapes.color = if (ready) oilGlowColor else Color.valueOf("64748B")
                        shapes.circle(cx + 14f, cy + 16f, if (ready) 6.2f else 4.5f, 10)
                        if (ready) {
                            shapes.color = Color.valueOf("FEF08A")
                            shapes.circle(cx + 14f, cy + 16f, 2.8f, 8)
                        }
                    }
                }
            }
        }

        // Keep HP bar
        run {
            val kx = engine.tileCenterX(engine.scenario.keepCol + 0.5f)
            val ky = engine.tileCenterY(engine.scenario.keepRow + 1.55f)
            val bw = 68f
            val ratio = (engine.keepHp / engine.keepMaxHp).coerceIn(0f, 1f)
            shapes.color = Color(0.04f, 0.06f, 0.12f, 0.90f)
            shapes.rect(kx - bw * 0.5f, ky, bw, 7f)
            shapes.color = when {
                ratio > 0.5f -> GameUiPalette.ACCENT_SUCCESS
                ratio > 0.25f -> GameUiPalette.ACCENT_GOLD
                else -> GameUiPalette.ACCENT_DANGER
            }
            shapes.rect(kx - bw * 0.5f + 1f, ky + 1f, (bw - 2f) * ratio, 5f)
        }

        // Enemy HP bars & focus volley ring
        for (e in engine.enemies) {
            val bw = if (e.type == EnemyType.RAM || e.type == EnemyType.OGRE) 38f else 24f
            val ratio = (e.hp / e.maxHp).coerceIn(0f, 1f)
            shapes.color = Color(0.05f, 0.05f, 0.08f, 0.85f)
            shapes.rect(e.x - bw * 0.5f, e.y + 28f, bw, 4.5f)
            shapes.color = GameUiPalette.ACCENT_DANGER
            shapes.rect(e.x - bw * 0.5f + 1f, e.y + 29f, (bw - 2f) * ratio, 2.5f)
            if (e.markedTimer > 0f) {
                shapes.color = Color(0.98f, 0.25f, 0.35f, 0.70f)
                shapes.circle(e.x, e.y + 10f, 18f, 16)
            }
        }

        // Projectiles
        for (p in engine.projectiles) {
            shapes.color = Color.valueOf("FDE68A")
            shapes.rectLine(p.x - 5f, p.y - 2f, p.x + 5f, p.y + 2f, 2.5f)
        }

        // Particle FX
        for (fx in engine.fxList) {
            val alpha = (fx.life / fx.maxLife).coerceIn(0f, 1f)
            when (fx.kind) {
                FxKind.DUST -> {
                    shapes.color = tmpColor.set(0.86f, 0.84f, 0.78f, alpha * 0.8f)
                    shapes.circle(fx.x, fx.y, 6f + (1f - alpha) * 8f, 10)
                }
                FxKind.OIL_SPLASH -> {
                    shapes.color = tmpColor.set(0.98f, 0.45f, 0.08f, alpha * 0.75f)
                    shapes.circle(fx.x, fx.y, 12f + (1f - alpha) * 24f, 14)
                    shapes.color = tmpColor.set(0.99f, 0.85f, 0.22f, alpha * 0.7f)
                    shapes.circle(fx.x, fx.y, 6f + (1f - alpha) * 10f, 10)
                }
                FxKind.HIT_SPARK -> {
                    shapes.color = tmpColor.set(1f, 0.88f, 0.35f, alpha)
                    shapes.circle(fx.x, fx.y, 4.5f, 8)
                }
                else -> Unit
            }
        }
        shapes.end()

        // Quarry stone labels + floating text popups
        batch.begin()
        for (r in 0 until CastleConfig.GRID_ROWS) {
            for (c in 0 until CastleConfig.GRID_COLS) {
                val cell = engine.cells[c][r]
                if (cell.terrain == TerrainType.QUARRY && cell.quarryStoneRemaining > 0) {
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout, "${cell.quarryStoneRemaining}s",
                        engine.tileCenterX(c.toFloat()), engine.tileCenterY(r.toFloat()) - 11f,
                        scale = 0.19f, color = GameUiPalette.TEXT_PRIMARY, shadow = true,
                    )
                }
            }
        }

        for (fx in engine.fxList) {
            if (fx.text.isEmpty()) continue
            val alpha = (fx.life / fx.maxLife).coerceIn(0f, 1f)
            val baseColor = when (fx.kind) {
                FxKind.TEXT_GOLD -> GameUiPalette.ACCENT_GOLD
                FxKind.TEXT_STONE -> GameUiPalette.ACCENT_PRIMARY
                else -> GameUiPalette.ACCENT_DANGER
            }
            tmpColor.set(baseColor.r, baseColor.g, baseColor.b, alpha)
            GameUiPrimitives.drawCenteredText(
                batch = batch,
                font = font,
                layout = layout,
                text = fx.text,
                centerX = fx.x,
                centerY = fx.y,
                scale = 0.28f,
                color = tmpColor,
                shadow = true,
            )
        }
        batch.end()
    }

    private fun drawTerrainPropSprite(batch: SpriteBatch, cell: GridCell, c: Int, r: Int) {
        val x = CastleConfig.GRID_ORIGIN_X + c * CastleConfig.TILE_W
        val y = CastleConfig.GRID_ORIGIN_Y + r * CastleConfig.TILE_H
        when (cell.terrain) {
            TerrainType.FOREST -> batch.draw(sprites.propTrees, x + 2f, y + 1f, 44f, 44f)
            TerrainType.CLIFF -> batch.draw(sprites.propCliff, x + 1f, y + 1f, 46f, 46f)
            TerrainType.QUARRY -> {
                if (cell.quarryStoneRemaining <= 0) {
                    batch.setColor(0.55f, 0.55f, 0.58f, 0.72f)
                }
                batch.draw(sprites.propQuarry, x + 2f, y + 2f, 44f, 38f)
                batch.setColor(1f, 1f, 1f, 1f)
            }
            else -> Unit
        }
    }

    private fun drawWallConnectors(shapes: ShapeRenderer, cell: GridCell, c: Int, r: Int) {
        val x = CastleConfig.GRID_ORIGIN_X + c * CastleConfig.TILE_W
        val y = CastleConfig.GRID_ORIGIN_Y + r * CastleConfig.TILE_H
        val mask = cell.autoTileMask
        val wallH = if (cell.wallTier >= 2) 26f else 20f
        if ((mask and CharterEnclosureSystem.MASK_N) != 0) {
            shapes.color = stoneBridgeColor
            shapes.rect(x + 16f, y + 14f, 16f, 24f)
            shapes.color = stoneBridgeTop
            shapes.rect(x + 18f, y + 24f, 12f, 14f)
        }
        if ((mask and CharterEnclosureSystem.MASK_E) != 0) {
            shapes.color = stoneBridgeColor
            shapes.rect(x + 28f, y + 6f, 22f, wallH)
            shapes.color = stoneBridgeTop
            shapes.rect(x + 28f, y + wallH, 22f, 5f)
        }
    }

    private fun drawStructureSprite(
        batch: SpriteBatch,
        engine: StoneSiegeEngine,
        cell: GridCell,
        c: Int,
        r: Int,
    ) {
        if (cell.structure == StructureType.NONE || cell.structure == StructureType.MOAT) return
        if (cell.stage == BuildStage.BLUEPRINT) return

        if (cell.structure == StructureType.KEEP) {
            if (c == engine.scenario.keepCol && r == engine.scenario.keepRow) {
                val kx = CastleConfig.GRID_ORIGIN_X + c * CastleConfig.TILE_W - 8f
                val ky = CastleConfig.GRID_ORIGIN_Y + r * CastleConfig.TILE_H - 4f
                batch.draw(sprites.structKeep, kx, ky, 112f, 108f)
            }
            return
        }

        val x = CastleConfig.GRID_ORIGIN_X + c * CastleConfig.TILE_W
        val y = CastleConfig.GRID_ORIGIN_Y + r * CastleConfig.TILE_H

        val tex: Texture = when (cell.structure) {
            StructureType.WALL -> if (cell.stage == BuildStage.TIMBER || (cell.wallTier == 1 && !cell.isComplete)) {
                sprites.structWallTimber
            } else {
                sprites.structWallStone
            }
            StructureType.TOWER -> if (cell.stage == BuildStage.TIMBER) sprites.structWallTimber else sprites.structTower
            StructureType.GATEHOUSE -> if (cell.stage == BuildStage.TIMBER) sprites.structWallTimber else sprites.structGatehouse
            else -> return
        }

        val heightFactor = when (cell.stage) {
            BuildStage.TIMBER -> 0.65f
            BuildStage.HALF_STONE -> 0.82f
            else -> 1.0f
        }
        val targetH = when (cell.structure) {
            StructureType.TOWER -> 74f
            StructureType.GATEHOUSE -> 52f
            else -> if (cell.wallTier >= 2) 48f else 42f
        } * heightFactor

        if (cell.wallTier >= 2 && cell.structure == StructureType.WALL) {
            batch.setColor(0.95f, 0.98f, 1.0f, 1f)
        } else if (!cell.isComplete) {
            batch.setColor(0.92f, 0.90f, 0.82f, 0.94f)
        } else {
            batch.setColor(1f, 1f, 1f, 1f)
        }

        if (cell.structure == StructureType.WALL || cell.stage == BuildStage.TIMBER) {
            val srcW = (tex.width * 0.52f).toInt().coerceAtLeast(1)
            val srcX = (tex.width - srcW) / 2
            val drawW = 50f
            batch.draw(
                tex,
                x + (CastleConfig.TILE_W - drawW) * 0.5f,
                y - 2f,
                drawW,
                targetH,
                srcX,
                0,
                srcW,
                tex.height,
                false,
                false,
            )
        } else {
            val aspect = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
            val drawW = (targetH * aspect).coerceIn(32f, 64f)
            batch.draw(tex, x + (CastleConfig.TILE_W - drawW) * 0.5f, y - 2f, drawW, targetH)
        }
        batch.setColor(1f, 1f, 1f, 1f)
    }

    private fun drawUnitsInBand(
        batch: SpriteBatch,
        engine: StoneSiegeEngine,
        bandMinY: Float,
        bandMaxY: Float,
        includeAboveTop: Boolean,
        includeBelowBottom: Boolean,
        reducedMotion: Boolean,
    ) {
        fun inBand(uy: Float): Boolean =
            (uy >= bandMinY && uy < bandMaxY) ||
                (includeAboveTop && uy >= bandMaxY) ||
                (includeBelowBottom && uy < bandMinY)

        for (m in engine.masons) {
            if (!inBand(m.y)) continue
            val bob = if (reducedMotion) 0f else abs(sin(m.animTime * (if (m.isWorking) 14f else 8f))) * 3f
            drawSpriteFlip(batch, sprites.unitMason, m.x, m.y + bob, 30f, 34f, flipX = !m.facingRight)
        }
        for (d in engine.defenders) {
            if (!inBand(d.y)) continue
            val tex = if (d.role == DefenderRole.ARCHER) sprites.unitArcher else sprites.unitGuard
            val size = if (d.role == DefenderRole.BANNER_KNIGHT) 42f else 34f
            if (d.role == DefenderRole.BANNER_KNIGHT) batch.setColor(1f, 0.92f, 0.65f, 1f)
            drawSpriteFlip(batch, tex, d.x, d.y, size * 0.92f, size, flipX = !d.facingRight)
            batch.setColor(1f, 1f, 1f, 1f)
        }
        for (e in engine.enemies) {
            if (!inBand(e.y)) continue
            val bob = if (reducedMotion) 0f else abs(sin(e.animTime * 9f)) * 2.5f
            val tex = sprites.enemyTexture(e.type)
            val (w, h) = when (e.type) {
                EnemyType.RAM -> 54f to 44f
                EnemyType.OGRE -> 52f to 56f
                EnemyType.GOBLIN -> 28f to 30f
                else -> 34f to 36f
            }
            if (e.slowTimer > 0f) {
                batch.setColor(1f, 0.65f, 0.35f, 1f)
            } else if (e.type == EnemyType.BOWMAN) {
                batch.setColor(0.85f, 0.92f, 1f, 1f)
            }
            drawSpriteFlip(batch, tex, e.x, e.y + bob, w, h, flipX = e.facingRight)
            batch.setColor(1f, 1f, 1f, 1f)
        }
    }

    private fun drawSpriteFlip(
        batch: SpriteBatch,
        tex: Texture,
        centerX: Float,
        footY: Float,
        drawW: Float,
        drawH: Float,
        flipX: Boolean,
    ) {
        if (flipX) {
            batch.draw(tex, centerX + drawW * 0.5f, footY, -drawW, drawH)
        } else {
            batch.draw(tex, centerX - drawW * 0.5f, footY, drawW, drawH)
        }
    }

    private fun drawRaidWarningArrows(shapes: ShapeRenderer, edge: SpawnEdge, reducedMotion: Boolean) {
        val pulse = if (reducedMotion) 0.85f else (0.55f + 0.45f * sin(animClock * 8f).toFloat())
        shapes.color = tmpColor.set(0.98f, 0.35f, 0.45f, pulse)
        val gx = CastleConfig.GRID_ORIGIN_X
        val gy = CastleConfig.GRID_ORIGIN_Y
        val gw = CastleConfig.GRID_COLS * CastleConfig.TILE_W
        val gh = CastleConfig.GRID_ROWS * CastleConfig.TILE_H

        when (edge) {
            SpawnEdge.WEST -> {
                for (i in 0..2) {
                    val cy = gy + gh * (0.28f + i * 0.22f)
                    shapes.triangle(gx - 24f, cy - 10f, gx - 24f, cy + 10f, gx - 6f, cy)
                }
            }
            SpawnEdge.EAST -> {
                for (i in 0..2) {
                    val cy = gy + gh * (0.28f + i * 0.22f)
                    shapes.triangle(gx + gw + 24f, cy - 10f, gx + gw + 24f, cy + 10f, gx + gw + 6f, cy)
                }
            }
            SpawnEdge.NORTH -> {
                for (i in 0..2) {
                    val cx = gx + gw * (0.30f + i * 0.20f)
                    shapes.triangle(cx - 10f, gy + gh + 20f, cx + 10f, gy + gh + 20f, cx, gy + gh + 4f)
                }
            }
            SpawnEdge.SOUTH -> {
                for (i in 0..2) {
                    val cx = gx + gw * (0.30f + i * 0.20f)
                    shapes.triangle(cx - 10f, gy - 20f, cx + 10f, gy - 20f, cx, gy - 4f)
                }
            }
        }
    }
}
