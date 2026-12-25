package com.terralegacy.core

/**
 * Sauvegarde 100 % locale (aucun serveur). Sérialisée dans un format texte
 * simple persistant côté Android via SharedPreferences.
 */
data class SaveData(
    var coins: Int = 0,
    var unlocked: MutableList<String> = mutableListOf(),
    var completed: MutableMap<String, Int> = mutableMapOf(),
    var party: List<String> = emptyList(),
)

object SaveCodec {
    fun encode(data: SaveData): String {
        val unlocked = data.unlocked.joinToString(",")
        val completed = data.completed.entries.joinToString(",") { "${it.key}:${it.value}" }
        val party = data.party.joinToString(",")
        return listOf(data.coins.toString(), unlocked, completed, party).joinToString("|")
    }

    fun decode(raw: String): SaveData {
        val parts = raw.split("|")
        val coins = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val unlocked = parts.getOrNull(1)?.split(",")?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
        val completed = mutableMapOf<String, Int>()
        parts.getOrNull(2)?.split(",")?.filter { it.isNotBlank() }?.forEach { entry ->
            val kv = entry.split(":")
            if (kv.size == 2) completed[kv[0]] = kv[1].toIntOrNull() ?: 0
        }
        val party = parts.getOrNull(3)?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        return SaveData(coins, unlocked, completed, party)
    }
}
