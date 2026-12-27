package com.happypuppy.stoneandsiege.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Disposable
import com.happypuppy.stoneandsiege.sim.EnemyType
import com.happypuppy.stoneandsiege.sim.EnvoyPortrait

/**
 * Loads and owns all 16-bit sprites, terrain props, pixel-dithered ground tiles, backdrop, and logo textures.
 */
class CastleSprites : Disposable {
    private val textures = mutableListOf<Texture>()

    lateinit var bgTitleKeep: Texture
    lateinit var happyPuppyLogo: Texture

    lateinit var structKeep: Texture
    lateinit var structTower: Texture
    lateinit var structGatehouse: Texture
    lateinit var structWallStone: Texture
    lateinit var structWallTimber: Texture

    lateinit var propTrees: Texture
    lateinit var propQuarry: Texture
    lateinit var propCliff: Texture

    lateinit var unitMason: Texture
    lateinit var unitArcher: Texture
    lateinit var unitGuard: Texture

    lateinit var enemyRaider: Texture
    lateinit var enemySapper: Texture
    lateinit var enemyRam: Texture
    lateinit var enemyOgre: Texture
    lateinit var enemyGoblin: Texture

    lateinit var portraitNoble: Texture
    lateinit var portraitAbbot: Texture
    lateinit var portraitPeasant: Texture
    lateinit var portraitWizard: Texture

    // Procedural 16-bit pixel-dithered ground tiles (24x18 crisp Nearest scaled 2x to 48x36)
    lateinit var tileGrassA: Texture
    lateinit var tileGrassB: Texture
    lateinit var tileRoad: Texture
    lateinit var tileRiver0: Texture
    lateinit var tileRiver1: Texture
    lateinit var tileMoatDry: Texture
    lateinit var tileMoatWet: Texture

    fun load() {
        bgTitleKeep = loadTex("sprites/bg_title_keep.png")
        happyPuppyLogo = loadTex("happy_puppy_logo.png")

        structKeep = loadTex("sprites/struct_keep.png")
        structTower = loadTex("sprites/struct_tower.png")
        structGatehouse = loadTex("sprites/struct_gatehouse.png")
        structWallStone = loadTex("sprites/struct_wall_stone.png")
        structWallTimber = loadTex("sprites/struct_wall_timber.png")

        propTrees = loadTex("sprites/prop_trees.png")
        propQuarry = loadTex("sprites/prop_quarry.png")
        propCliff = loadTex("sprites/prop_cliff.png")

        unitMason = loadTex("sprites/unit_mason.png")
        unitArcher = loadTex("sprites/unit_archer.png")
        unitGuard = loadTex("sprites/unit_guard.png")

        enemyRaider = loadTex("sprites/enemy_raider.png")
        enemySapper = loadTex("sprites/enemy_sapper.png")
        enemyRam = loadTex("sprites/enemy_ram.png")
        enemyOgre = loadTex("sprites/enemy_ogre.png")
        enemyGoblin = loadTex("sprites/enemy_goblin.png")

        portraitNoble = loadTex("sprites/portrait_noble.png")
        portraitAbbot = loadTex("sprites/portrait_abbot.png")
        portraitPeasant = loadTex("sprites/portrait_peasant.png")
        portraitWizard = loadTex("sprites/portrait_wizard.png")

        tileGrassA = buildGrassTile(seed = 11, baseHex = "3E733B", lightHex = "4E8747", darkHex = "315E2F", flowerHex = "EAB308")
        tileGrassB = buildGrassTile(seed = 29, baseHex = "447C40", lightHex = "55914D", darkHex = "376834", flowerHex = "F8FAFC")
        tileRoad = buildRoadTile()
        tileRiver0 = buildRiverTile(phase = 0)
        tileRiver1 = buildRiverTile(phase = 1)
        tileMoatDry = buildMoatTile(flooded = false)
        tileMoatWet = buildMoatTile(flooded = true)
    }

    private fun loadTex(path: String): Texture {
        val tex = Texture(Gdx.files.internal(path))
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        textures.add(tex)
        return tex
    }

    private fun createPixelTile(draw: (Pixmap) -> Unit): Texture {
        val pm = Pixmap(24, 18, Pixmap.Format.RGBA8888)
        draw(pm)
        val tex = Texture(pm)
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        pm.dispose()
        textures.add(tex)
        return tex
    }

    private fun hash(x: Int, y: Int, seed: Int): Int {
        var h = x * 374761393 + y * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        return (h xor (h ushr 16)) and 0x7fffffff
    }

