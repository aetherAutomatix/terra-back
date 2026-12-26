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

        val draggedIndex = board.tileAt(path.first())!!.unitIndex

        // Déplacement effectif (drag & drop) : le perso déplacé arrive à la fin
        // du chemin, les autres tuiles du chemin glissent d'une case en arrière.
        for (i in 1 until path.size) {
            board.swap(path[i - 1], path[i])
        }
        return resolveTurn(draggedIndex, path.toSet(), path.size)
    }

    /**
     * Nouveau modèle de déplacement (drag libre) : le plateau a DÉJÀ été muté en direct
     * pendant le drag (swaps case par case). Ici on ne fait que valider puis résoudre le combat.
     * [visitedCells] = cases traversées par le perso déplacé (il peut y repasser plusieurs fois),
     * [stepCount] = nombre de pas effectués.
     */
    fun submitMove(draggedIndex: Int, visitedCells: Set<Cell>, stepCount: Int): List<BattleEvent> {
        if (phase != BattlePhase.PLAYER_TURN) return listOf(BattleEvent(EventKind.INVALID, message = "Ce n'est pas votre tour"))
        if (draggedIndex !in party.indices) return listOf(BattleEvent(EventKind.INVALID, message = "Perso invalide"))
        if (!party[draggedIndex].isAlive) return listOf(BattleEvent(EventKind.INVALID, message = "Ce perso est K.O."))
        return resolveTurn(draggedIndex, visitedCells, stepCount + 1)
    }

    private fun resolveTurn(draggedIndex: Int, pathCells: Set<Cell>, pathLength: Int): List<BattleEvent> {
        val events = mutableListOf<BattleEvent>()

        // Attaques : UNIQUEMENT par pince (façon Terra Battle) — un ennemi encadré sur deux
        // côtés opposés par des persos du chemin subit les dégâts des deux pinçeurs ;
        // les persos du chemin alignés avec un pincer (même ligne/colonne, sans ennemi
        // entre les deux) enchaînent à 66% de leur ATK.
        val pathPlayerCells = pathCells.filter { board.tileAt(it)?.kind == TileKind.PLAYER }
        // Pincer façon Terra Battle : peu importe que l'allié ait bougé — toute unité
        // alliée placée côté opposé de l'ennemi (après déplacement) participe au pincer.
        val allPlayerCells = board.playerCells()
        for (enemyCell in board.enemyCells()) {
            val target = enemies[board.tileAt(enemyCell)!!.unitIndex]
            if (!target.isAlive) continue
            val pincerCells = pincerOppositeCells(enemyCell, allPlayerCells)
            if (pincerCells.isEmpty()) continue
            for (pincerCell in pincerCells) {
                val unit = party[board.tileAt(pincerCell)!!.unitIndex]
                if (!unit.isAlive || !target.isAlive) continue
                val amount = unit.def.atk
                target.damage(amount)
                events += BattleEvent(EventKind.PINCER, amount, "${unit.def.name} pince ${target.def.name} (-$amount PV)")
                if (!target.isAlive) {
                    events += BattleEvent(EventKind.DEATH, message = "${target.def.name} est vaincu !")
                    break
                }
            }
            for (chainCell in pathPlayerCells) {
                if (chainCell in pincerCells || !target.isAlive) continue
                val unit = party[board.tileAt(chainCell)!!.unitIndex]
                if (!unit.isAlive) continue
                if (isAlignedWithAny(chainCell, pincerCells)) {
                    val amount = (unit.def.atk * 0.66).toInt().coerceAtLeast(1)
                    target.damage(amount)
                    events += BattleEvent(EventKind.ATTACK, amount, "${unit.def.name} enchaîne sur ${target.def.name} (-$amount PV)")
                    if (!target.isAlive) {
                        events += BattleEvent(EventKind.DEATH, message = "${target.def.name} est vaincu !")
                        break
                    }
                }
            }
        }

        // Compétence du perso déplacé si le chemin est long (4+ cases)
        if (pathLength >= 4) {
            val dragged = party[draggedIndex]
            val aliveEnemyCells = board.enemyCells().filter { enemies[board.tileAt(it)!!.unitIndex].isAlive }
            val targetCell = aliveEnemyCells.maxByOrNull { cell ->
                orthogonalNeighbors(cell).count { it in pathCells }
            } ?: aliveEnemyCells.firstOrNull()
            if (dragged.isAlive && targetCell != null) {
                val target = enemies[board.tileAt(targetCell)!!.unitIndex]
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

    /** Pincer : renvoie les cases alliées situées sur deux côtés opposés de l'ennemi. */
    private fun pincerOppositeCells(enemyCell: Cell, playerCells: List<Cell>): List<Cell> {
        val left = Cell(enemyCell.x - 1, enemyCell.y)
        val right = Cell(enemyCell.x + 1, enemyCell.y)
        val up = Cell(enemyCell.x, enemyCell.y - 1)
        val down = Cell(enemyCell.x, enemyCell.y + 1)
        if (left in playerCells && right in playerCells) return listOf(left, right)
        if (up in playerCells && down in playerCells) return listOf(up, down)
        return emptyList()
    }

    /** Chaîne : la case est alignée (ligne ou colonne) avec un pincer, sans ennemi entre les deux. */
    private fun isAlignedWithAny(cell: Cell, pincerCells: List<Cell>): Boolean {
        for (p in pincerCells) {
            if (cell.y == p.y) {
                val from = minOf(cell.x, p.x) + 1
                val to = maxOf(cell.x, p.x) - 1
                if ((from..to).none { x -> board.tileAt(Cell(x, cell.y))?.kind == TileKind.ENEMY }) return true
            }
            if (cell.x == p.x) {
                val from = minOf(cell.y, p.y) + 1
                val to = maxOf(cell.y, p.y) - 1
                if ((from..to).none { y -> board.tileAt(Cell(cell.x, y))?.kind == TileKind.ENEMY }) return true
            }
        }
        return false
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
