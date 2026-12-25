package com.terralegacy.core

data class Cell(val x: Int, val y: Int) {
    fun isAdjacentTo(other: Cell): Boolean {
        val dx = kotlin.math.abs(x - other.x)
        val dy = kotlin.math.abs(y - other.y)
        return dx <= 1 && dy <= 1 && (dx + dy) > 0
    }
}

data class CharacterDef(
    val id: String,
    val name: String,
    val title: String = "",
    val lore: String = "",
    val maxHp: Int,
    val atk: Int,
    val skillName: String,
    val skillMultiplier: Double,
    val price: Int,
    val colorHex: String,
    val icon: String = "🙂",
    val range: Int = 1,
) {
    val isStarter: Boolean get() = price == 0
}

class BattleUnit(val def: CharacterDef) {
    var hp: Int = def.maxHp
    val isAlive: Boolean get() = hp > 0
    fun damage(amount: Int) {
        hp = (hp - amount).coerceAtLeast(0)
    }
}

enum class TileKind { PLAYER, ENEMY }

data class Tile(val kind: TileKind, val unitIndex: Int)

enum class BattlePhase { PLAYER_TURN, WON, LOST }

enum class EventKind { ATTACK, SKILL, PINCER, ENEMY_ATTACK, DEATH, INVALID, VICTORY, DEFEAT }

data class BattleEvent(
    val kind: EventKind,
    val amount: Int = 0,
    val message: String = "",
)
