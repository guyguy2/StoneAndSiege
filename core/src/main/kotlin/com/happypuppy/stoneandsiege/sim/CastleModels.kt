package com.happypuppy.stoneandsiege.sim

/**
 * Pure-Kotlin domain models for Stone & Siege (zero android.* or com.badlogic.gdx.* imports).
 */
object CastleConfig {
    const val WORLD_W = 960f
    const val WORLD_H = 540f

    const val GRID_COLS = 14
    const val GRID_ROWS = 10
    const val TILE_W = 48f
    const val TILE_H = 36f
    const val GRID_ORIGIN_X = 76f
    const val GRID_ORIGIN_Y = 96f

    const val FIXED_DT = 1f / 60f
    const val MAX_FRAME_DT = 0.05f

    const val TAX_INTERVAL_SEC = 15f
    const val COURT_INTERVAL_SEC = 40f
    const val RAID_WARNING_SEC = 10f

    const val MAX_MASONS = 8
    const val MASON_HIRE_GOLD = 25
    const val ARCHER_HIRE_GOLD = 20
    const val GUARD_HIRE_GOLD = 18

    const val WALL_UPGRADE_STONE = 10
    const val WALL_UPGRADE_GOLD = 10
    const val OIL_UPGRADE_GOLD = 18

    const val OIL_COOLDOWN_SEC = 12f
    const val VOLLEY_COOLDOWN_SEC = 14f
    const val PATCH_COOLDOWN_SEC = 18f
    const val PATCH_STONE_COST = 8
}

enum class TerrainType {
    GRASS,
    ROAD,
    RIVER,
    CLIFF,
    QUARRY,
    FOREST,
}

enum class StructureType(
    val label: String,
    val stoneCost: Int,
    val goldCost: Int,
    val buildWork: Float,
    val baseHp: Int,
) {
    NONE("None", 0, 0, 0f, 0),
    KEEP("Keep", 0, 0, 0f, 400),
    WALL("Wall", 8, 6, 10f, 120),
    TOWER("Tower", 18, 16, 18f, 280),
    GATEHOUSE("Gate", 16, 18, 20f, 260),
    MOAT("Moat", 0, 10, 12f, 0),
}

enum class BuildStage {
    BLUEPRINT,
    TIMBER,
    HALF_STONE,
    COMPLETE,
}

enum class BuildTool(val label: String) {
    SELECT("Select"),
    WALL("Wall"),
    TOWER("Tower"),
    GATEHOUSE("Gate"),
    MOAT("Moat"),
    ERASE("Clear"),
}

enum class TaxRate(val label: String, val goldPerCycle: Int, val peasantDelta: Int) {
    LOW("LOW", 14, 3),
    FAIR("FAIR", 24, 0),
    HARSH("HARSH", 38, -5),
}

enum class SimSpeed(val multiplier: Float, val label: String) {
    PAUSED(0f, "II"),
    NORMAL(1f, "1x"),
    FAST(2f, "2x"),
}

enum class GamePhase {
    TITLE,
    PLAYING,
    COURT_EVENT,
    PAUSED,
    VICTORY,
    DEFEAT,
}

enum class Faction(val label: String) {
    NOBLES("Nobles"),
    CHURCH("Church"),
    PEASANTS("Peasants"),
}

enum class EnvoyPortrait {
    NOBLE,
    ABBOT,
    PEASANT,
    WIZARD,
}

enum class EnemyType(
    val label: String,
    val maxHp: Float,
    val speedTilesPerSec: Float,
    val attackDamage: Float,
    val attackCooldown: Float,
    val rangeTiles: Float,
    val wallDamageMultiplier: Float,
    val arrowResistance: Float,
    val goldReward: Int,
    val isFantasy: Boolean = false,
) {
    RAIDER("Raider", 56f, 1.35f, 11f, 1.0f, 0.75f, 1.0f, 0.0f, 4),
    BOWMAN("Bowman", 42f, 1.10f, 9f, 1.55f, 3.2f, 0.6f, 0.0f, 5),
    SAPPER("Sapper", 68f, 1.20f, 14f, 1.05f, 0.75f, 2.2f, 0.1f, 6),
    RAM("Battering Ram", 210f, 0.62f, 34f, 1.85f, 0.85f, 2.4f, 0.60f, 12),
    GOBLIN("Goblin", 34f, 1.85f, 8f, 0.78f, 0.70f, 1.15f, 0.0f, 3, isFantasy = true),
    OGRE("Siege Ogre", 260f, 0.74f, 40f, 1.95f, 0.90f, 2.5f, 0.35f, 15, isFantasy = true),
}

enum class DefenderRole {
    ARCHER,
    GUARD,
    BANNER_KNIGHT,
}

enum class SimAudioEvent {
    UI_CLICK,
    PLACE_BLUEPRINT,
    HAMMER_TICK,
    STONE_COMPLETE,
    COIN_TAX,
    HORN_RAID,
    BOW_TWANG,
    OIL_SPLASH,
    RAM_THUD,
    WALL_CRUMBLE,
    COURT_FANFARE,
    VICTORY_CHIME,
}

