package com.happypuppy.stoneandsiege.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.Align
import kotlin.math.cos
import kotlin.math.sin

object GameUiPalette {
    val BG_CANVAS: Color = Color.valueOf("0B1020")
    val SURFACE_HUD: Color = Color(0.067f, 0.094f, 0.173f, 0.96f)
    val SURFACE_CARD: Color = Color(0.067f, 0.094f, 0.173f, 0.98f)
    val SURFACE_ELEVATED: Color = Color.valueOf("18223D")
    val BORDER_SUBTLE: Color = Color.valueOf("2B3A5C")
    val SCRIM_MODAL: Color = Color(0.027f, 0.043f, 0.086f, 0.76f)

    val TEXT_PRIMARY: Color = Color.valueOf("F8FAFC")
    val TEXT_SECONDARY: Color = Color.valueOf("CBD5E1")

    val ACCENT_PRIMARY: Color = Color.valueOf("22D3EE")
    val ACCENT_GOLD: Color = Color.valueOf("F59E0B")
    val ACCENT_DANGER: Color = Color.valueOf("FB7185")
    val ACCENT_SUCCESS: Color = Color.valueOf("34D399")
    val ACCENT_PURPLE: Color = Color.valueOf("A78BFA")
}

data class HitRect(
    var x: Float = 0f,
    var y: Float = 0f,
    var w: Float = 0f,
    var h: Float = 0f,
) {
    fun set(x: Float, y: Float, w: Float, h: Float): HitRect {
        this.x = x
        this.y = y
        this.w = w
        this.h = h
        return this
    }

    fun set(b: ControlBounds): HitRect = set(b.x, b.y, b.w, b.h)

    fun contains(px: Float, py: Float): Boolean =
        w > 0f && h > 0f && px >= x && px <= x + w && py >= y && py <= y + h
}

object GameUiPrimitives {
    private val shadowColor = Color(0.02f, 0.03f, 0.07f, 0.88f)
    private val gearAngles = FloatArray(8) { (it * Math.PI * 0.25).toFloat() }

    fun enableAlphaBlend() {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun drawRoundedRectFilled(
        shapes: ShapeRenderer,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        radius: Float,
        color: Color,
    ) {
        val r = radius.coerceAtMost(minOf(w, h) * 0.5f).coerceAtLeast(0f)
        shapes.color = color
        if (r <= 0.5f) {
            shapes.rect(x, y, w, h)
            return
        }
        shapes.rect(x + r, y, w - 2f * r, h)
        shapes.rect(x, y + r, r, h - 2f * r)
        shapes.rect(x + w - r, y + r, r, h - 2f * r)
        shapes.circle(x + r, y + r, r, 12)
        shapes.circle(x + w - r, y + r, r, 12)
        shapes.circle(x + r, y + h - r, r, 12)
        shapes.circle(x + w - r, y + h - r, r, 12)
    }

    fun drawCard(
        shapes: ShapeRenderer,
        rect: HitRect,
        fill: Color = GameUiPalette.SURFACE_CARD,
        border: Color = GameUiPalette.BORDER_SUBTLE,
        radius: Float = 16f,
        borderWidth: Float = 2f,
    ) {
        drawRoundedRectFilled(
            shapes,
            rect.x - borderWidth,
            rect.y - borderWidth,
            rect.w + borderWidth * 2f,
            rect.h + borderWidth * 2f,
            radius + borderWidth,
            border,
        )
        drawRoundedRectFilled(shapes, rect.x, rect.y, rect.w, rect.h, radius, fill)
    }

    fun drawButton(
        shapes: ShapeRenderer,
        rect: HitRect,
        fill: Color,
        border: Color = GameUiPalette.BORDER_SUBTLE,
        radius: Float = 10f,
    ) {
        drawRoundedRectFilled(shapes, rect.x - 1.5f, rect.y - 1.5f, rect.w + 3f, rect.h + 3f, radius + 1.5f, border)
        drawRoundedRectFilled(shapes, rect.x, rect.y, rect.w, rect.h, radius, fill)
    }

    // --- Drawn Vector Glyphs (Tier 1 Icon-Only Standard, Zero Raw ASCII) ---

    fun drawPauseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.rect(cx - 7f, cy - 8f, 4.5f, 16f)
        shapes.rect(cx + 2.5f, cy - 8f, 4.5f, 16f)
    }

    fun drawPlayTriangle(shapes: ShapeRenderer, cx: Float, cy: Float, size: Float, color: Color) {
        shapes.color = color
        shapes.triangle(cx - size * 0.45f, cy - size * 0.6f, cx - size * 0.45f, cy + size * 0.6f, cx + size * 0.65f, cy)
    }

