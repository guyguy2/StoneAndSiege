package com.happypuppy.stoneandsiege.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoneSiegeSimTest {

    @Test
    fun scenarioInitializesKeepMasonsAndOpenEnclosure() {
        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = false)

        assertEquals(GamePhase.PLAYING, engine.phase)
        assertEquals(4, engine.masons.size)
        assertEquals(StructureType.KEEP, engine.cells[7][4].structure)
        assertEquals(StructureType.KEEP, engine.cells[8][5].structure)
        assertFalse("Unwalled keep must not start enclosed", engine.charterStatus.enclosed)
        assertFalse(engine.charterStatus.complete)
    }

    @Test
    fun completedPerimeterRingEnclosesKeepAndComputesAutoTileMask() {
        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = false)

        // Build a complete ring around the 2x2 Keep at (7..8, 4..5) -> perimeter cols 5..9, rows 3..6 (14 edge tiles)
        for (c in 5..9) {
            for (r in 3..6) {
                val isEdge = c == 5 || c == 9 || r == 3 || r == 6
                if (!isEdge) continue
                val cell = engine.cells[c][r]
                cell.structure = when {
                    c == 5 && r == 4 -> StructureType.GATEHOUSE
                    (c == 5 && r == 3) || (c == 9 && r == 6) -> StructureType.TOWER
                    else -> StructureType.WALL
                }
                cell.buildProgress = 1f
                cell.maxHp = cell.structure.baseHp.toFloat()
                cell.hp = cell.maxHp
            }
        }
        engine.refreshGeometryAndCharter()

        assertTrue("Closed wall+tower+gate ring must enclose keep", engine.charterStatus.enclosed)
        assertTrue("River Bend charter must be complete", engine.charterStatus.complete)
        assertEquals(100, engine.charterStatus.percent)

        // Corner at (5, 3) connects North (5,4) and East (6,3)
        val cornerMask = engine.cells[5][3].autoTileMask
        assertTrue((cornerMask and CharterEnclosureSystem.MASK_N) != 0)
        assertTrue((cornerMask and CharterEnclosureSystem.MASK_E) != 0)
    }

    @Test
    fun singleMissingWallGapBreaksEnclosure() {
        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = false)

        for (c in 6..9) {
            for (r in 3..6) {
                val isEdge = c == 6 || c == 9 || r == 3 || r == 6
                if (!isEdge) continue
                if (c == 6 && r == 5) continue // leave 1 gap
                val cell = engine.cells[c][r]
                cell.structure = StructureType.WALL
                cell.buildProgress = 1f
                cell.maxHp = 120f
                cell.hp = 120f
            }
        }
        engine.refreshGeometryAndCharter()
        assertFalse("A single missing wall tile must break enclosure", engine.charterStatus.enclosed)
    }

    @Test
    fun placingBlueprintDeductsResourcesAndMasonsBuildItToCompletion() {
        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = false)
        val initialStone = engine.stone
        val initialGold = engine.gold

        engine.selectedTool = BuildTool.WALL
        val placed = engine.applyToolAt(6, 4)
        assertTrue(placed)
        assertEquals(initialStone - StructureType.WALL.stoneCost, engine.stone)
        assertEquals(initialGold - StructureType.WALL.goldCost, engine.gold)
        assertEquals(BuildStage.BLUEPRINT, engine.cells[6][4].stage)

        // Step simulation for 18 seconds -> masons walk over and finish the wall
        repeat(18 * 60) {
            engine.step(CastleConfig.FIXED_DT)
            if (engine.phase == GamePhase.COURT_EVENT) {
                engine.resolveCourtChoice(0)
            }
        }
        assertTrue("Masons must complete the wall blueprint", engine.cells[6][4].isComplete)
        assertTrue(engine.cells[6][4].hp > 0f)
    }

    @Test
    fun boilingOilDamagesAndSlowsNearbyRaidersAndFocusVolleyMarksTarget() {
        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = false)

        val wall = engine.cells[6][4]
        wall.structure = StructureType.WALL
        wall.buildProgress = 1f
        wall.maxHp = 120f
        wall.hp = 120f
        assertTrue(engine.equipBoilingOil(6, 4))
        assertTrue(engine.hasReadyBoilingOil())

        val ramX = engine.tileCenterX(5.5f)
        val ramY = engine.tileCenterY(4f)
        engine.enemies.add(
            EnemyEntity(
                id = 99,
                type = EnemyType.RAM,
                x = ramX,
                y = ramY,
                hp = EnemyType.RAM.maxHp,
                maxHp = EnemyType.RAM.maxHp,
            ),
        )

        val hpBefore = engine.enemies.first().hp
        assertTrue(engine.triggerBoilingOil(6, 4))
        assertTrue("Boiling oil must damage nearby ram", engine.enemies.first().hp < hpBefore)
        assertTrue("Boiling oil must slow hit enemies", engine.enemies.first().slowTimer > 0f)
        assertTrue(wall.oilCooldown > 0f)

        assertTrue(engine.triggerFocusVolley(99))
        assertTrue("Focus volley must mark target", engine.enemies.first().markedTimer > 0f)
        assertTrue("Focus volley must spawn arrows", engine.projectiles.isNotEmpty())
    }

    @Test
    fun courtDilemmaCatalogCoversHistoricalAndFantasyAndAppliesDeltas() {
        val historical = CourtDilemmaCatalog.poolFor(fantasyMode = false)
        val fantasy = CourtDilemmaCatalog.poolFor(fantasyMode = true)
        assertEquals(18, historical.size)
        assertEquals(24, fantasy.size)

        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = true)
        val dilemma = fantasy.first { it.isFantasy }
        engine.activeDilemma = dilemma
        engine.phase = GamePhase.COURT_EVENT

        val goldBefore = engine.gold
        assertTrue(engine.resolveCourtChoice(0))
        assertEquals(GamePhase.PLAYING, engine.phase)
        assertEquals(null, engine.activeDilemma)
        assertEquals((goldBefore + dilemma.choices[0].goldDelta).coerceAtLeast(0), engine.gold)
    }

    @Test
    fun finalSiegeVictoryAndKeepCollapseDefeatTransitionCleanly() {
        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = false)

        // Complete charter manually (14 edge tiles = 1 Gate + 2 Towers + 11 Walls)
        for (c in 5..9) {
            for (r in 3..6) {
                if (c != 5 && c != 9 && r != 3 && r != 6) continue
                val cell = engine.cells[c][r]
                cell.structure = when {
                    c == 5 && r == 4 -> StructureType.GATEHOUSE
                    (c == 5 && r == 3) || (c == 9 && r == 6) -> StructureType.TOWER
                    else -> StructureType.WALL
                }
                cell.buildProgress = 1f
                cell.maxHp = cell.structure.baseHp.toFloat()
                cell.hp = cell.maxHp
            }
        }
        engine.noblesFavor = 85 // Triggers Noble Banner Knight boon
        engine.refreshGeometryAndCharter()
        assertTrue(engine.beginFinalSiege())
        assertTrue(engine.defenders.any { it.role == DefenderRole.BANNER_KNIGHT })
        assertTrue(engine.enemies.isNotEmpty())

        // Defeat all enemies -> Victory
        engine.enemies.clear()
        engine.step(CastleConfig.FIXED_DT)
        assertEquals(GamePhase.VICTORY, engine.phase)
        assertTrue(engine.finalScore > 0)

        // Restart and drop Keep HP to 0 -> Defeat
        engine.startScenario(0, fantasy = false)
        engine.keepHp = 0f
        engine.step(CastleConfig.FIXED_DT)
        assertEquals(GamePhase.DEFEAT, engine.phase)
    }

    @Test
    fun saveCodecRoundTripsAndHandlesCorruptInputSafely() {
        val progress = CampaignProgress(
            unlockedScenarioIndex = 2,
            completedScenarioIds = setOf("river_bend", "twin_fords"),
            bestScores = mapOf("river_bend" to 1840, "twin_fords" to 2190),
        )
        val encoded = StoneSiegeSaveCodec.encodeProgress(progress)
        val decoded = StoneSiegeSaveCodec.decodeProgress(encoded)
        assertEquals(progress, decoded)

        val fallback = StoneSiegeSaveCodec.decodeProgress("corrupt;;;garbage=###")
        assertNotNull(fallback)
        assertEquals(0, fallback.unlockedScenarioIndex)
        assertTrue(fallback.completedScenarioIds.isEmpty())
    }

    @Test
    fun speedCycleSupportsPauseToBuildWithoutAdvancingSimClock() {
        val engine = StoneSiegeEngine()
        engine.startScenario(0, fantasy = false)
        assertEquals(SimSpeed.NORMAL, engine.speed)

        engine.toggleFastSpeed()
        assertEquals(SimSpeed.FAST, engine.speed)

        engine.toggleFastSpeed()
        assertEquals(SimSpeed.PAUSED, engine.speed)
        val tBefore = engine.elapsedTime
        repeat(30) { engine.step(CastleConfig.FIXED_DT) }
        assertEquals(tBefore, engine.elapsedTime, 0.0001f)

        // Blueprints can still be painted while paused in build mode
        engine.selectedTool = BuildTool.WALL
        assertTrue(engine.applyToolAt(6, 4))

        engine.toggleFastSpeed()
        assertEquals(SimSpeed.NORMAL, engine.speed)
    }
}
