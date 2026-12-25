package com.terralegacy.core

import java.util.Random

/**
 * Moteur de combat façon Terra Battle :
 * - grille 6×8, un perso = une tuile, le reste est vide ;
 * - le joueur glisse un perso : le chemin traverse cases vides et persos amis
 *   (ils swappent), jamais les ennemis ;
 * - chaque perso présent sur le chemin attaque une fois ;
 * - si le chemin fait 4+ cases, le perso déplacé déclenche sa compétence ;
 * - un ennemi encadré sur deux côtés opposés par des persos du chemin subit un PINCER.
 */
class BattleEngine(
    val party: List<BattleUnit>,
    val enemies: List<BattleUnit>,
    seed: Long = System.nanoTime(),
) {
    private val random = Random(seed)
    val board = Board()
    var phase: BattlePhase = BattlePhase.PLAYER_TURN
        private set
    var turnCount: Int = 1
        private set

    init {
        board.fill(party.size, enemies.size, random)
    }

    private fun orthogonalNeighbors(cell: Cell): List<Cell> = listOf(
        Cell(cell.x + 1, cell.y), Cell(cell.x - 1, cell.y),
        Cell(cell.x, cell.y + 1), Cell(cell.x, cell.y - 1),
    ).filter { it.x in 0 until board.cols && it.y in 0 until board.rows }

    fun submitPath(path: List<Cell>): List<BattleEvent> {
        if (phase != BattlePhase.PLAYER_TURN) return listOf(BattleEvent(EventKind.INVALID, message = "Ce n'est pas votre tour"))
        val invalid = validatePath(path)
        if (invalid != null) return listOf(BattleEvent(EventKind.INVALID, message = invalid))

        val events = mutableListOf<BattleEvent>()
        val pathCells = path.toSet()
        val pathUnits = path.mapNotNull { board.tileAt(it) }
            .filter { it.kind == TileKind.PLAYER }
            .map { it.unitIndex }
            .distinct()
        val draggedIndex = board.tileAt(path.first())!!.unitIndex

        // Déplacement effectif (drag & drop) : le perso déplacé arrive à la fin
        // du chemin, les autres tuiles du chemin glissent d'une case en arrière.
        for (i in 1 until path.size) {
            board.swap(path[i - 1], path[i])
        }

        // Cible : ennemi le plus entouré par le chemin, sinon le premier vivant
        val aliveEnemyCells = board.enemyCells().filter { enemies[board.tileAt(it)!!.unitIndex].isAlive }
        val targetCell = aliveEnemyCells.maxByOrNull { cell ->
            orthogonalNeighbors(cell).count { it in pathCells }
        } ?: aliveEnemyCells.firstOrNull()

        // Chaque perso du chemin attaque une fois
        for (unitIndex in pathUnits) {
            val unit = party[unitIndex]
            if (!unit.isAlive || targetCell == null) continue
            val target = enemies[board.tileAt(targetCell)!!.unitIndex]
            if (!target.isAlive) continue
            val isPincer = isPincered(targetCell, pathCells)
            val amount = (unit.def.atk * if (isPincer) 1.5 else 1.0).toInt()
            target.damage(amount)
            events += BattleEvent(
                if (isPincer) EventKind.PINCER else EventKind.ATTACK, amount,
                "${unit.def.name} attaque ${target.def.name} (-$amount PV${if (isPincer) ", PINCER !" else ""})",
            )
            if (!target.isAlive) events += BattleEvent(EventKind.DEATH, message = "${target.def.name} est vaincu !")
        }

        // Compétence du perso déplacé si le chemin est long (4+ cases)
        if (path.size >= 4 && targetCell != null) {
            val dragged = party[draggedIndex]
            val target = enemies[board.tileAt(targetCell)!!.unitIndex]
            if (dragged.isAlive && target.isAlive) {
                val skillAmount = (dragged.def.atk * dragged.def.skillMultiplier).toInt()
                target.damage(skillAmount)
                events += BattleEvent(EventKind.SKILL, skillAmount, "${dragged.def.name} déclenche ${dragged.def.skillName} (-$skillAmount PV)")
                if (!target.isAlive) events += BattleEvent(EventKind.DEATH, message = "${target.def.name} est vaincu !")
            }
        }

        updatePhase(events)
        if (phase == BattlePhase.PLAYER_TURN) {
            enemyTurn(events)
            updatePhase(events)
            if (phase == BattlePhase.PLAYER_TURN) turnCount++
        }
        return events
    }

    private fun validatePath(path: List<Cell>): String? {
        if (path.isEmpty()) return "Chemin vide"
        if (board.tileAt(path.first())?.kind != TileKind.PLAYER) return "Commencez sur un de vos persos (bord blanc)"
        val seen = mutableSetOf<Cell>()
        for (cell in path) {
            if (cell.x !in 0 until board.cols || cell.y !in 0 until board.rows) return "Case hors grille"
            val tile = board.tileAt(cell)
            if (tile != null && tile.kind == TileKind.ENEMY) return "Impossible de passer sur un ennemi (bord rouge)"
            if (!seen.add(cell)) return "Case déjà visitée"
        }
        for (i in 1 until path.size) {
            if (!path[i].isAdjacentTo(path[i - 1])) return "Les cases doivent être adjacentes"
        }
        return null
    }

    /** Pincer : l'ennemi a des persos du chemin sur deux côtés opposés. */
    private fun isPincered(enemyCell: Cell, pathCells: Set<Cell>): Boolean {
        val right = Cell(enemyCell.x + 1, enemyCell.y) in pathCells
        val left = Cell(enemyCell.x - 1, enemyCell.y) in pathCells
        val up = Cell(enemyCell.x, enemyCell.y - 1) in pathCells
        val down = Cell(enemyCell.x, enemyCell.y + 1) in pathCells
        return (left && right) || (up && down)
    }

    private fun enemyTurn(events: MutableList<BattleEvent>) {
        for (enemy in enemies) {
            if (!enemy.isAlive) continue
            val targets = party.filter { it.isAlive }
            if (targets.isEmpty()) break
            val target = targets[random.nextInt(targets.size)]
            val variance = 0.8 + random.nextDouble() * 0.4
            val amount = (enemy.def.atk * variance).toInt().coerceAtLeast(1)
            target.damage(amount)
            events += BattleEvent(EventKind.ENEMY_ATTACK, amount, "${enemy.def.name} attaque ${target.def.name} (-$amount PV)")
            if (!target.isAlive) {
                events += BattleEvent(EventKind.DEATH, message = "${target.def.name} est tombé au combat !")
            }
        }
    }

    private fun updatePhase(events: MutableList<BattleEvent>) {
        phase = when {
            enemies.none { it.isAlive } -> BattlePhase.WON
            party.none { it.isAlive } -> BattlePhase.LOST
            else -> BattlePhase.PLAYER_TURN
        }
        if (phase == BattlePhase.WON) events += BattleEvent(EventKind.VICTORY, message = "Victoire !")
        if (phase == BattlePhase.LOST) events += BattleEvent(EventKind.DEFEAT, message = "Défaite...")
    }
}