    fun drawFastForwardIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        drawPlayTriangle(shapes, cx - 5f, cy, 11f, color)
        drawPlayTriangle(shapes, cx + 5f, cy, 11f, color)
    }

    fun drawCloseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.rectLine(cx - 7f, cy - 7f, cx + 7f, cy + 7f, 2.8f)
        shapes.rectLine(cx - 7f, cy + 7f, cx + 7f, cy - 7f, 2.8f)
    }

    fun drawGearIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, holeColor: Color) {
        shapes.color = color
        for (a in gearAngles) {
            val tx = cx + cos(a) * 8.5f
            val ty = cy + sin(a) * 8.5f
            shapes.circle(tx, ty, 2.6f, 8)
        }
        shapes.circle(cx, cy, 7.5f, 14)
        shapes.color = holeColor
        shapes.circle(cx, cy, 3.6f, 12)
    }

    fun drawHelpIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        // Clean question-mark loop + dot drawn as primitives
        shapes.circle(cx, cy + 4f, 5.2f, 12)
        shapes.color = GameUiPalette.SURFACE_ELEVATED
        shapes.circle(cx, cy + 4f, 2.6f, 10)
        shapes.rect(cx - 6f, cy - 1.5f, 5.5f, 5f)
        shapes.color = color
        shapes.rect(cx - 1.5f, cy - 3.5f, 3f, 5.5f)
        shapes.circle(cx, cy - 7.5f, 2.1f, 8)
    }

    fun drawInfoIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.circle(cx, cy + 7f, 2.2f, 10)
        shapes.rect(cx - 1.8f, cy - 8f, 3.6f, 11f)
    }

    fun drawCrownIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.rect(cx - 8f, cy - 5f, 16f, 4f)
        shapes.triangle(cx - 8f, cy - 1f, cx - 8f, cy + 6f, cx - 3f, cy - 1f)
        shapes.triangle(cx - 4f, cy - 1f, cx, cy + 8f, cx + 4f, cy - 1f)
        shapes.triangle(cx + 3f, cy - 1f, cx + 8f, cy + 6f, cx + 8f, cy - 1f)
    }

    fun drawCrossIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.rect(cx - 2f, cy - 7f, 4f, 14f)
        shapes.rect(cx - 6f, cy + 0.5f, 12f, 3.5f)
    }

    fun drawWheatIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.rect(cx - 1.2f, cy - 7f, 2.4f, 14f)
        shapes.circle(cx - 3.8f, cy + 3f, 2.2f, 8)
        shapes.circle(cx + 3.8f, cy + 3f, 2.2f, 8)
        shapes.circle(cx - 3.8f, cy - 1.5f, 2.2f, 8)
        shapes.circle(cx + 3.8f, cy - 1.5f, 2.2f, 8)
    }

    fun drawCoinIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.circle(cx, cy, 6.5f, 12)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.circle(cx, cy, 3.2f, 10)
    }

    fun drawStoneIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color) {
        shapes.color = color
        shapes.rect(cx - 7f, cy - 5f, 14f, 10f)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(cx - 7f, cy - 0.5f, 14f, 1.3f)
        shapes.rect(cx - 0.6f, cy - 0.5f, 1.3f, 5.5f)
    }

    fun drawCenteredText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        centerX: Float,
        centerY: Float,
        scale: Float = 0.36f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
        maxWidth: Float = 0f,
        shadow: Boolean = false,
    ) {
        font.data.setScale(scale)
        layout.setText(font, text)
        if (maxWidth > 0f && layout.width > maxWidth && layout.width > 1f) {
            val fitted = scale * (maxWidth / layout.width)
            font.data.setScale(fitted)
            layout.setText(font, text)
        }
        val drawX = centerX - layout.width * 0.5f
        val drawY = centerY + layout.height * 0.5f
        if (shadow) {
            shadowColor.set(0.02f, 0.03f, 0.07f, 0.88f * color.a)
            layout.setText(font, text, shadowColor, 0f, Align.left, false)
            font.draw(batch, layout, drawX + 1.4f, drawY - 1.4f)
        }
        layout.setText(font, text, color, 0f, Align.left, false)
        font.draw(batch, layout, drawX, drawY)
    }

    fun drawLeftText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        leftX: Float,
        centerY: Float,
        scale: Float = 0.34f,
        color: Color = GameUiPalette.TEXT_PRIMARY,
        maxWidth: Float = 0f,
    ) {
        font.data.setScale(scale)
        layout.setText(font, text)
        if (maxWidth > 0f && layout.width > maxWidth && layout.width > 1f) {
            font.data.setScale(scale * (maxWidth / layout.width))
            layout.setText(font, text)
        }
        layout.setText(font, text, color, 0f, Align.left, false)
        font.draw(batch, layout, leftX, centerY + layout.height * 0.5f)
    }
}