    private fun buildGrassTile(
        seed: Int,
        baseHex: String,
        lightHex: String,
        darkHex: String,
        flowerHex: String,
    ): Texture = createPixelTile { pm ->
        val base = Color.valueOf(baseHex)
        val light = Color.valueOf(lightHex)
        val dark = Color.valueOf(darkHex)
        val flower = Color.valueOf(flowerHex)
        pm.setColor(base)
        pm.fill()
        for (y in 0 until 18) {
            for (x in 0 until 24) {
                val r = hash(x, y, seed) % 100
                when {
                    r < 14 -> {
                        pm.setColor(light)
                        pm.drawPixel(x, y)
                    }
                    r < 25 -> {
                        pm.setColor(dark)
                        pm.drawPixel(x, y)
                    }
                    r == 99 && x in 2..21 && y in 2..15 -> {
                        pm.setColor(flower)
                        pm.drawPixel(x, y)
                    }
                }
            }
        }
        // Subtle 2px highland grass blades
        pm.setColor(light)
        pm.drawPixel(5, 6); pm.drawPixel(6, 5)
        pm.drawPixel(17, 12); pm.drawPixel(18, 11)
        pm.setColor(dark)
        pm.drawPixel(12, 9); pm.drawPixel(13, 9)
    }

    private fun buildRoadTile(): Texture = createPixelTile { pm ->
        val grassEdge = Color.valueOf("3A6B37")
        val dirtDark = Color.valueOf("6B5339")
        val dirtBase = Color.valueOf("8D7250")
        val pebble = Color.valueOf("B09775")
        pm.setColor(grassEdge)
        pm.fill()
        pm.setColor(dirtDark)
        pm.fillRectangle(0, 2, 24, 14)
        pm.setColor(dirtBase)
        pm.fillRectangle(0, 3, 24, 12)
        for (y in 3 until 15) {
            for (x in 0 until 24) {
                val r = hash(x, y, 71) % 100
                if (r < 12) {
                    pm.setColor(pebble)
                    pm.drawPixel(x, y)
                } else if (r < 26) {
                    pm.setColor(dirtDark)
                    pm.drawPixel(x, y)
                }
            }
        }
    }

    private fun buildRiverTile(phase: Int): Texture = createPixelTile { pm ->
        val deep = Color.valueOf("1B537D")
        val mid = Color.valueOf("266E9E")
        val highlight = Color.valueOf("5BB7E4")
        val foam = Color.valueOf("A8E1F8")
        pm.setColor(deep)
        pm.fill()
        for (y in 0 until 18) {
            for (x in 0 until 24) {
                val r = hash(x, y, 101 + phase) % 100
                if (r < 28) {
                    pm.setColor(mid)
                    pm.drawPixel(x, y)
                }
            }
        }
        val shift = phase * 5
        pm.setColor(highlight)
        pm.fillRectangle((3 + shift) % 18, 4, 6, 1)
        pm.fillRectangle((11 - shift + 18) % 18, 10, 6, 1)
        pm.fillRectangle((6 + shift) % 18, 15, 5, 1)
        pm.setColor(foam)
        pm.fillRectangle((5 + shift) % 18, 4, 2, 1)
        pm.fillRectangle((13 - shift + 18) % 18, 10, 2, 1)
    }

    private fun buildMoatTile(flooded: Boolean): Texture = createPixelTile { pm ->
        val rim = Color.valueOf("59442E")
        val wallShade = Color.valueOf("3A2C1E")
        val floor = if (flooded) Color.valueOf("1F648C") else Color.valueOf("4C3A28")
        val accent = if (flooded) Color.valueOf("73C7ED") else Color.valueOf("614B35")
        pm.setColor(rim)
        pm.fill()
        pm.setColor(wallShade)
        pm.fillRectangle(1, 1, 22, 16)
        pm.setColor(floor)
        pm.fillRectangle(2, 3, 20, 13)
        pm.setColor(accent)
        pm.fillRectangle(5, 7, 6, 1)
        pm.fillRectangle(12, 12, 5, 1)
    }

    fun enemyTexture(type: EnemyType): Texture = when (type) {
        EnemyType.RAIDER -> enemyRaider
        EnemyType.BOWMAN -> enemyRaider
        EnemyType.SAPPER -> enemySapper
        EnemyType.RAM -> enemyRam
        EnemyType.GOBLIN -> enemyGoblin
        EnemyType.OGRE -> enemyOgre
    }

    fun portraitTexture(portrait: EnvoyPortrait): Texture = when (portrait) {
        EnvoyPortrait.NOBLE -> portraitNoble
        EnvoyPortrait.ABBOT -> portraitAbbot
        EnvoyPortrait.PEASANT -> portraitPeasant
        EnvoyPortrait.WIZARD -> portraitWizard
    }

    override fun dispose() {
        textures.forEach { it.dispose() }
        textures.clear()
    }
}
