package com.happypuppy.stoneandsiege.sim

/**
 * 24 curated Royal Court dilemmas (18 historical + 6 Fantasy Mode), inspired by Castles (1991).
 */
object CourtDilemmaCatalog {
    val allDilemmas: List<CourtDilemma> = listOf(
        // --- Historical (18) ---
        CourtDilemma(
            id = "abbey_roof",
            envoyName = "Abbot of Gwynedd",
            portrait = EnvoyPortrait.ABBOT,
            promptLine1 = "The monastery roof leaks before the autumn gales.",
            promptLine2 = "Will the Crown spare quarry stone for God's house?",
            choices = listOf(
                DilemmaChoice("Grant 18 Stone", "-18 Stone, +16 Church", stoneDelta = -18, churchDelta = 16),
                DilemmaChoice("Donate 16 Gold", "-16 Gold, +10 Church", goldDelta = -16, churchDelta = 10),
                DilemmaChoice("Keep for Walls", "-12 Church, +6 Nobles", churchDelta = -12, noblesDelta = 6),
            ),
        ),
        CourtDilemma(
            id = "slate_common",
            envoyName = "Guildmaster Owen",
            portrait = EnvoyPortrait.PEASANT,
            promptLine1 = "A rich slate vein lies beneath the village pasture.",
            promptLine2 = "Villagers beg you not to tear up their grazing land.",
            choices = listOf(
                DilemmaChoice("Quarry It Now", "+42 Stone, -14 Peasants", stoneDelta = 42, peasantsDelta = -14),
                DilemmaChoice("Pay Fair Rent", "+42 Stone, -24 Gold, +6 Peasants", stoneDelta = 42, goldDelta = -24, peasantsDelta = 6),
                DilemmaChoice("Spare Pasture", "+12 Peasants", peasantsDelta = 12),
            ),
        ),
        CourtDilemma(
            id = "baron_toll",
            envoyName = "Baron de Clare",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "Marcher lords demand a bridge toll on timber carts.",
            promptLine2 = "Backing them wins steel, but angers the shire.",
            choices = listOf(
                DilemmaChoice("Approve Toll", "+30 Gold, +14 Nobles, -12 Peasants", goldDelta = 30, noblesDelta = 14, peasantsDelta = -12),
                DilemmaChoice("Deny the Toll", "-12 Nobles, +12 Peasants", noblesDelta = -12, peasantsDelta = 12),
            ),
        ),
        CourtDilemma(
            id = "mason_guild",
            envoyName = "Master Mason Hugh",
            portrait = EnvoyPortrait.PEASANT,
            promptLine1 = "Traveling stonecutters from Chester seek steady work.",
            promptLine2 = "They ask for an upfront silver purse to join the keep.",
            choices = listOf(
                DilemmaChoice("Hire Journeyman", "-20 Gold, +1 Mason, +6 Peasants", goldDelta = -20, bonusMason = true, peasantsDelta = 6),
                DilemmaChoice("Buy Their Stone", "-18 Gold, +32 Stone", goldDelta = -18, stoneDelta = 32),
                DilemmaChoice("Turn Away", "+4 Nobles", noblesDelta = 4),
            ),
        ),
        CourtDilemma(
            id = "tithe_dispute",
            envoyName = "Bishop of Hereford",
            portrait = EnvoyPortrait.ABBOT,
            promptLine1 = "Your tax bailiffs collected coin from abbey tenants.",
            promptLine2 = "The Bishop insists the Crown return the church tithe.",
            choices = listOf(
                DilemmaChoice("Return 22 Gold", "-22 Gold, +16 Church", goldDelta = -22, churchDelta = 16),
                DilemmaChoice("Keep the Coin", "+12 Gold, -16 Church, +6 Nobles", goldDelta = 12, churchDelta = -16, noblesDelta = 6),
            ),
        ),
        CourtDilemma(
            id = "harvest_feast",
            envoyName = "Elder Branwen",
            portrait = EnvoyPortrait.PEASANT,
            promptLine1 = "A brief autumn feast would lift weary builders' spirits.",
            promptLine2 = "The cellar holds ale, if you fund the bread and roast.",
            choices = listOf(
                DilemmaChoice("Host the Feast", "-20 Gold, +18 Peasants, +6 Church", goldDelta = -20, peasantsDelta = 18, churchDelta = 6),
                DilemmaChoice("Stay at Work", "+14 Stone, -10 Peasants", stoneDelta = 14, peasantsDelta = -10),
            ),
        ),
        CourtDilemma(
            id = "royal_loan",
            envoyName = "Lord Mortimer",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "My coffers overflow after a border tournament.",
            promptLine2 = "Take 45 Gold for your walls, and remember my house.",
            choices = listOf(
                DilemmaChoice("Accept Gold", "+45 Gold, +10 Nobles, -8 Peasants", goldDelta = 45, noblesDelta = 10, peasantsDelta = -8),
                DilemmaChoice("Decline Favor", "-8 Nobles, +8 Church", noblesDelta = -8, churchDelta = 8),
            ),
        ),
        CourtDilemma(
            id = "pitch_merchant",
            envoyName = "Caravan Factor",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "A coastal wain carries refined pine pitch and tallow.",
            promptLine2 = "It will make your boiling oil cauldrons burn hotter.",
            choices = listOf(
                DilemmaChoice("Buy Pitch", "-24 Gold, +35% Oil Damage", goldDelta = -24, oilPowerBonus = 0.35f),
                DilemmaChoice("Trade Stone", "-16 Stone, +28 Gold", stoneDelta = -16, goldDelta = 28),
                DilemmaChoice("Pass", "+4 Peasants", peasantsDelta = 4),
            ),
        ),
        CourtDilemma(
            id = "chapel_blessing",
            envoyName = "Friar Thomas",
            portrait = EnvoyPortrait.ABBOT,
            promptLine1 = "Pilgrims offer alms if we erect a roadside shrine.",
            promptLine2 = "A handful of cut stone will win their prayers.",
            choices = listOf(
                DilemmaChoice("Build Shrine", "-12 Stone, +14 Church, +15 Gold", stoneDelta = -12, churchDelta = 14, goldDelta = 15),
                DilemmaChoice("Decline", "-8 Church", churchDelta = -8),
            ),
        ),
        CourtDilemma(
            id = "poacher_trial",
            envoyName = "Sheriff Gilbert",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "Hungry laborers poached deer from the Baron's woods.",
            promptLine2 = "The nobles demand harsh fines; the village pleads mercy.",
            choices = listOf(
                DilemmaChoice("Fine Poachers", "+22 Gold, +14 Nobles, -14 Peasants", goldDelta = 22, noblesDelta = 14, peasantsDelta = -14),
                DilemmaChoice("Show Mercy", "-12 Nobles, +14 Peasants, +6 Church", noblesDelta = -12, peasantsDelta = 14, churchDelta = 6),
            ),
        ),
        CourtDilemma(
            id = "quarry_collapse",
            envoyName = "Foreman Cadwal",
            portrait = EnvoyPortrait.PEASANT,
            promptLine1 = "A wet shale ridge cracked above the quarry pit.",
            promptLine2 = "Timber shoring costs coin, or we risk digging blind.",
            choices = listOf(
                DilemmaChoice("Shore Safely", "-18 Gold, +26 Stone, +10 Peasants", goldDelta = -18, stoneDelta = 26, peasantsDelta = 10),
                DilemmaChoice("Dig Anyway", "+36 Stone, -14 Peasants, -6 Church", stoneDelta = 36, peasantsDelta = -14, churchDelta = -6),
            ),
        ),
        CourtDilemma(
            id = "knight_ransom",
            envoyName = "Baroness Eleanor",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "Raiders captured a border squire near the south ford.",
            promptLine2 = "Paying his ransom wins noble banners to your cause.",
            choices = listOf(
                DilemmaChoice("Pay 25 Gold", "-25 Gold, +18 Nobles, +6 Church", goldDelta = -25, noblesDelta = 18, churchDelta = 6),
                DilemmaChoice("Refuse Ransom", "-16 Nobles, +10 Gold", noblesDelta = -16, goldDelta = 10),
            ),
        ),
        CourtDilemma(
            id = "bell_casting",
            envoyName = "Abbot of Gwynedd",
            portrait = EnvoyPortrait.ABBOT,
            promptLine1 = "A bronze watch bell would warn the shire of raiders.",
            promptLine2 = "The abbey will cast it if you split the silver.",
            choices = listOf(
                DilemmaChoice("Fund Bell", "-18 Gold, +14 Church, +8 Peasants", goldDelta = -18, churchDelta = 14, peasantsDelta = 8),
                DilemmaChoice("Save Treasury", "-8 Church", churchDelta = -8),
            ),
        ),
        CourtDilemma(
            id = "stone_barge",
            envoyName = "River Captain",
            portrait = EnvoyPortrait.PEASANT,
            promptLine1 = "A flat-bottom barge of dressed limestone drifted ashore.",
            promptLine2 = "Claim it for the keep, or pay the stranded crew.",
            choices = listOf(
                DilemmaChoice("Pay Salvage", "-16 Gold, +34 Stone, +8 Peasants", goldDelta = -16, stoneDelta = 34, peasantsDelta = 8),
                DilemmaChoice("Seize Cargo", "+34 Stone, -12 Peasants, +6 Nobles", stoneDelta = 34, peasantsDelta = -12, noblesDelta = 6),
            ),
        ),
        CourtDilemma(
            id = "border_duel",
            envoyName = "Sir Reginald",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "Two knights quarrel over who commands the eastern gate.",
            promptLine2 = "Pick a champion or let the abbey mediate peace.",
            choices = listOf(
                DilemmaChoice("Host Tourney", "-15 Gold, +16 Nobles, +6 Peasants", goldDelta = -15, noblesDelta = 16, peasantsDelta = 6),
                DilemmaChoice("Abbey Ruling", "+12 Church, -6 Nobles", churchDelta = 12, noblesDelta = -6),
            ),
        ),
        CourtDilemma(
            id = "orphan_apprentice",
            envoyName = "Elder Branwen",
            portrait = EnvoyPortrait.PEASANT,
            promptLine1 = "Strong youths from a burned hamlet seek castle shelter.",
            promptLine2 = "Train them as masons, or hand them to the abbey.",
            choices = listOf(
                DilemmaChoice("Train Mason", "-12 Gold, +1 Mason, +8 Peasants", goldDelta = -12, bonusMason = true, peasantsDelta = 8),
                DilemmaChoice("Send to Abbey", "+14 Church, +6 Peasants", churchDelta = 14, peasantsDelta = 6),
            ),
        ),
        CourtDilemma(
            id = "salt_monopoly",
            envoyName = "Baron de Clare",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "Controlling the shire salt pans fills the war chest.",
            promptLine2 = "Common folk will grumble, yet gold buys archers.",
            choices = listOf(
                DilemmaChoice("Tax the Salt", "+36 Gold, +8 Nobles, -12 Peasants", goldDelta = 36, noblesDelta = 8, peasantsDelta = -12),
                DilemmaChoice("Keep Free", "+10 Peasants, -6 Nobles", peasantsDelta = 10, noblesDelta = -6),
            ),
        ),
        CourtDilemma(
            id = "relic_procession",
            envoyName = "Bishop of Hereford",
            portrait = EnvoyPortrait.ABBOT,
            promptLine1 = "Carrying the abbey relic along the parapet rallies hearts.",
            promptLine2 = "A small gift of gold secures the clergy's blessing.",
            choices = listOf(
                DilemmaChoice("Bless Walls", "-14 Gold, +18 Church, +6 Peasants", goldDelta = -14, churchDelta = 18, peasantsDelta = 6),
                DilemmaChoice("Decline", "-10 Church, +6 Gold", churchDelta = -10, goldDelta = 6),
            ),
        ),

        // --- Fantasy Mode Exclusives (6) ---
        CourtDilemma(
            id = "alchemical_oil",
            envoyName = "Hedge Wizard Myrddin",
            portrait = EnvoyPortrait.WIZARD,
            promptLine1 = "Ogres march through the mist. My dragon-oil burns twice as fierce.",
            promptLine2 = "The Bishop scowls, yet your cauldrons will sear bone.",
            choices = listOf(
                DilemmaChoice("Buy Dragon-Oil", "-26 Gold, +50% Oil Damage, -10 Church", goldDelta = -26, oilPowerBonus = 0.50f, churchDelta = -10),
                DilemmaChoice("Banish Wizard", "+12 Church, +6 Nobles", churchDelta = 12, noblesDelta = 6),
            ),
            isFantasy = true,
        ),
        CourtDilemma(
            id = "golem_quarry",
            envoyName = "Hedge Wizard Myrddin",
            portrait = EnvoyPortrait.WIZARD,
            promptLine1 = "A bound earth spirit can cleave fifty blocks before dawn.",
            promptLine2 = "Pay in silver, and ignore the monks' muttering.",
            choices = listOf(
                DilemmaChoice("Summon Spirit", "-20 Gold, +50 Stone, -12 Church", goldDelta = -20, stoneDelta = 50, churchDelta = -12),
                DilemmaChoice("Refuse Magic", "+10 Church", churchDelta = 10),
            ),
            isFantasy = true,
        ),
        CourtDilemma(
            id = "goblin_truce",
            envoyName = "Elder Branwen",
            portrait = EnvoyPortrait.PEASANT,
            promptLine1 = "Goblin scavengers dropped a cart of quarried granite in flight.",
            promptLine2 = "Haul it in, or leave the cursed stones to the heather.",
            choices = listOf(
                DilemmaChoice("Claim Granite", "+38 Stone, -6 Church, +6 Peasants", stoneDelta = 38, churchDelta = -6, peasantsDelta = 6),
                DilemmaChoice("Bless & Bury", "+12 Church", churchDelta = 12),
            ),
            isFantasy = true,
        ),
        CourtDilemma(
            id = "dwarf_mason",
            envoyName = "Hedge Wizard Myrddin",
            portrait = EnvoyPortrait.WIZARD,
            promptLine1 = "A mountain stonewright followed my lantern down from the crags.",
            promptLine2 = "He asks for gold and good ale to join your builders.",
            choices = listOf(
                DilemmaChoice("Recruit Wright", "-22 Gold, +1 Mason, +20 Stone", goldDelta = -22, bonusMason = true, stoneDelta = 20),
                DilemmaChoice("Decline", "+6 Nobles", noblesDelta = 6),
            ),
            isFantasy = true,
        ),
        CourtDilemma(
            id = "ogre_bounty",
            envoyName = "Lord Mortimer",
            portrait = EnvoyPortrait.NOBLE,
            promptLine1 = "The Crown offers a bounty on ogre clubs brought to court.",
            promptLine2 = "Will you pledge your garrison to the Marcher hunt?",
            choices = listOf(
                DilemmaChoice("Claim Stipend", "+40 Gold, +12 Nobles, -8 Peasants", goldDelta = 40, noblesDelta = 12, peasantsDelta = -8),
                DilemmaChoice("Defend Shire", "+12 Peasants, +6 Church", peasantsDelta = 12, churchDelta = 6),
            ),
            isFantasy = true,
        ),
        CourtDilemma(
            id = "star_omen",
            envoyName = "Hedge Wizard Myrddin",
            portrait = EnvoyPortrait.WIZARD,
            promptLine1 = "A crimson comet crosses the marches tonight.",
            promptLine2 = "Read it as royal triumph, or call the shire to prayer.",
            choices = listOf(
                DilemmaChoice("Royal Triumph", "+14 Nobles, +20 Gold, -8 Church", noblesDelta = 14, goldDelta = 20, churchDelta = -8),
                DilemmaChoice("Call to Prayer", "+16 Church, +10 Peasants", churchDelta = 16, peasantsDelta = 10),
            ),
            isFantasy = true,
        ),
    )

    fun poolFor(fantasyMode: Boolean): List<CourtDilemma> =
        if (fantasyMode) allDilemmas else allDilemmas.filterNot { it.isFantasy }
}
