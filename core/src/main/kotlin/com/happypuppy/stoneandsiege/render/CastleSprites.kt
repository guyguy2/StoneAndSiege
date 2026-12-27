package com.happypuppy.stoneandsiege.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Disposable
import com.happypuppy.stoneandsiege.sim.EnemyType
import com.happypuppy.stoneandsiege.sim.EnvoyPortrait

/**
 * Loads and owns all 16-bit sprites, backdrop, and studio logo textures.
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

    fun load() {
        bgTitleKeep = loadTex("sprites/bg_title_keep.png")
        happyPuppyLogo = loadTex("happy_puppy_logo.png")

        structKeep = loadTex("sprites/struct_keep.png")
        structTower = loadTex("sprites/struct_tower.png")
        structGatehouse = loadTex("sprites/struct_gatehouse.png")
        structWallStone = loadTex("sprites/struct_wall_stone.png")
        structWallTimber = loadTex("sprites/struct_wall_timber.png")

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
    }

    private fun loadTex(path: String): Texture {
        val tex = Texture(Gdx.files.internal(path))
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        textures.add(tex)
        return tex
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
