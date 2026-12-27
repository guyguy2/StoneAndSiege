package com.happypuppy.stoneandsiege.ui

/**
 * Pure-Kotlin 3-tier icon control registry for Stone & Siege (zero android.* or gdx.* imports).
 * Tested by UiIconControlsTest to enforce >= 48 touch targets, >= 8 gaps, and zero overlap.
 */
enum class ControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
    TEXT_CTA,
}

data class ControlBounds(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
)

data class UiControlSpec(
    val id: String,
    val contentDescription: String,
    val tier: ControlTier,
    val bounds: ControlBounds,
)

object StoneSiegeUiControls {
    const val MIN_TOUCH_SIZE = 48f
    const val MIN_GAP = 8f

    /**
     * Top-right HUD utility controls (Tier 1 icon-only).
     */
    fun topHudControls(worldW: Float, worldH: Float, rightInset: Float = 0f, topInset: Float = 0f): List<UiControlSpec> {
        val btn = 48f
        val gap = 8f
        val y = worldH - topInset - btn - 4f
        val rightEdge = worldW - rightInset - 8f
        val pauseX = rightEdge - btn
        val settingsX = pauseX - gap - btn
        val speedX = settingsX - gap - btn
        val helpX = speedX - gap - btn
        return listOf(
            UiControlSpec("hud_help", "Help and controls", ControlTier.ICON_ONLY, ControlBounds(helpX, y, btn, btn)),
            UiControlSpec("hud_speed", "Toggle simulation speed", ControlTier.ICON_ONLY, ControlBounds(speedX, y, btn, btn)),
            UiControlSpec("hud_settings", "Open settings", ControlTier.ICON_ONLY, ControlBounds(settingsX, y, btn, btn)),
            UiControlSpec("hud_pause", "Pause game", ControlTier.ICON_ONLY, ControlBounds(pauseX, y, btn, btn)),
        )
    }

    /**
     * Bottom action rail (Tier 2 icon + short label/cost).
     */
    fun bottomBuildRailControls(worldW: Float, bottomInset: Float = 0f, leftInset: Float = 0f): List<UiControlSpec> {
        val items = listOf(
            "tool_wall" to "Build curtain wall",
            "tool_tower" to "Build watchtower",
            "tool_gate" to "Build gatehouse",
            "tool_moat" to "Dig defensive moat",
            "tool_erase" to "Clear blueprint",
            "hire_archer" to "Hire tower archer",
            "hire_guard" to "Hire garrison guard",
            "hire_mason" to "Hire mason worker",
            "tax_dial" to "Cycle tax rate",
        )
        val btnW = 88f
        val btnH = 52f
        val gap = 8f
        val totalW = items.size * btnW + (items.size - 1) * gap
        val startX = maxOf(leftInset + 8f, (worldW - totalW) * 0.5f)
        val y = bottomInset + 6f
        return items.mapIndexed { idx, (id, desc) ->
            UiControlSpec(
                id = id,
                contentDescription = desc,
                tier = ControlTier.ICON_AND_LABEL,
                bounds = ControlBounds(startX + idx * (btnW + gap), y, btnW, btnH),
            )
        }
    }

    /**
     * Right-side siege command stack (Tier 2 icon + concise label).
     */
    fun siegeCommandControls(worldW: Float, rightInset: Float = 0f): List<UiControlSpec> {
        val btnW = 122f
        val btnH = 52f
        val gap = 10f
        val x = worldW - rightInset - btnW - 10f
        return listOf(
            UiControlSpec("cmd_oil", "Pour boiling oil", ControlTier.ICON_AND_LABEL, ControlBounds(x, 224f, btnW, btnH)),
            UiControlSpec("cmd_volley", "Focus archer volley", ControlTier.ICON_AND_LABEL, ControlBounds(x, 224f - btnH - gap, btnW, btnH)),
            UiControlSpec("cmd_patch", "Emergency masonry patch", ControlTier.ICON_AND_LABEL, ControlBounds(x, 224f - 2f * (btnH + gap), btnW, btnH)),
        )
    }

    /**
     * Top-right close icon for dismissible modals (Settings, About, Help).
     */
    fun modalCloseControl(cardX: Float, cardY: Float, cardW: Float, cardH: Float): UiControlSpec =
        UiControlSpec(
            id = "modal_close",
            contentDescription = "Close dialog",
            tier = ControlTier.ICON_ONLY,
            bounds = ControlBounds(cardX + cardW - 56f, cardY + cardH - 56f, 48f, 48f),
        )
}
