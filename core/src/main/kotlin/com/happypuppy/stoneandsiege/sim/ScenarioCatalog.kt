package com.happypuppy.stoneandsiege.sim

/**
 * Four handcrafted 14x10 Welsh Marches castle scenarios.
 * Legend for terrainRows (10 rows, top row 9 down to bottom row 0; 14 chars wide):
 *  '.' = GRASS   '=' = ROAD    '~' = RIVER
 *  '^' = CLIFF   'Q' = QUARRY  'T' = FOREST
 */
object ScenarioCatalog {
    val scenarios: List<ScenarioSpec> = listOf(
        // 1. River Bend: Broad eastern river shields the east flank; approachable first castle.
        ScenarioSpec(
            id = "river_bend",
            index = 0,
            title = "RIVER BEND",
            subtitle = "Shield your flank with the winding Wye",
            startGold = 120,
            startStone = 110,
            startMasons = 4,
            keepCol = 7,
            keepRow = 4,
            charter = CharterRequirement(minWalls = 10, minTowers = 2, minGates = 1, minMoats = 0),
            terrainRows = listOf(
                "TT.........~~T", // row 9 (top)
                "T..Q.......~~T", // row 8
                "............~~", // row 7
                "............~~", // row 6
                "====........~~", // row 5
                "====........~~", // row 4
                "............~~", // row 3
                "...........~~~", // row 2
                "T...Q.....~~~T", // row 1
                "TT.......~~~~T", // row 0 (bottom)
            ),
            quarryStonePerNode = 110,
            raids = listOf(
                RaidWaveSpec(
                    triggerTimeSec = 42f,
                    spawnEdge = SpawnEdge.WEST,
                    units = listOf(EnemyType.RAIDER to 3, EnemyType.BOWMAN to 1),
                ),
                RaidWaveSpec(
                    triggerTimeSec = 98f,
                    spawnEdge = SpawnEdge.WEST,
                    units = listOf(EnemyType.RAIDER to 4, EnemyType.BOWMAN to 2),
                ),
            ),
            finalSiege = RaidWaveSpec(
                triggerTimeSec = 0f,
                spawnEdge = SpawnEdge.WEST,
                units = listOf(EnemyType.RAIDER to 5, EnemyType.BOWMAN to 3, EnemyType.RAM to 1),
                isFinalSiege = true,
            ),
        ),

        // 2. Twin Fords: River bends across the north and south; raiders probe both crossings.
        ScenarioSpec(
            id = "twin_fords",
            index = 1,
            title = "TWIN FORDS",
            subtitle = "Hold two crossings against sappers",
            startGold = 110,
            startStone = 100,
            startMasons = 4,
            keepCol = 6,
            keepRow = 4,
            charter = CharterRequirement(minWalls = 14, minTowers = 3, minGates = 1, minMoats = 0),
            terrainRows = listOf(
                "TT~~~~==~~~~TT", // row 9
                "T..Q........^T", // row 8
                "............^^", // row 7
                ".............^", // row 6
                "===..........^", // row 5
                ".............^", // row 4
                ".............^", // row 3
                "............^^", // row 2
                "T..Q........^T", // row 1
                "TT~~~~==~~~~TT", // row 0
            ),
            quarryStonePerNode = 105,
            raids = listOf(
                RaidWaveSpec(
                    triggerTimeSec = 38f,
                    spawnEdge = SpawnEdge.NORTH,
                    units = listOf(EnemyType.RAIDER to 3, EnemyType.SAPPER to 2),
                ),
                RaidWaveSpec(
                    triggerTimeSec = 92f,
                    spawnEdge = SpawnEdge.SOUTH,
                    units = listOf(EnemyType.RAIDER to 4, EnemyType.BOWMAN to 2, EnemyType.SAPPER to 2),
                ),
            ),
            finalSiege = RaidWaveSpec(
                triggerTimeSec = 0f,
                spawnEdge = SpawnEdge.WEST,
                units = listOf(EnemyType.RAIDER to 5, EnemyType.SAPPER to 3, EnemyType.BOWMAN to 3, EnemyType.RAM to 1),
                isFinalSiege = true,
            ),
        ),

        // 3. Crag Pass: Narrow mountain ridges; moats shine in the pass.
        ScenarioSpec(
            id = "crag_pass",
            index = 2,
            title = "CRAG PASS",
            subtitle = "Dig deep moats in the highland gorge",
            startGold = 115,
            startStone = 95,
            startMasons = 5,
            keepCol = 7,
            keepRow = 4,
            charter = CharterRequirement(minWalls = 16, minTowers = 4, minGates = 1, minMoats = 4),
            terrainRows = listOf(
                "^^^^......^^^^", // row 9
                "^^^..Q.....^^^", // row 8
                "^^..........^^", // row 7
                ".............~", // row 6
                "====.........~", // row 5
                "====.........~", // row 4
                ".............~", // row 3
                "^^..........^^", // row 2
                "^^^..Q.....^^^", // row 1
                "^^^^......^^^^", // row 0
            ),
            quarryStonePerNode = 115,
            raids = listOf(
                RaidWaveSpec(
                    triggerTimeSec = 36f,
                    spawnEdge = SpawnEdge.WEST,
                    units = listOf(EnemyType.RAIDER to 4, EnemyType.SAPPER to 2),
                ),
                RaidWaveSpec(
                    triggerTimeSec = 84f,
                    spawnEdge = SpawnEdge.WEST,
                    units = listOf(EnemyType.RAIDER to 4, EnemyType.BOWMAN to 3, EnemyType.RAM to 1),
                ),
                RaidWaveSpec(
                    triggerTimeSec = 136f,
                    spawnEdge = SpawnEdge.WEST,
                    units = listOf(EnemyType.SAPPER to 4, EnemyType.BOWMAN to 3),
                ),
            ),
            finalSiege = RaidWaveSpec(
                triggerTimeSec = 0f,
                spawnEdge = SpawnEdge.WEST,
                units = listOf(EnemyType.RAIDER to 6, EnemyType.SAPPER to 4, EnemyType.BOWMAN to 3, EnemyType.RAM to 2),
                isFinalSiege = true,
            ),
        ),

        // 4. Highland Keep: Open plateau attacked from three sides.
        ScenarioSpec(
            id = "highland_keep",
            index = 3,
            title = "HIGHLAND KEEP",
            subtitle = "Build a concentric citadel on open ground",
            startGold = 135,
            startStone = 120,
            startMasons = 5,
            keepCol = 6,
            keepRow = 4,
            charter = CharterRequirement(minWalls = 20, minTowers = 5, minGates = 2, minMoats = 6),
            terrainRows = listOf(
                "TT....==....TT", // row 9
                "T..Q......Q..T", // row 8
                "..............", // row 7
                "..............", // row 6
                "===........===", // row 5
                "===........===", // row 4
                "..............", // row 3
                "..............", // row 2
                "T..Q......Q..T", // row 1
                "TT....==....TT", // row 0
            ),
            quarryStonePerNode = 90,
            raids = listOf(
                RaidWaveSpec(
                    triggerTimeSec = 35f,
                    spawnEdge = SpawnEdge.WEST,
                    units = listOf(EnemyType.RAIDER to 4, EnemyType.BOWMAN to 2),
                ),
                RaidWaveSpec(
                    triggerTimeSec = 82f,
                    spawnEdge = SpawnEdge.NORTH,
                    units = listOf(EnemyType.RAIDER to 4, EnemyType.SAPPER to 3, EnemyType.RAM to 1),
                ),
                RaidWaveSpec(
                    triggerTimeSec = 132f,
                    spawnEdge = SpawnEdge.EAST,
                    units = listOf(EnemyType.RAIDER to 5, EnemyType.BOWMAN to 3, EnemyType.SAPPER to 3),
                ),
            ),
            finalSiege = RaidWaveSpec(
                triggerTimeSec = 0f,
                spawnEdge = SpawnEdge.WEST,
                units = listOf(EnemyType.RAIDER to 8, EnemyType.SAPPER to 4, EnemyType.BOWMAN to 4, EnemyType.RAM to 2),
                isFinalSiege = true,
            ),
        ),
    )

    fun byIndex(index: Int): ScenarioSpec = scenarios[index.coerceIn(0, scenarios.lastIndex)]
}