data class GridCell(
    val col: Int,
    val row: Int,
    var terrain: TerrainType = TerrainType.GRASS,
    var quarryStoneRemaining: Int = 0,
    var structure: StructureType = StructureType.NONE,
    var buildProgress: Float = 0f, // 0f..1f
    var wallTier: Int = 1, // 1 = Timber/Stone base, 2 = Reinforced Stone
    var hasBoilingOil: Boolean = false,
    var oilCooldown: Float = 0f,
    var hp: Float = 0f,
    var maxHp: Float = 0f,
    var prioritized: Boolean = false,
    var floodedMoat: Boolean = false,
    var autoTileMask: Int = 0,
) {
    val stage: BuildStage
        get() = when {
            structure == StructureType.NONE -> BuildStage.BLUEPRINT
            structure == StructureType.KEEP -> BuildStage.COMPLETE
            buildProgress <= 0.001f -> BuildStage.BLUEPRINT
            buildProgress < 0.50f -> BuildStage.TIMBER
            buildProgress < 0.999f -> BuildStage.HALF_STONE
            else -> BuildStage.COMPLETE
        }

    val isComplete: Boolean
        get() = structure != StructureType.NONE && stage == BuildStage.COMPLETE

    val isConstructable: Boolean
        get() = terrain == TerrainType.GRASS || terrain == TerrainType.ROAD

    val isBarrierForEnclosure: Boolean
        get() = terrain == TerrainType.RIVER ||
            terrain == TerrainType.CLIFF ||
            (structure == StructureType.WALL && isComplete) ||
            (structure == StructureType.TOWER && isComplete) ||
            (structure == StructureType.GATEHOUSE && isComplete)
}

data class MasonEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var targetCol: Int = -1,
    var targetRow: Int = -1,
    var actionTimer: Float = 0f,
    var facingRight: Boolean = true,
    var isWorking: Boolean = false,
    var animTime: Float = 0f,
)

data class DefenderEntity(
    val id: Int,
    val role: DefenderRole,
    var x: Float,
    var y: Float,
    var homeCol: Int,
    var homeRow: Int,
    var hp: Float,
    var maxHp: Float,
    var attackCooldown: Float = 0f,
    var facingRight: Boolean = true,
    var animTime: Float = 0f,
)

data class EnemyEntity(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var attackCooldown: Float = 0f,
    var slowTimer: Float = 0f,
    var markedTimer: Float = 0f,
    var facingRight: Boolean = false,
    var animTime: Float = 0f,
)

data class ProjectileEntity(
    var x: Float,
    var y: Float,
    val startX: Float,
    val startY: Float,
    val targetX: Float,
    val targetY: Float,
    val targetEnemyId: Int,
    val damage: Float,
    val fromEnemy: Boolean,
    var progress: Float = 0f,
    val duration: Float = 0.28f,
)

data class FloatingFx(
    var x: Float,
    var y: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val kind: FxKind,
    val text: String = "",
)

enum class FxKind {
    DUST,
    OIL_SPLASH,
    HIT_SPARK,
    TEXT_GOLD,
    TEXT_STONE,
    TEXT_WARN,
}

data class CharterRequirement(
    val minWalls: Int,
    val minTowers: Int,
    val minGates: Int,
    val minMoats: Int,
    val requireEnclosure: Boolean = true,
)

data class CharterStatus(
    val builtWalls: Int,
    val builtTowers: Int,
    val builtGates: Int,
    val builtMoats: Int,
    val enclosed: Boolean,
    val percent: Int,
    val complete: Boolean,
)

data class DilemmaChoice(
    val label: String,
    val effectHint: String,
    val goldDelta: Int = 0,
    val stoneDelta: Int = 0,
    val noblesDelta: Int = 0,
    val churchDelta: Int = 0,
    val peasantsDelta: Int = 0,
    val bonusMason: Boolean = false,
    val oilPowerBonus: Float = 0f,
)

data class CourtDilemma(
    val id: String,
    val envoyName: String,
    val portrait: EnvoyPortrait,
    val promptLine1: String,
    val promptLine2: String,
    val choices: List<DilemmaChoice>,
    val isFantasy: Boolean = false,
)

data class RaidWaveSpec(
    val triggerTimeSec: Float,
    val spawnEdge: SpawnEdge,
    val units: List<Pair<EnemyType, Int>>,
    val isFinalSiege: Boolean = false,
)

enum class SpawnEdge {
    WEST,
    NORTH,
    SOUTH,
    EAST,
}

data class ScenarioSpec(
    val id: String,
    val index: Int,
    val title: String,
    val subtitle: String,
    val startGold: Int,
    val startStone: Int,
    val startMasons: Int,
    val keepCol: Int,
    val keepRow: Int,
    val charter: CharterRequirement,
    val terrainRows: List<String>, // 10 rows (row 9 top .. row 0 bottom), 14 chars each
    val quarryStonePerNode: Int,
    val raids: List<RaidWaveSpec>,
    val finalSiege: RaidWaveSpec,
)

data class GameSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val fantasyMode: Boolean = false,
)

data class CampaignProgress(
    val unlockedScenarioIndex: Int = 0,
    val completedScenarioIds: Set<String> = emptySet(),
    val bestScores: Map<String, Int> = emptyMap(),
)
