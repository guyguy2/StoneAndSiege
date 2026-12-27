package com.happypuppy.stoneandsiege.sim

/**
 * Corrupt-safe pure-Kotlin codec for campaign progress and settings.
 */
object StoneSiegeSaveCodec {
    private const val VERSION = 1

    fun encodeProgress(progress: CampaignProgress): String {
        val completed = progress.completedScenarioIds.sorted().joinToString(",")
        val scores = progress.bestScores.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }
        return "v=$VERSION;unlocked=${progress.unlockedScenarioIndex};done=$completed;scores=$scores"
    }

    fun decodeProgress(raw: String?): CampaignProgress {
        if (raw.isNullOrBlank()) return CampaignProgress()
        return try {
            val parts = raw.split(";").associate { token ->
                val idx = token.indexOf('=')
                if (idx <= 0) "" to "" else token.substring(0, idx) to token.substring(idx + 1)
            }
            val unlocked = parts["unlocked"]?.toIntOrNull()?.coerceIn(0, ScenarioCatalog.scenarios.lastIndex) ?: 0
            val done = parts["done"].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            val scores = mutableMapOf<String, Int>()
            parts["scores"].orEmpty()
                .split(",")
                .forEach { entry ->
                    val colon = entry.indexOf(':')
                    if (colon > 0) {
                        val key = entry.substring(0, colon).trim()
                        val value = entry.substring(colon + 1).trim().toIntOrNull()
                        if (key.isNotEmpty() && value != null && value >= 0) {
                            scores[key] = value
                        }
                    }
                }
            CampaignProgress(
                unlockedScenarioIndex = unlocked,
                completedScenarioIds = done,
                bestScores = scores,
            )
        } catch (_: Exception) {
            CampaignProgress()
        }
    }
}
