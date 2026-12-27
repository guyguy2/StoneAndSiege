package com.happypuppy.stoneandsiege.sim

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin deterministic fixed-timestep simulation engine for Stone & Siege.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class StoneSiegeEngine {
    val cells: Array<Array<GridCell>> = Array(CastleConfig.GRID_COLS) { c ->
        Array(CastleConfig.GRID_ROWS) { r -> GridCell(c, r) }
    }

    var phase: GamePhase = GamePhase.TITLE
    var speed: SimSpeed = SimSpeed.NORMAL
    var selectedTool: BuildTool = BuildTool.WALL
    var selectedCol: Int = -1
    var selectedRow: Int = -1

    var scenario: ScenarioSpec = ScenarioCatalog.byIndex(0)
    var fantasyMode: Boolean = false

    var gold: Int = 120
    var stone: Int = 110
    var taxRate: TaxRate = TaxRate.FAIR

    var noblesFavor: Int = 55
    var churchFavor: Int = 55
    var peasantsFavor: Int = 55

    var elapsedTime: Float = 0f
    var taxTimer: Float = CastleConfig.TAX_INTERVAL_SEC
    var courtTimer: Float = 26f // First court visitor arrives sooner so players feel the loop early
    var volleyCooldown: Float = 0f
    var patchCooldown: Float = 0f
    var oilDamageMultiplier: Float = 1.0f

    var keepHp: Float = StructureType.KEEP.baseHp.toFloat()
    val keepMaxHp: Float = StructureType.KEEP.baseHp.toFloat()
    private var keepArrowCooldown: Float = 0f

    var nextRaidIndex: Int = 0
    var raidWarningTimer: Float = 0f
    var raidWarningEdge: SpawnEdge? = null
    var finalSiegeTriggered: Boolean = false
    var activeRaidInProgress: Boolean = false
    var bannerBannerMessage: String = ""
    var bannerMessageTimer: Float = 0f

    var activeDilemma: CourtDilemma? = null
    private val seenDilemmaIds: MutableSet<String> = mutableSetOf()
    private var dilemmaCursor: Int = 0

    var charterStatus: CharterStatus = CharterStatus(0, 0, 0, 0, false, 0, false)
    var finalScore: Int = 0
    var enemiesDefeated: Int = 0
    var screenShakeTimer: Float = 0f

    val masons: MutableList<MasonEntity> = mutableListOf()
    val defenders: MutableList<DefenderEntity> = mutableListOf()
    val enemies: MutableList<EnemyEntity> = mutableListOf()
    val projectiles: MutableList<ProjectileEntity> = mutableListOf()
    val fxList: MutableList<FloatingFx> = mutableListOf()

    private val audioEvents: ArrayDeque<SimAudioEvent> = ArrayDeque()
    private var nextEntityId: Int = 1
    private var accumulator: Float = 0f
    private var hammerSfxCooldown: Float = 0f

    fun drainAudioEvents(out: MutableList<SimAudioEvent>) {
        out.clear()
        while (audioEvents.isNotEmpty()) {
            out.add(audioEvents.removeFirst())
        }
    }

    private fun emitAudio(event: SimAudioEvent) {
        if (audioEvents.size < 24) {
            audioEvents.addLast(event)
        }
    }

    fun startScenario(scenarioIndex: Int, fantasy: Boolean = fantasyMode) {
        scenario = ScenarioCatalog.byIndex(scenarioIndex)
        fantasyMode = fantasy
        phase = GamePhase.PLAYING
        speed = SimSpeed.NORMAL
        selectedTool = BuildTool.WALL
        selectedCol = -1
        selectedRow = -1

        gold = scenario.startGold
        stone = scenario.startStone
        taxRate = TaxRate.FAIR
        noblesFavor = 55
        churchFavor = 55
        peasantsFavor = 55

        elapsedTime = 0f
        taxTimer = CastleConfig.TAX_INTERVAL_SEC
        courtTimer = 26f
        volleyCooldown = 0f
        patchCooldown = 0f
        oilDamageMultiplier = 1.0f
        keepHp = keepMaxHp
        keepArrowCooldown = 0f

        nextRaidIndex = 0
        raidWarningTimer = 0f
        raidWarningEdge = null
        finalSiegeTriggered = false
        activeRaidInProgress = false
        activeDilemma = null
        seenDilemmaIds.clear()
        dilemmaCursor = scenario.index * 3
        finalScore = 0
        enemiesDefeated = 0
        screenShakeTimer = 0f
        accumulator = 0f
        nextEntityId = 1

        masons.clear()
        defenders.clear()
        enemies.clear()
        projectiles.clear()
        fxList.clear()
        audioEvents.clear()

        // Populate 14x10 terrain grid (terrainRows[0] = top row 9 .. terrainRows[9] = bottom row 0)
        for (r in 0 until CastleConfig.GRID_ROWS) {
            val rowStr = scenario.terrainRows[CastleConfig.GRID_ROWS - 1 - r]
            for (c in 0 until CastleConfig.GRID_COLS) {
                val ch = rowStr.getOrElse(c) { '.' }
                val cell = cells[c][r]
                cell.terrain = when (ch) {
                    '=' -> TerrainType.ROAD
                    '~' -> TerrainType.RIVER
                    '^' -> TerrainType.CLIFF
                    'Q' -> TerrainType.QUARRY
                    'T' -> TerrainType.FOREST
                    else -> TerrainType.GRASS
                }
                cell.quarryStoneRemaining = if (cell.terrain == TerrainType.QUARRY) scenario.quarryStonePerNode else 0
                cell.structure = StructureType.NONE
                cell.buildProgress = 0f
                cell.wallTier = 1
                cell.hasBoilingOil = false
                cell.oilCooldown = 0f
                cell.hp = 0f
                cell.maxHp = 0f
                cell.prioritized = false
                cell.floodedMoat = false
                cell.autoTileMask = 0
            }
        }

        // Place 2x2 Inner Keep
        for (dc in 0..1) {
            for (dr in 0..1) {
                val kc = scenario.keepCol + dc
                val kr = scenario.keepRow + dr
                val cell = cells[kc][kr]
                cell.terrain = TerrainType.GRASS
                cell.structure = StructureType.KEEP
                cell.buildProgress = 1f
                cell.maxHp = keepMaxHp
                cell.hp = keepHp
            }
        }

        // Spawn starting Masons around Keep
        val keepCenterX = tileCenterX(scenario.keepCol + 0.5f)
        val keepCenterY = tileCenterY(scenario.keepRow + 0.5f)
        for (i in 0 until scenario.startMasons) {
            val angle = i * 1.4f
            masons.add(
                MasonEntity(
                    id = nextEntityId++,
                    x = keepCenterX + kotlin.math.cos(angle) * 26f,
                    y = keepCenterY + kotlin.math.sin(angle) * 18f,
                ),
            )
        }

        refreshGeometryAndCharter()
        showBanner("${scenario.title}: Paint walls to enclose your Keep!", 4.2f)
    }

    fun showBanner(msg: String, duration: Float = 3.0f) {
        bannerBannerMessage = msg
        bannerMessageTimer = duration
    }

    fun cycleTaxRate() {
        taxRate = when (taxRate) {
            TaxRate.LOW -> TaxRate.FAIR
            TaxRate.FAIR -> TaxRate.HARSH
            TaxRate.HARSH -> TaxRate.LOW
        }
        emitAudio(SimAudioEvent.UI_CLICK)
    }

    fun setSimSpeed(newSpeed: SimSpeed) {
        speed = newSpeed
        emitAudio(SimAudioEvent.UI_CLICK)
    }

    fun toggleFastSpeed() {
        speed = when (speed) {
            SimSpeed.PAUSED -> SimSpeed.NORMAL
            SimSpeed.NORMAL -> SimSpeed.FAST
            SimSpeed.FAST -> SimSpeed.NORMAL
        }
        emitAudio(SimAudioEvent.UI_CLICK)
    }

    fun tileCenterX(col: Float): Float = CastleConfig.GRID_ORIGIN_X + (col + 0.5f) * CastleConfig.TILE_W
    fun tileCenterY(row: Float): Float = CastleConfig.GRID_ORIGIN_Y + (row + 0.5f) * CastleConfig.TILE_H

    fun worldToCol(wx: Float): Int = ((wx - CastleConfig.GRID_ORIGIN_X) / CastleConfig.TILE_W).toInt()
    fun worldToRow(wy: Float): Int = ((wy - CastleConfig.GRID_ORIGIN_Y) / CastleConfig.TILE_H).toInt()

    fun isInBounds(col: Int, row: Int): Boolean =
        col in 0 until CastleConfig.GRID_COLS && row in 0 until CastleConfig.GRID_ROWS

    fun applyToolAt(col: Int, row: Int, isDrag: Boolean = false): Boolean {
        if (phase != GamePhase.PLAYING || !isInBounds(col, row)) return false
        val cell = cells[col][row]

        if (selectedTool == BuildTool.SELECT) {
            selectedCol = col
            selectedRow = row
            emitAudio(SimAudioEvent.UI_CLICK)
            return true
        }

        if (selectedTool == BuildTool.ERASE) {
            if (cell.structure == StructureType.NONE || cell.structure == StructureType.KEEP) return false
            val refundFactor = if (cell.stage == BuildStage.BLUEPRINT) 1.0f else 0.5f
            stone += (cell.structure.stoneCost * refundFactor).roundToInt()
            gold += (cell.structure.goldCost * refundFactor).roundToInt()
            clearCellStructure(cell)
            refreshGeometryAndCharter()
            emitAudio(SimAudioEvent.UI_CLICK)
            return true
        }

        val targetStructure = when (selectedTool) {
            BuildTool.WALL -> StructureType.WALL
            BuildTool.TOWER -> StructureType.TOWER
            BuildTool.GATEHOUSE -> StructureType.GATEHOUSE
            BuildTool.MOAT -> StructureType.MOAT
            else -> StructureType.NONE
        }
        if (targetStructure == StructureType.NONE) return false

        // Tapping an existing structure while holding a build tool selects it (unless dragging walls)
        if (cell.structure != StructureType.NONE) {
            if (!isDrag) {
                selectedCol = col
                selectedRow = row
                emitAudio(SimAudioEvent.UI_CLICK)
                return true
            }
            return false
        }

        if (!cell.isConstructable) {
            if (!isDrag) {
                showBanner("Cannot build on ${cell.terrain.name.lowercase()}", 1.8f)
            }
            return false
        }

        if (stone < targetStructure.stoneCost || gold < targetStructure.goldCost) {
            if (!isDrag) {
                val need = if (stone < targetStructure.stoneCost) "stone" else "gold"
                showBanner("Need more $need for ${targetStructure.label}", 2.0f)
            }
            return false
        }

        stone -= targetStructure.stoneCost
        gold -= targetStructure.goldCost
        cell.structure = targetStructure
        cell.buildProgress = 0f
        cell.wallTier = 1
        cell.hasBoilingOil = false
        cell.oilCooldown = 0f
        cell.maxHp = targetStructure.baseHp.toFloat()
        cell.hp = 0f
        cell.prioritized = false
        selectedCol = col
        selectedRow = row

        refreshGeometryAndCharter()
        spawnFx(tileCenterX(col.toFloat()), tileCenterY(row.toFloat()), FxKind.DUST)
        emitAudio(SimAudioEvent.PLACE_BLUEPRINT)
        return true
    }

    fun togglePrioritize(col: Int, row: Int): Boolean {
        if (!isInBounds(col, row)) return false
        val cell = cells[col][row]
        if (cell.structure == StructureType.NONE || cell.isComplete) return false
        cell.prioritized = !cell.prioritized
        emitAudio(SimAudioEvent.UI_CLICK)
        return true
    }

    fun upgradeWallToStone(col: Int, row: Int): Boolean {
        if (!isInBounds(col, row)) return false
        val cell = cells[col][row]
        if (cell.structure != StructureType.WALL || !cell.isComplete || cell.wallTier >= 2) return false
        if (stone < CastleConfig.WALL_UPGRADE_STONE || gold < CastleConfig.WALL_UPGRADE_GOLD) {
            showBanner("Need 10 Stone & 10 Gold to reinforce wall", 2.0f)
            return false
        }
        stone -= CastleConfig.WALL_UPGRADE_STONE
        gold -= CastleConfig.WALL_UPGRADE_GOLD
        cell.wallTier = 2
        cell.maxHp = 220f
        cell.hp = min(cell.maxHp, cell.hp + 100f)
        spawnFx(tileCenterX(col.toFloat()), tileCenterY(row.toFloat()), FxKind.DUST)
        emitAudio(SimAudioEvent.STONE_COMPLETE)
        return true
    }

    fun equipBoilingOil(col: Int, row: Int): Boolean {
        if (!isInBounds(col, row)) return false
        val cell = cells[col][row]
        val validHost = cell.structure == StructureType.WALL || cell.structure == StructureType.GATEHOUSE
        if (!validHost || !cell.isComplete || cell.hasBoilingOil) return false
        if (gold < CastleConfig.OIL_UPGRADE_GOLD) {
            showBanner("Need ${CastleConfig.OIL_UPGRADE_GOLD} Gold for Boiling Oil", 2.0f)
            return false
        }
        gold -= CastleConfig.OIL_UPGRADE_GOLD
        cell.hasBoilingOil = true
        cell.oilCooldown = 0f
        spawnFx(tileCenterX(col.toFloat()), tileCenterY(row.toFloat()), FxKind.OIL_SPLASH)
        emitAudio(SimAudioEvent.STONE_COMPLETE)
        return true
    }

    fun hireMason(): Boolean {
        if (phase != GamePhase.PLAYING) return false
        if (masons.size >= CastleConfig.MAX_MASONS) {
            showBanner("Mason Guild full (${CastleConfig.MAX_MASONS}/${CastleConfig.MAX_MASONS})", 2.0f)
            return false
        }
        if (gold < CastleConfig.MASON_HIRE_GOLD) {
            showBanner("Need ${CastleConfig.MASON_HIRE_GOLD} Gold to hire a Mason", 2.0f)
            return false
        }
        gold -= CastleConfig.MASON_HIRE_GOLD
        addBonusMason()
        emitAudio(SimAudioEvent.STONE_COMPLETE)
        return true
    }

    private fun addBonusMason() {
        if (masons.size >= CastleConfig.MAX_MASONS) return
        val kx = tileCenterX(scenario.keepCol + 0.5f)
        val ky = tileCenterY(scenario.keepRow + 0.5f)
        masons.add(MasonEntity(id = nextEntityId++, x = kx, y = ky))
        spawnFx(kx, ky + 16f, FxKind.TEXT_STONE, "+1 MASON")
    }

    fun hireArcher(targetCol: Int = -1, targetRow: Int = -1): Boolean {
        if (phase != GamePhase.PLAYING) return false
        if (gold < CastleConfig.ARCHER_HIRE_GOLD) {
            showBanner("Need ${CastleConfig.ARCHER_HIRE_GOLD} Gold for Archer", 2.0f)
            return false
        }
        val slot = findOpenTowerSlot(targetCol, targetRow)
        if (slot == null) {
            showBanner("Build a Tower first to station an Archer", 2.2f)
            return false
        }
        gold -= CastleConfig.ARCHER_HIRE_GOLD
        val (c, r) = slot
        val x = tileCenterX(c.toFloat())
        val y = tileCenterY(r.toFloat()) + 14f
        defenders.add(
            DefenderEntity(
                id = nextEntityId++,
                role = DefenderRole.ARCHER,
                x = x,
                y = y,
                homeCol = c,
                homeRow = r,
                hp = 70f,
                maxHp = 70f,
            ),
        )
        spawnFx(x, y + 12f, FxKind.TEXT_GOLD, "ARCHER READY")
        emitAudio(SimAudioEvent.BOW_TWANG)
        return true
    }

    fun hireGuard(targetCol: Int = -1, targetRow: Int = -1): Boolean {
        if (phase != GamePhase.PLAYING) return false
        if (gold < CastleConfig.GUARD_HIRE_GOLD) {
            showBanner("Need ${CastleConfig.GUARD_HIRE_GOLD} Gold for Guard", 2.0f)
            return false
        }
        val guardCount = defenders.count { it.role == DefenderRole.GUARD }
        if (guardCount >= 6) {
            showBanner("Garrison guard limit reached (6/6)", 2.0f)
            return false
        }
        val (c, r) = findGuardStation(targetCol, targetRow)
        gold -= CastleConfig.GUARD_HIRE_GOLD
        val x = tileCenterX(c.toFloat())
        val y = tileCenterY(r.toFloat())
        defenders.add(
            DefenderEntity(
                id = nextEntityId++,
                role = DefenderRole.GUARD,
                x = x,
                y = y,
                homeCol = c,
                homeRow = r,
                hp = 125f,
                maxHp = 125f,
            ),
        )
        spawnFx(x, y + 12f, FxKind.TEXT_GOLD, "GUARD READY")
        emitAudio(SimAudioEvent.STONE_COMPLETE)
        return true
    }

    private fun findOpenTowerSlot(preferredCol: Int, preferredRow: Int): Pair<Int, Int>? {
        fun isFreeTower(c: Int, r: Int): Boolean {
            if (!isInBounds(c, r)) return false
            val cell = cells[c][r]
            if (cell.structure != StructureType.TOWER || !cell.isComplete) return false
            return defenders.none { it.role == DefenderRole.ARCHER && it.homeCol == c && it.homeRow == r }
        }
        if (isFreeTower(preferredCol, preferredRow)) return preferredCol to preferredRow
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                if (isFreeTower(c, r)) return c to r
            }
        }
        return null
    }

    private fun findGuardStation(preferredCol: Int, preferredRow: Int): Pair<Int, Int> {
        if (isInBounds(preferredCol, preferredRow)) {
            val cell = cells[preferredCol][preferredRow]
            if (cell.structure == StructureType.GATEHOUSE && cell.isComplete) {
                return preferredCol to preferredRow
            }
        }
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (cell.structure == StructureType.GATEHOUSE && cell.isComplete &&
                    defenders.none { it.role == DefenderRole.GUARD && it.homeCol == c && it.homeRow == r }
                ) {
                    return c to r
                }
            }
        }
        return scenario.keepCol to (scenario.keepRow - 1).coerceAtLeast(0)
    }

    fun hasReadyBoilingOil(): Boolean {
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (cell.hasBoilingOil && cell.isComplete && cell.oilCooldown <= 0f) return true
            }
        }
        return false
    }

    fun triggerBoilingOil(preferredCol: Int = -1, preferredRow: Int = -1): Boolean {
        if (phase != GamePhase.PLAYING) return false
        var bestCell: GridCell? = null
        var bestScore = -1f

        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (!cell.hasBoilingOil || !cell.isComplete || cell.oilCooldown > 0f) continue
                val cx = tileCenterX(c.toFloat())
                val cy = tileCenterY(r.toFloat())
                val nearbyCount = enemies.count { hypot(it.x - cx, it.y - cy) <= CastleConfig.TILE_W * 2.5f }
                val score = nearbyCount * 10f + if (c == preferredCol && r == preferredRow) 50f else 0f
                if (score > bestScore) {
                    bestScore = score
                    bestCell = cell
                }
            }
        }

        val host = bestCell ?: run {
            showBanner("Equip Boiling Oil on a finished Wall or Gate first", 2.2f)
            return false
        }

        host.oilCooldown = CastleConfig.OIL_COOLDOWN_SEC
        val cx = tileCenterX(host.col.toFloat())
        val cy = tileCenterY(host.row.toFloat())
        val radius = CastleConfig.TILE_W * 2.5f
        val damage = 52f * oilDamageMultiplier

        var hitCount = 0
        for (enemy in enemies) {
            if (hypot(enemy.x - cx, enemy.y - cy) <= radius) {
                enemy.hp -= damage
                enemy.slowTimer = max(enemy.slowTimer, 3.2f)
                spawnFx(enemy.x, enemy.y + 10f, FxKind.OIL_SPLASH)
                hitCount++
            }
        }
        spawnFx(cx, cy, FxKind.OIL_SPLASH, if (hitCount > 0) "BOILING OIL!" else "OIL POURED")
        screenShakeTimer = max(screenShakeTimer, 0.22f)
        emitAudio(SimAudioEvent.OIL_SPLASH)
        cleanupDeadEnemies()
        return true
    }

    fun triggerFocusVolley(targetEnemyId: Int = -1): Boolean {
        if (phase != GamePhase.PLAYING || volleyCooldown > 0f) return false
        val target = enemies.firstOrNull { it.id == targetEnemyId }
            ?: enemies.maxByOrNull { it.maxHp + (if (it.type == EnemyType.RAM || it.type == EnemyType.OGRE) 500f else 0f) }
            ?: run {
                showBanner("No raiders on the field to target", 1.8f)
                return false
            }

        volleyCooldown = CastleConfig.VOLLEY_COOLDOWN_SEC
        target.markedTimer = 5.0f

        val churchDmgMult = factionChurchDamageMultiplier()
        val kx = tileCenterX(scenario.keepCol + 0.5f)
        val ky = tileCenterY(scenario.keepRow + 0.8f)
        spawnArrow(kx, ky, target, 24f * churchDmgMult)

        for (def in defenders) {
            if (def.role == DefenderRole.ARCHER) {
                spawnArrow(def.x, def.y + 8f, target, 28f * churchDmgMult)
            }
        }
        spawnFx(target.x, target.y + 18f, FxKind.TEXT_WARN, "FOCUS VOLLEY!")
        emitAudio(SimAudioEvent.BOW_TWANG)
        return true
    }

    fun triggerEmergencyPatch(): Boolean {
        if (phase != GamePhase.PLAYING || patchCooldown > 0f) return false
        if (stone < CastleConfig.PATCH_STONE_COST) {
            showBanner("Need ${CastleConfig.PATCH_STONE_COST} Stone for Emergency Patch", 2.0f)
            return false
        }

        var targetCell: GridCell? = null
        var lowestRatio = 0.99f
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (!cell.isComplete || cell.maxHp <= 0f || cell.structure == StructureType.KEEP) continue
                val ratio = cell.hp / cell.maxHp
                if (ratio < lowestRatio) {
                    lowestRatio = ratio
                    targetCell = cell
                }
            }
        }

        if (targetCell == null && keepHp < keepMaxHp) {
            stone -= CastleConfig.PATCH_STONE_COST
            patchCooldown = CastleConfig.PATCH_COOLDOWN_SEC
            keepHp = min(keepMaxHp, keepHp + keepMaxHp * 0.25f)
            val kx = tileCenterX(scenario.keepCol + 0.5f)
            val ky = tileCenterY(scenario.keepRow + 0.5f)
            spawnFx(kx, ky + 16f, FxKind.TEXT_STONE, "KEEP PATCHED")
            emitAudio(SimAudioEvent.STONE_COMPLETE)
            return true
        }

        val repaired = targetCell ?: run {
            showBanner("All castle walls are intact", 1.8f)
            return false
        }

        stone -= CastleConfig.PATCH_STONE_COST
        patchCooldown = CastleConfig.PATCH_COOLDOWN_SEC
        repaired.hp = min(repaired.maxHp, repaired.hp + repaired.maxHp * 0.38f)
        val cx = tileCenterX(repaired.col.toFloat())
        val cy = tileCenterY(repaired.row.toFloat())
        spawnFx(cx, cy + 12f, FxKind.TEXT_STONE, "REPAIRED!")
        emitAudio(SimAudioEvent.STONE_COMPLETE)
        return true
    }

    fun beginFinalSiege(): Boolean {
        if (phase != GamePhase.PLAYING || !charterStatus.complete || finalSiegeTriggered) return false
        finalSiegeTriggered = true
        raidWarningTimer = 0f
        raidWarningEdge = null

        // Noble boon: free Banner Knight joins for the Final Siege!
        if (noblesFavor > 75) {
            val (gc, gr) = findGuardStation(-1, -1)
            val gx = tileCenterX(gc.toFloat())
            val gy = tileCenterY(gr.toFloat())
            defenders.add(
                DefenderEntity(
                    id = nextEntityId++,
                    role = DefenderRole.BANNER_KNIGHT,
                    x = gx,
                    y = gy,
                    homeCol = gc,
                    homeRow = gr,
                    hp = 240f,
                    maxHp = 240f,
                ),
            )
            spawnFx(gx, gy + 16f, FxKind.TEXT_GOLD, "NOBLE KNIGHT!")
        }

        spawnRaidWave(scenario.finalSiege)
        showBanner("FINAL SIEGE! Hold the Keep to claim ${scenario.title}!", 4.5f)
        emitAudio(SimAudioEvent.HORN_RAID)
        return true
    }

    fun resolveCourtChoice(choiceIndex: Int): Boolean {
        val dilemma = activeDilemma ?: return false
        val choice = dilemma.choices.getOrNull(choiceIndex) ?: return false

        gold = max(0, gold + choice.goldDelta)
        stone = max(0, stone + choice.stoneDelta)
        noblesFavor = (noblesFavor + choice.noblesDelta).coerceIn(0, 100)
        churchFavor = (churchFavor + choice.churchDelta).coerceIn(0, 100)
        peasantsFavor = (peasantsFavor + choice.peasantsDelta).coerceIn(0, 100)
        if (choice.bonusMason) addBonusMason()
        if (choice.oilPowerBonus > 0f) oilDamageMultiplier += choice.oilPowerBonus

        activeDilemma = null
        phase = GamePhase.PLAYING
        emitAudio(SimAudioEvent.UI_CLICK)
        showBanner("${dilemma.envoyName}: ${choice.effectHint}", 3.0f)
        return true
    }

    fun step(rawDt: Float) {
        val clamped = rawDt.coerceIn(0f, CastleConfig.MAX_FRAME_DT)
        if (bannerMessageTimer > 0f) bannerMessageTimer = max(0f, bannerMessageTimer - clamped)
        if (screenShakeTimer > 0f) screenShakeTimer = max(0f, screenShakeTimer - clamped)

        if (phase != GamePhase.PLAYING) return

        val scaledDt = clamped * speed.multiplier
        if (scaledDt <= 0f) return

        accumulator += scaledDt
        var substeps = 0
        while (accumulator >= CastleConfig.FIXED_DT && substeps < 4) {
            fixedStep(CastleConfig.FIXED_DT)
            accumulator -= CastleConfig.FIXED_DT
            substeps++
        }
    }

    private fun fixedStep(dt: Float) {
        elapsedTime += dt
        if (volleyCooldown > 0f) volleyCooldown = max(0f, volleyCooldown - dt)
        if (patchCooldown > 0f) patchCooldown = max(0f, patchCooldown - dt)
        if (hammerSfxCooldown > 0f) hammerSfxCooldown = max(0f, hammerSfxCooldown - dt)

        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (cell.oilCooldown > 0f) cell.oilCooldown = max(0f, cell.oilCooldown - dt)
            }
        }

        updateTaxCycle(dt)
        updateMasons(dt)
        updateRaidSchedule(dt)
        updateCourtSchedule(dt)
        updateDefenders(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateFx(dt)

        // Check victory / defeat
        if (keepHp <= 0f) {
            keepHp = 0f
            phase = GamePhase.DEFEAT
            emitAudio(SimAudioEvent.WALL_CRUMBLE)
            return
        }

        if (finalSiegeTriggered && enemies.isEmpty()) {
            finalScore = computeFinalScore()
            phase = GamePhase.VICTORY
            emitAudio(SimAudioEvent.VICTORY_CHIME)
        }
    }

    private fun updateTaxCycle(dt: Float) {
        taxTimer -= dt
        if (taxTimer > 0f) return
        taxTimer += CastleConfig.TAX_INTERVAL_SEC

        var collected = taxRate.goldPerCycle
        if (peasantsFavor < 20) {
            collected = (collected * 0.55f).roundToInt()
            showBanner("Peasant tax strike! (+$collected Gold)", 2.5f)
        }
        gold += collected
        peasantsFavor = (peasantsFavor + taxRate.peasantDelta).coerceIn(0, 100)

        val kx = tileCenterX(scenario.keepCol + 0.5f)
        val ky = tileCenterY(scenario.keepRow + 1.0f)
        spawnFx(kx, ky, FxKind.TEXT_GOLD, "+${collected}g")
        emitAudio(SimAudioEvent.COIN_TAX)
    }

    private fun updateMasons(dt: Float) {
        val workRateMult = when {
            peasantsFavor < 30 -> 0.75f
            peasantsFavor > 75 -> 1.25f
            else -> 1.0f
        }

        for (mason in masons) {
            mason.animTime += dt
            val target = findMasonBuildTarget(mason)
            if (target != null) {
                mason.targetCol = target.col
                mason.targetRow = target.row
                val tx = tileCenterX(target.col.toFloat())
                val ty = tileCenterY(target.row.toFloat())
                val dist = hypot(tx - mason.x, ty - mason.y)
                if (dist > 14f) {
                    mason.isWorking = false
                    val moveSpeed = 68f * workRateMult
                    val vx = (tx - mason.x) / dist * moveSpeed
                    val vy = (ty - mason.y) / dist * moveSpeed
                    mason.facingRight = vx >= 0f
                    mason.x += vx * dt
                    mason.y += vy * dt
                } else {
                    mason.isWorking = true
                    var rate = (1.55f * workRateMult) / max(1f, target.structure.buildWork)
                    if (target.structure == StructureType.MOAT && isAdjacentToWater(target.col, target.row)) {
                        rate *= 2.0f
                    }
                    val prevStage = target.stage
                    target.buildProgress = min(1f, target.buildProgress + rate * dt)
                    target.hp = max(target.hp, target.maxHp * (0.4f + 0.6f * target.buildProgress))

                    mason.actionTimer += dt
                    if (mason.actionTimer >= 0.65f) {
                        mason.actionTimer = 0f
                        spawnFx(tx, ty + 8f, FxKind.DUST)
                        if (hammerSfxCooldown <= 0f) {
                            emitAudio(SimAudioEvent.HAMMER_TICK)
                            hammerSfxCooldown = 0.25f
                        }
                    }

                    if (prevStage != BuildStage.COMPLETE && target.stage == BuildStage.COMPLETE) {
                        target.hp = target.maxHp
                        target.prioritized = false
                        refreshGeometryAndCharter()
                        emitAudio(SimAudioEvent.STONE_COMPLETE)
                        if (charterStatus.complete && !finalSiegeTriggered) {
                            showBanner("CHARTER COMPLETE! Tap BEGIN SIEGE when ready!", 4.5f)
                        }
                    }
                }
            } else {
                // Idle masons mine the nearest active Quarry node
                val quarry = findNearestQuarry(mason.x, mason.y)
                if (quarry != null) {
                    val qx = tileCenterX(quarry.col.toFloat())
                    val qy = tileCenterY(quarry.row.toFloat())
                    val dist = hypot(qx - mason.x, qy - mason.y)
                    if (dist > 16f) {
                        mason.isWorking = false
                        val moveSpeed = 58f
                        val vx = (qx - mason.x) / dist * moveSpeed
                        val vy = (qy - mason.y) / dist * moveSpeed
                        mason.facingRight = vx >= 0f
                        mason.x += vx * dt
                        mason.y += vy * dt
                    } else {
                        mason.isWorking = true
                        mason.actionTimer += dt
                        if (mason.actionTimer >= 2.5f / workRateMult) {
                            mason.actionTimer = 0f
                            val mined = min(3, quarry.quarryStoneRemaining)
                            quarry.quarryStoneRemaining -= mined
                            stone += mined
                            spawnFx(qx, qy + 10f, FxKind.TEXT_STONE, "+${mined}s")
                            if (hammerSfxCooldown <= 0f) {
                                emitAudio(SimAudioEvent.HAMMER_TICK)
                                hammerSfxCooldown = 0.45f
                            }
                        }
                    }
                } else {
                    mason.isWorking = false
                }
            }
        }
    }

    private fun findMasonBuildTarget(mason: MasonEntity): GridCell? {
        // Keep current target if still unfinished and either prioritized or no prioritized cells exist
        val hasAnyPriority = hasAnyPrioritizedBlueprint()
        if (isInBounds(mason.targetCol, mason.targetRow)) {
            val cur = cells[mason.targetCol][mason.targetRow]
            if (cur.structure != StructureType.NONE && !cur.isComplete && (!hasAnyPriority || cur.prioritized)) {
                return cur
            }
        }
        var best: GridCell? = null
        var bestDist = Float.MAX_VALUE
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (cell.structure == StructureType.NONE || cell.isComplete) continue
                if (hasAnyPriority && !cell.prioritized) continue
                val d = hypot(tileCenterX(c.toFloat()) - mason.x, tileCenterY(r.toFloat()) - mason.y)
                if (d < bestDist) {
                    bestDist = d
                    best = cell
                }
            }
        }
        return best
    }

    private fun hasAnyPrioritizedBlueprint(): Boolean {
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (cell.structure != StructureType.NONE && !cell.isComplete && cell.prioritized) return true
            }
        }
        return false
    }

    private fun findNearestQuarry(mx: Float, my: Float): GridCell? {
        var best: GridCell? = null
        var bestDist = Float.MAX_VALUE
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (cell.terrain == TerrainType.QUARRY && cell.quarryStoneRemaining > 0) {
                    val d = hypot(tileCenterX(c.toFloat()) - mx, tileCenterY(r.toFloat()) - my)
                    if (d < bestDist) {
                        bestDist = d
                        best = cell
                    }
                }
            }
        }
        return best
    }

    private fun isAdjacentToWater(col: Int, row: Int): Boolean {
        val dc = intArrayOf(0, 1, 0, -1)
        val dr = intArrayOf(1, 0, -1, 0)
        for (i in 0 until 4) {
            val nc = col + dc[i]
            val nr = row + dr[i]
            if (!isInBounds(nc, nr)) continue
            val n = cells[nc][nr]
            if (n.terrain == TerrainType.RIVER || (n.structure == StructureType.MOAT && n.floodedMoat)) {
                return true
            }
        }
        return false
    }

    private fun updateRaidSchedule(dt: Float) {
        if (finalSiegeTriggered) {
            activeRaidInProgress = enemies.isNotEmpty()
            return
        }

        if (activeRaidInProgress && enemies.isEmpty()) {
            activeRaidInProgress = false
            val salvage = 18
            gold += salvage
            if (churchFavor > 75) {
                keepHp = min(keepMaxHp, keepHp + 20f)
            }
            showBanner("Raid repelled! +${salvage} Gold salvage", 3.0f)
            emitAudio(SimAudioEvent.COIN_TAX)
        }

        val upcoming = scenario.raids.getOrNull(nextRaidIndex) ?: return
        if (raidWarningTimer > 0f) {
            raidWarningTimer -= dt
            if (raidWarningTimer <= 0f) {
                raidWarningTimer = 0f
                raidWarningEdge = null
                spawnRaidWave(upcoming)
                nextRaidIndex++
                emitAudio(SimAudioEvent.HORN_RAID)
                showBanner("RAIDERS APPROACHING FROM ${upcoming.spawnEdge.name}!", 3.2f)
            }
            return
        }

        if (elapsedTime >= upcoming.triggerTimeSec - CastleConfig.RAID_WARNING_SEC && !activeRaidInProgress) {
            raidWarningTimer = CastleConfig.RAID_WARNING_SEC
            raidWarningEdge = upcoming.spawnEdge
            emitAudio(SimAudioEvent.HORN_RAID)
        }
    }

    private fun spawnRaidWave(wave: RaidWaveSpec) {
        activeRaidInProgress = true
        val roster = mutableListOf<EnemyType>()
        for ((type, count) in wave.units) {
            repeat(count) { roster.add(type) }
        }
        if (noblesFavor < 30) {
            roster.add(EnemyType.RAIDER)
        }
        if (fantasyMode) {
            // Classic Castles Fantasy Mode twist: add agile Goblins & heavy Siege Ogre!
            roster.add(EnemyType.GOBLIN)
            roster.add(EnemyType.GOBLIN)
            if (wave.isFinalSiege || nextRaidIndex >= 1) {
                roster.add(EnemyType.OGRE)
            }
        }

        roster.forEachIndexed { idx, type ->
            val (sx, sy) = computeSpawnPosition(wave.spawnEdge, idx, roster.size)
            enemies.add(
                EnemyEntity(
                    id = nextEntityId++,
                    type = type,
                    x = sx,
                    y = sy,
                    hp = type.maxHp,
                    maxHp = type.maxHp,
                    facingRight = wave.spawnEdge == SpawnEdge.WEST,
                ),
            )
        }
    }

    private fun computeSpawnPosition(edge: SpawnEdge, idx: Int, total: Int): Pair<Float, Float> {
        val spread = if (total <= 1) 0f else (idx.toFloat() / (total - 1) - 0.5f)
        return when (edge) {
            SpawnEdge.WEST -> (CastleConfig.GRID_ORIGIN_X - 24f - (idx % 3) * 16f) to
                (CastleConfig.GRID_ORIGIN_Y + CastleConfig.GRID_ROWS * CastleConfig.TILE_H * (0.5f + spread * 0.55f))
            SpawnEdge.EAST -> (CastleConfig.GRID_ORIGIN_X + CastleConfig.GRID_COLS * CastleConfig.TILE_W + 24f + (idx % 3) * 16f) to
                (CastleConfig.GRID_ORIGIN_Y + CastleConfig.GRID_ROWS * CastleConfig.TILE_H * (0.5f + spread * 0.55f))
            SpawnEdge.NORTH -> (CastleConfig.GRID_ORIGIN_X + CastleConfig.GRID_COLS * CastleConfig.TILE_W * (0.5f + spread * 0.45f)) to
                (CastleConfig.GRID_ORIGIN_Y + CastleConfig.GRID_ROWS * CastleConfig.TILE_H + 18f + (idx % 2) * 14f)
            SpawnEdge.SOUTH -> (CastleConfig.GRID_ORIGIN_X + CastleConfig.GRID_COLS * CastleConfig.TILE_W * (0.5f + spread * 0.45f)) to
                (CastleConfig.GRID_ORIGIN_Y - 18f - (idx % 2) * 14f)
        }
    }

    private fun updateCourtSchedule(dt: Float) {
        if (activeRaidInProgress || raidWarningTimer > 0f || finalSiegeTriggered) return
        courtTimer -= dt
        if (courtTimer > 0f) return
        courtTimer = CastleConfig.COURT_INTERVAL_SEC

        val pool = CourtDilemmaCatalog.poolFor(fantasyMode)
        val unseen = pool.filterNot { it.id in seenDilemmaIds }
        val chosen = if (unseen.isNotEmpty()) {
            unseen[dilemmaCursor % unseen.size]
        } else {
            seenDilemmaIds.clear()
            pool[dilemmaCursor % pool.size]
        }
        dilemmaCursor++
        seenDilemmaIds.add(chosen.id)
        activeDilemma = chosen
        phase = GamePhase.COURT_EVENT
        emitAudio(SimAudioEvent.COURT_FANFARE)
    }

    private fun factionChurchDamageMultiplier(): Float = when {
        churchFavor < 30 -> 0.85f
        churchFavor > 75 -> 1.15f
        else -> 1.0f
    }

    private fun updateDefenders(dt: Float) {
        val churchMult = factionChurchDamageMultiplier()
        val keepX = tileCenterX(scenario.keepCol + 0.5f)
        val keepY = tileCenterY(scenario.keepRow + 0.8f)

        // Passive Inner Keep arrow slit
        if (keepArrowCooldown > 0f) keepArrowCooldown -= dt
        if (keepArrowCooldown <= 0f && enemies.isNotEmpty()) {
            val target = findPriorityEnemyInRange(keepX, keepY, CastleConfig.TILE_W * 4.4f)
            if (target != null) {
                keepArrowCooldown = 1.45f / churchMult
                spawnArrow(keepX, keepY, target, 14f * churchMult)
                emitAudio(SimAudioEvent.BOW_TWANG)
            }
        }

        val iterator = defenders.iterator()
        while (iterator.hasNext()) {
            val def = iterator.next()
            def.animTime += dt
            if (def.attackCooldown > 0f) def.attackCooldown -= dt
            if (def.hp <= 0f) {
                iterator.remove()
                continue
            }

            if (def.role == DefenderRole.ARCHER) {
                val range = CastleConfig.TILE_W * 5.2f // +35% tower bonus built in
                val target = findPriorityEnemyInRange(def.x, def.y, range)
                if (target != null) {
                    def.facingRight = target.x >= def.x
                    if (def.attackCooldown <= 0f) {
                        def.attackCooldown = 1.05f / churchMult
                        spawnArrow(def.x, def.y + 6f, target, 19f * churchMult)
                        emitAudio(SimAudioEvent.BOW_TWANG)
                    }
                }
            } else {
                // Guard or Banner Knight intercepts nearby enemies around their station
                val homeX = tileCenterX(def.homeCol.toFloat())
                val homeY = tileCenterY(def.homeRow.toFloat())
                val threat = enemies.minByOrNull { hypot(it.x - homeX, it.y - homeY) }
                if (threat != null && hypot(threat.x - homeX, threat.y - homeY) <= CastleConfig.TILE_W * 3.4f) {
                    val dist = hypot(threat.x - def.x, threat.y - def.y)
                    def.facingRight = threat.x >= def.x
                    if (dist > 22f) {
                        val moveSpeed = if (def.role == DefenderRole.BANNER_KNIGHT) 86f else 68f
                        def.x += (threat.x - def.x) / dist * moveSpeed * dt
                        def.y += (threat.y - def.y) / dist * moveSpeed * dt
                    } else if (def.attackCooldown <= 0f) {
                        def.attackCooldown = 0.85f
                        val dmg = (if (def.role == DefenderRole.BANNER_KNIGHT) 28f else 17f) * churchMult
                        threat.hp -= dmg
                        spawnFx(threat.x, threat.y + 8f, FxKind.HIT_SPARK)
                    }
                } else {
                    val backDist = hypot(homeX - def.x, homeY - def.y)
                    if (backDist > 8f) {
                        def.x += (homeX - def.x) / backDist * 55f * dt
                        def.y += (homeY - def.y) / backDist * 55f * dt
                    }
                }
            }
        }
        cleanupDeadEnemies()
    }

    private fun findPriorityEnemyInRange(x: Float, y: Float, rangePx: Float): EnemyEntity? {
        var best: EnemyEntity? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (enemy in enemies) {
            if (enemy.hp <= 0f) continue
            val d = hypot(enemy.x - x, enemy.y - y)
            if (d > rangePx) continue
            val markBonus = if (enemy.markedTimer > 0f) 1000f else 0f
            val score = markBonus - d
            if (score > bestScore) {
                bestScore = score
                best = enemy
            }
        }
        return best
    }

    private fun updateEnemies(dt: Float) {
        val keepX = tileCenterX(scenario.keepCol + 0.5f)
        val keepY = tileCenterY(scenario.keepRow + 0.5f)

        for (enemy in enemies) {
            if (enemy.hp <= 0f) continue
            enemy.animTime += dt
            if (enemy.attackCooldown > 0f) enemy.attackCooldown -= dt
            if (enemy.slowTimer > 0f) enemy.slowTimer = max(0f, enemy.slowTimer - dt)
            if (enemy.markedTimer > 0f) enemy.markedTimer = max(0f, enemy.markedTimer - dt)

            // Check melee defender clash first
            val nearbyGuard = defenders.firstOrNull {
                it.role != DefenderRole.ARCHER && hypot(it.x - enemy.x, it.y - enemy.y) <= 26f
            }
            if (nearbyGuard != null) {
                if (enemy.attackCooldown <= 0f) {
                    enemy.attackCooldown = enemy.type.attackCooldown
                    nearbyGuard.hp -= enemy.type.attackDamage * 0.75f
                    spawnFx(nearbyGuard.x, nearbyGuard.y + 8f, FxKind.HIT_SPARK)
                }
                continue
            }

            // Target nearest Gatehouse for Rams, otherwise direct toward Keep
            val goalPair = if (enemy.type == EnemyType.RAM) {
                findNearestStructure(enemy.x, enemy.y, StructureType.GATEHOUSE) ?: (keepX to keepY)
            } else {
                keepX to keepY
            }
            val gx = goalPair.first
            val gy = goalPair.second
            val distToGoal = hypot(gx - enemy.x, gy - enemy.y)
            enemy.facingRight = gx >= enemy.x

            // Check if Bowman is in range of Keep or any blocking structure
            if (enemy.type == EnemyType.BOWMAN && distToGoal <= enemy.type.rangeTiles * CastleConfig.TILE_W) {
                if (enemy.attackCooldown <= 0f) {
                    enemy.attackCooldown = enemy.type.attackCooldown
                    keepHp -= enemy.type.attackDamage * 0.6f
                    spawnFx(keepX, keepY + 12f, FxKind.HIT_SPARK)
                }
                continue
            }

            // Check if already close enough to attack the Inner Keep
            if (hypot(keepX - enemy.x, keepY - enemy.y) <= CastleConfig.TILE_W * 1.25f) {
                if (enemy.attackCooldown <= 0f) {
                    enemy.attackCooldown = enemy.type.attackCooldown
                    keepHp -= enemy.type.attackDamage
                    screenShakeTimer = max(screenShakeTimer, 0.16f)
                    spawnFx(keepX, keepY + 14f, FxKind.HIT_SPARK)
                    if (enemy.type == EnemyType.RAM || enemy.type == EnemyType.OGRE) {
                        emitAudio(SimAudioEvent.RAM_THUD)
                    }
                }
                continue
            }

            // Compute desired next step
            var moveMult = if (enemy.slowTimer > 0f) 0.50f else 1.0f
            val curCol = worldToCol(enemy.x)
            val curRow = worldToRow(enemy.y)
            if (isInBounds(curCol, curRow)) {
                val curCell = cells[curCol][curRow]
                if (curCell.structure == StructureType.MOAT && curCell.isComplete) {
                    moveMult *= if (enemy.type == EnemyType.RAM) 0.18f else 0.45f
                }
            }

            val pxSpeed = enemy.type.speedTilesPerSec * CastleConfig.TILE_W * moveMult
            val dx = if (distToGoal > 1f) (gx - enemy.x) / distToGoal else 0f
            val dy = if (distToGoal > 1f) (gy - enemy.y) / distToGoal else 0f
            val nextX = enemy.x + dx * pxSpeed * dt
            val nextY = enemy.y + dy * pxSpeed * dt

            val nextCol = worldToCol(nextX)
            val nextRow = worldToRow(nextY)
            if (isInBounds(nextCol, nextRow)) {
                val nextCell = cells[nextCol][nextRow]
                // Blocked by an existing defensive structure (TIMBER / HALF_STONE / COMPLETE)
                val blocksEnemy = nextCell.structure != StructureType.NONE &&
                    nextCell.structure != StructureType.MOAT &&
                    nextCell.structure != StructureType.KEEP &&
                    nextCell.stage != BuildStage.BLUEPRINT

                if (blocksEnemy) {
                    if (enemy.attackCooldown <= 0f) {
                        enemy.attackCooldown = enemy.type.attackCooldown
                        val dmg = enemy.type.attackDamage * enemy.type.wallDamageMultiplier
                        nextCell.hp -= dmg
                        spawnFx(tileCenterX(nextCol.toFloat()), tileCenterY(nextRow.toFloat()) + 10f, FxKind.HIT_SPARK)
                        if (enemy.type == EnemyType.RAM || enemy.type == EnemyType.OGRE) {
                            emitAudio(SimAudioEvent.RAM_THUD)
                            screenShakeTimer = max(screenShakeTimer, 0.14f)
                        }
                        if (nextCell.hp <= 0f) {
                            clearCellStructure(nextCell)
                            refreshGeometryAndCharter()
                            emitAudio(SimAudioEvent.WALL_CRUMBLE)
                            showBanner("A wall section was breached!", 2.4f)
                        }
                    }
                    continue
                }

                // Avoid walking straight into deep River or Cliff: steer tangentially around it
                if (nextCell.terrain == TerrainType.RIVER || nextCell.terrain == TerrainType.CLIFF) {
                    val altX = enemy.x - dy * pxSpeed * dt
                    val altY = enemy.y + dx * pxSpeed * dt
                    val ac = worldToCol(altX)
                    val ar = worldToRow(altY)
                    if (!isInBounds(ac, ar) || (cells[ac][ar].terrain != TerrainType.RIVER && cells[ac][ar].terrain != TerrainType.CLIFF)) {
                        enemy.x = altX
                        enemy.y = altY
                    } else {
                        enemy.x = enemy.x + dy * pxSpeed * dt
                        enemy.y = enemy.y - dx * pxSpeed * dt
                    }
                    continue
                }
            }

            enemy.x = nextX
            enemy.y = nextY
        }
        cleanupDeadEnemies()
    }

    private fun findNearestStructure(x: Float, y: Float, type: StructureType): Pair<Float, Float>? {
        var best: Pair<Float, Float>? = null
        var bestDist = Float.MAX_VALUE
        for (c in 0 until CastleConfig.GRID_COLS) {
            for (r in 0 until CastleConfig.GRID_ROWS) {
                val cell = cells[c][r]
                if (cell.structure == type && cell.stage != BuildStage.BLUEPRINT) {
                    val cx = tileCenterX(c.toFloat())
                    val cy = tileCenterY(r.toFloat())
                    val d = hypot(cx - x, cy - y)
                    if (d < bestDist) {
                        bestDist = d
                        best = cx to cy
                    }
                }
            }
        }
        return best
    }

    private fun spawnArrow(sx: Float, sy: Float, target: EnemyEntity, damage: Float) {
        projectiles.add(
            ProjectileEntity(
                x = sx,
                y = sy,
                startX = sx,
                startY = sy,
                targetX = target.x,
                targetY = target.y + 8f,
                targetEnemyId = target.id,
                damage = damage,
                fromEnemy = false,
            ),
        )
    }

    private fun updateProjectiles(dt: Float) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.progress += dt / p.duration
            if (p.progress >= 1f) {
                val victim = enemies.firstOrNull { it.id == p.targetEnemyId }
                if (victim != null && victim.hp > 0f) {
                    val dmg = p.damage * (1f - victim.type.arrowResistance)
                    victim.hp -= dmg
                    spawnFx(victim.x, victim.y + 10f, FxKind.HIT_SPARK)
                }
                it.remove()
            } else {
                val t = p.progress
                val arc = kotlin.math.sin(t * kotlin.math.PI).toFloat() * 24f
                p.x = p.startX + (p.targetX - p.startX) * t
                p.y = p.startY + (p.targetY - p.startY) * t + arc
            }
        }
        cleanupDeadEnemies()
    }

    private fun cleanupDeadEnemies() {
        val it = enemies.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.hp <= 0f) {
                gold += e.type.goldReward
                enemiesDefeated++
                spawnFx(e.x, e.y + 10f, FxKind.TEXT_GOLD, "+${e.type.goldReward}g")
                it.remove()
            }
        }
    }

    private fun updateFx(dt: Float) {
        val it = fxList.iterator()
        while (it.hasNext()) {
            val fx = it.next()
            fx.life -= dt
            fx.y += fx.vy * dt
            if (fx.life <= 0f) it.remove()
        }
    }

    private fun spawnFx(x: Float, y: Float, kind: FxKind, text: String = "") {
        if (fxList.size > 60) fxList.removeAt(0)
        val dur = if (text.isNotEmpty()) 1.15f else 0.45f
        val vy = if (text.isNotEmpty()) 22f else 10f
        fxList.add(FloatingFx(x = x, y = y, vy = vy, life = dur, maxLife = dur, kind = kind, text = text))
    }

    private fun clearCellStructure(cell: GridCell) {
        cell.structure = StructureType.NONE
        cell.buildProgress = 0f
        cell.wallTier = 1
        cell.hasBoilingOil = false
        cell.oilCooldown = 0f
        cell.hp = 0f
        cell.maxHp = 0f
        cell.prioritized = false
        cell.floodedMoat = false
        defenders.removeAll { it.role == DefenderRole.ARCHER && it.homeCol == cell.col && it.homeRow == cell.row }
    }

    fun refreshGeometryAndCharter() {
        CharterEnclosureSystem.updateAutoTileMasks(cells)
        CharterEnclosureSystem.updateFloodedMoats(cells)
        charterStatus = CharterEnclosureSystem.evaluateCharter(
            cells = cells,
            keepCol = scenario.keepCol,
            keepRow = scenario.keepRow,
            req = scenario.charter,
        )
    }

    private fun computeFinalScore(): Int {
        val keepBonus = (keepHp * 3f).roundToInt()
        val economyBonus = gold * 2 + stone
        val factionBonus = (noblesFavor + churchFavor + peasantsFavor) * 3
        val fantasyBonus = if (fantasyMode) 300 else 0
        return keepBonus + economyBonus + factionBonus + enemiesDefeated * 15 + fantasyBonus
    }

    fun selectedCell(): GridCell? =
        if (isInBounds(selectedCol, selectedRow)) cells[selectedCol][selectedRow] else null
}
