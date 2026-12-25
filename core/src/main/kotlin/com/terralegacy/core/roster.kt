package com.terralegacy.core

object Roster {
    val CHARACTERS: List<CharacterDef> = listOf(
        CharacterDef(
            id = "kael", name = "Kael", title = "le Brave",
            lore = "Dernier capitaine de la garde de Valombre, Kael a juré de protéger les terres après la chute du royaume. Son épée ne tremble jamais — mais son cœur saigne à chaque village brûlé.",
            maxHp = 120, atk = 12, skillName = "Estocade", skillMultiplier = 2.0, price = 0, colorHex = "#3C6E91", icon = "🗡️",
        ),
        CharacterDef(
            id = "lyra", name = "Lyra", title = "l'Archeresse",
            lore = "Élevée dans les forêts de Sylvalune, Lyra abat sa cible avant même qu'elle ne voie l'arc. On raconte qu'elle a décoché une flèche qui a éteint un incendie… d'une seule goutte de pluie.",
            maxHp = 90, atk = 10, skillName = "Tir précis", skillMultiplier = 2.2, price = 0, colorHex = "#6F8D5E", icon = "🏹", range = 3,
        ),
        CharacterDef(
            id = "morwen", name = "Morwen", title = "l'Enchanteresse",
            lore = "Gardienne des derniers grimoires, Morwen a enfermé son propre nom dans un sort pour ne jamais l'oublier. Sa magie chante quand elle frappe.",
            maxHp = 80, atk = 16, skillName = "Boule de feu", skillMultiplier = 3.0, price = 300, colorHex = "#8E44AD", icon = "🔮", range = 2,
        ),
        CharacterDef(
            id = "brutus", name = "Brutus", title = "le Chevalier",
            lore = "Brutus a enterré trois rois et porté le deuil à chaque fois. Son bouclier a des encoches — une par vie sauvée. Il ne sourit plus, mais il tient toujours debout.",
            maxHp = 220, atk = 9, skillName = "Coup de bouclier", skillMultiplier = 1.8, price = 500, colorHex = "#B08D3E", icon = "🛡️",
        ),
        CharacterDef(
            id = "sable", name = "Sable", title = "l'Ombre",
            lore = "Personne n'a jamais vu le visage de Sable, seulement son ombre passer. Les banques de la capitale gardent ses dettes… et personne n'ose les réclamer.",
            maxHp = 100, atk = 15, skillName = "Lame tournoyante", skillMultiplier = 2.4, price = 800, colorHex = "#444444", icon = "🥷",
        ),
        CharacterDef(
            id = "aurelia", name = "Aurélia", title = "la Paladine",
            lore = "Aurélia a prêté serment sur les cendres de sa cité. Sa lumière ne tue pas les ténèbres : elle les nomme, et les fait fuir. Les enfants de Valombre l'appellent « Maman-Soleil ».",
            maxHp = 180, atk = 14, skillName = "Lumière vengeresse", skillMultiplier = 2.6, price = 1500, colorHex = "#E9C770", icon = "✨", range = 2,
        ),
        CharacterDef(
            id = "gruk", name = "Gruk", title = "le Berserker",
            lore = "Gruk était forgeron avant d'être une arme. Quand sa rage monte, même ses alliés reculent. Il ne compte pas ses coups — il compte ceux qu'il n'a pas encore portés.",
            maxHp = 150, atk = 22, skillName = "Rage", skillMultiplier = 3.2, price = 2500, colorHex = "#C0392B", icon = "🪓",
        ),
        CharacterDef(
            id = "ignis", name = "Ignis", title = "le Dernier Dragon",
            lore = "Dernier dragon d'Æthéria, Ignis a brûlé un royaume entier pour empêcher qu'on ne le réduise en esclavage. Depuis, il brûle pour ceux qui ne peuvent plus se défendre.",
            maxHp = 300, atk = 26, skillName = "Souffle ardent", skillMultiplier = 3.5, price = 5000, colorHex = "#2C3E50", icon = "🐉", range = 3,
        ),
    )

    val ENEMIES: Map<String, CharacterDef> = mapOf(
        "slime" to CharacterDef("slime", "Slime", lore = "Gluon gélatineux des égouts de Valombre.", maxHp = 40, atk = 5, skillName = "Crachat", skillMultiplier = 1.0, price = 0, colorHex = "#5DADE2", icon = "🟢"),
        "gobelin" to CharacterDef("gobelin", "Gobelin", lore = "Voleur de poches et de vies, chassé de toutes les tavernes.", maxHp = 60, atk = 8, skillName = "Coup sournois", skillMultiplier = 1.5, price = 0, colorHex = "#58D68D", icon = "👺"),
        "squelette" to CharacterDef("squelette", "Squelette", lore = "Ancien soldat du royaume tombé, réveillé par une magie trop vieille.", maxHp = 80, atk = 11, skillName = "Fauchage", skillMultiplier = 1.6, price = 0, colorHex = "#ECF0F1", icon = "💀"),
        "orc" to CharacterDef("orc", "Orc", lore = "Chef de clan des montagnes de Grisebrume. Sa massue fait la loi.", maxHp = 120, atk = 14, skillName = "Massue", skillMultiplier = 1.7, price = 0, colorHex = "#7D6608", icon = "👹"),
        "spectre" to CharacterDef("spectre", "Spectre", lore = "Âme d'un traître, condamnée à errer sans jamais mourir tout à fait.", maxHp = 100, atk = 17, skillName = "Toucher glacial", skillMultiplier = 1.8, price = 0, colorHex = "#AF7AC5", icon = "👻"),
        "golem" to CharacterDef("golem", "Golem", lore = "Statue animée par un sortilège oublié ; personne ne sait qui l'a créé.", maxHp = 200, atk = 18, skillName = "Écrasement", skillMultiplier = 1.8, price = 0, colorHex = "#909497", icon = "🗿"),
        "dragon_noir" to CharacterDef("dragon_noir", "Dragon noir", lore = "Frère jumeau d'Ignis, consumé par la haine. Il rêve de réduire Æthéria en cendres.", maxHp = 260, atk = 24, skillName = "Souffle noir", skillMultiplier = 2.0, price = 0, colorHex = "#1C2833", icon = "🐲"),
    )

    fun characterById(id: String): CharacterDef? = CHARACTERS.find { it.id == id }
    fun enemyById(id: String): CharacterDef? = ENEMIES[id]
}

data class Mission(
    val id: String,
    val name: String,
    val enemyIds: List<String>,
    val reward: Int,
) {
    val firstClearBonus: Int get() = reward / 2
    val repeatReward: Int get() = reward / 4
}

object Missions {
    val ALL: List<Mission> = listOf(
        Mission("m1", "Prairie des slimes", listOf("slime", "slime"), 50),
        Mission("m2", "Bois des gobelins", listOf("gobelin", "slime", "slime"), 80),
        Mission("m3", "Cimetière ancien", listOf("squelette", "squelette", "gobelin"), 120),
        Mission("m4", "Pont de l'orc", listOf("orc", "gobelin", "squelette"), 180),
        Mission("m5", "Ruines hantées", listOf("spectre", "spectre", "orc"), 260),
        Mission("m6", "Antre du golem", listOf("golem", "squelette", "spectre", "orc"), 380),
        Mission("m7", "Forteresse", listOf("golem", "golem", "spectre", "orc", "squelette"), 550),
        Mission("m8", "Cœur du dragon noir", listOf("dragon_noir", "golem", "spectre", "orc", "squelette", "gobelin"), 900),
    )

    fun byId(id: String): Mission? = ALL.find { it.id == id }
}
