package com.happypuppy.stoneandsiege.sim

import java.util.ArrayDeque

/**
 * Pure-Kotlin castle geometry helper:
 * - Flood-fill perimeter enclosure check (using completed walls, towers, gates, rivers, and cliffs).
 * - 4-bit cardinal auto-tile mask computation (N=1, E=2, S=4, W=8).
 * - Charter completion percentage calculation.
 */
object CharterEnclosureSystem {
    const val MASK_N = 1
    const val MASK_E = 2
    const val MASK_S = 4
    const val MASK_W = 8

    fun updateAutoTileMasks(cells: Array<Array<GridCell>>) {
        val cols = cells.size
        val rows = cells[0].size
        for (c in 0 until cols) {
            for (r in 0 until rows) {
                val cell = cells[c][r]
                if (cell.structure == StructureType.NONE || cell.structure == StructureType.MOAT) {
                    cell.autoTileMask = 0
                    continue
                }
                var mask = 0
                if (r + 1 < rows && connectsWall(cells[c][r + 1])) mask = mask or MASK_N
                if (c + 1 < cols && connectsWall(cells[c + 1][r])) mask = mask or MASK_E
                if (r - 1 >= 0 && connectsWall(cells[c][r - 1])) mask = mask or MASK_S
                if (c - 1 >= 0 && connectsWall(cells[c - 1][r])) mask = mask or MASK_W
                cell.autoTileMask = mask
            }
        }
    }

    private fun connectsWall(cell: GridCell): Boolean =
        cell.structure == StructureType.WALL ||
            cell.structure == StructureType.TOWER ||
            cell.structure == StructureType.GATEHOUSE ||
            cell.structure == StructureType.KEEP

    fun updateFloodedMoats(cells: Array<Array<GridCell>>) {
        val cols = cells.size
        val rows = cells[0].size
        val queue = ArrayDeque<Int>()
        val visited = BooleanArray(cols * rows)

        for (c in 0 until cols) {
            for (r in 0 until rows) {
                val cell = cells[c][r]
                cell.floodedMoat = false
                if (cell.terrain == TerrainType.RIVER) {
                    val idx = r * cols + c
                    visited[idx] = true
                    queue.add(idx)
                }
            }
        }

        val dc = intArrayOf(0, 1, 0, -1)
        val dr = intArrayOf(1, 0, -1, 0)
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val c = idx % cols
            val r = idx / cols
            for (d in 0 until 4) {
                val nc = c + dc[d]
                val nr = r + dr[d]
                if (nc !in 0 until cols || nr !in 0 until rows) continue
                val nIdx = nr * cols + nc
                if (visited[nIdx]) continue
                val neighbor = cells[nc][nr]
                if (neighbor.structure == StructureType.MOAT && neighbor.isComplete) {
                    visited[nIdx] = true
                    neighbor.floodedMoat = true
                    queue.add(nIdx)
                }
            }
        }
    }

    fun isKeepEnclosed(cells: Array<Array<GridCell>>, keepCol: Int, keepRow: Int): Boolean {
        val cols = cells.size
        val rows = cells[0].size
        val visited = BooleanArray(cols * rows)
        val queue = ArrayDeque<Int>()

        fun seedIfPassable(c: Int, r: Int) {
            val idx = r * cols + c
            if (visited[idx]) return
            if (!cells[c][r].isBarrierForEnclosure) {
                visited[idx] = true
                queue.add(idx)
            }
        }

        for (c in 0 until cols) {
            seedIfPassable(c, 0)
            seedIfPassable(c, rows - 1)
        }
        for (r in 0 until rows) {
            seedIfPassable(0, r)
            seedIfPassable(cols - 1, r)
        }

        val dc = intArrayOf(0, 1, 0, -1)
        val dr = intArrayOf(1, 0, -1, 0)
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val c = idx % cols
            val r = idx / cols
            if (c in keepCol..(keepCol + 1) && r in keepRow..(keepRow + 1)) {
                return false
            }
            for (d in 0 until 4) {
                val nc = c + dc[d]
                val nr = r + dr[d]
                if (nc !in 0 until cols || nr !in 0 until rows) continue
                val nIdx = nr * cols + nc
                if (visited[nIdx]) continue
                if (!cells[nc][nr].isBarrierForEnclosure) {
                    visited[nIdx] = true
                    queue.add(nIdx)
                }
            }
        }
        return true
    }

    fun evaluateCharter(
        cells: Array<Array<GridCell>>,
        keepCol: Int,
        keepRow: Int,
        req: CharterRequirement,
    ): CharterStatus {
        var walls = 0
        var towers = 0
        var gates = 0
        var moats = 0
        for (col in cells) {
            for (cell in col) {
                if (!cell.isComplete) continue
                when (cell.structure) {
                    StructureType.WALL -> walls++
                    StructureType.TOWER -> towers++
                    StructureType.GATEHOUSE -> gates++
                    StructureType.MOAT -> moats++
                    else -> Unit
                }
            }
        }

        val enclosed = if (req.requireEnclosure) isKeepEnclosed(cells, keepCol, keepRow) else true

        val parts = mutableListOf<Float>()
        if (req.minWalls > 0) parts += (walls.toFloat() / req.minWalls).coerceAtMost(1f)
        if (req.minTowers > 0) parts += (towers.toFloat() / req.minTowers).coerceAtMost(1f)
        if (req.minGates > 0) parts += (gates.toFloat() / req.minGates).coerceAtMost(1f)
        if (req.minMoats > 0) parts += (moats.toFloat() / req.minMoats).coerceAtMost(1f)
        if (req.requireEnclosure) parts += if (enclosed) 1f else 0f

        val pct = if (parts.isEmpty()) 100 else ((parts.sum() / parts.size) * 100f).toInt().coerceIn(0, 100)
        val complete = walls >= req.minWalls &&
            towers >= req.minTowers &&
            gates >= req.minGates &&
            moats >= req.minMoats &&
            enclosed

        return CharterStatus(
            builtWalls = walls,
            builtTowers = towers,
            builtGates = gates,
            builtMoats = moats,
            enclosed = enclosed,
            percent = if (complete) 100 else pct.coerceAtMost(99),
            complete = complete,
        )
    }
}
