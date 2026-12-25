package com.terralegacy.core

class GameMeta(var save: SaveData = SaveData()) {
    companion object {
        const val MAX_PARTY_SIZE = 5
        const val MIN_PARTY_SIZE = 2
    }

    var coins: Int
        get() = save.coins
        private set(value) { save.coins = value }

    val unlockedIds: Set<String> get() = save.unlocked.toSet()
    val completedMissions: Map<String, Int> get() = save.completed.toMap()
    var party: List<String>
        get() = save.party
        set(value) {
            save.party = value.filter { unlockedIds.contains(it) }.distinct().take(MAX_PARTY_SIZE)
        }

    init {
        // Migration des anciennes saves (jobs -> héros)
        val legacyIds = mapOf(
            "epeiste" to "kael", "archere" to "lyra", "mage" to "morwen",
            "chevalier" to "brutus", "voleur" to "sable", "paladin" to "aurelia",
            "berserker" to "gruk", "dragon" to "ignis",
        )
        fun migrate(id: String): String = legacyIds[id] ?: id
        save.unlocked = save.unlocked.map { migrate(it) }.toMutableList()
        save.party = save.party.map { migrate(it) }
            .filter { Roster.characterById(it) != null }

        val starters = Roster.CHARACTERS.filter { it.isStarter }.map { it.id }
        save.unlocked = (save.unlocked + starters).toMutableList()
        if (save.party.size < MIN_PARTY_SIZE) {
            save.party = (starters + save.party).distinct().take(MAX_PARTY_SIZE)
        } else {
            save.party = save.party.take(MAX_PARTY_SIZE)
        }
    }

    fun partyUnits(): List<BattleUnit> =
        save.party.mapNotNull { Roster.characterById(it) }.map { BattleUnit(it) }

    fun canBuy(def: CharacterDef): Boolean = def.price <= coins && def.id !in unlockedIds

    fun buy(characterId: String): Boolean {
        val def = Roster.characterById(characterId) ?: return false
        if (def.id in unlockedIds || def.price > coins) return false
        coins -= def.price
        save.unlocked = (save.unlocked + def.id).toMutableList()
        return true
    }

    /**
     * Enregistre le résultat d'une mission. Retourne les pièces gagnées
     * (récompense + bonus premier succès, ou récompense réduite en cas de redo).
     */
    fun completeMission(missionId: String, won: Boolean): Int {
        if (!won) return 0
        val mission = Missions.byId(missionId) ?: return 0
        val firstClear = missionId !in save.completed
        val earned = if (firstClear) mission.reward + mission.firstClearBonus else mission.repeatReward
        coins += earned
        save.completed = save.completed.toMutableMap().apply { this[missionId] = (this[missionId] ?: 0) + 1 }
        return earned
    }

    fun selectParty(ids: List<String>) {
        party = ids
    }
}
