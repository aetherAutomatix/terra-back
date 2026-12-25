package com.terralegacy.core

import java.util.Random

/**
 * Grille 6×8 façon Terra Battle : chaque perso du joueur et chaque ennemi
 * n'occupe qu'UNE tuile, le reste de la grille est vide (null).
 */
class Board(val cols: Int = 6, val rows: Int = 8) {
    private val tiles: Array<Array<Tile?>> = Array(cols) { arrayOfNulls(rows) }

    fun tileAt(cell: Cell): Tile? =
        if (cell.x in 0 until cols && cell.y in 0 until rows) tiles[cell.x][cell.y] else null

    fun allCells(): List<Cell> =
        (0 until cols).flatMap { x -> (0 until rows).map { y -> Cell(x, y) } }

    fun playerCells(): List<Cell> =
        allCells().filter { tileAt(it)?.kind == TileKind.PLAYER }

    fun enemyCells(): List<Cell> =
        allCells().filter { tileAt(it)?.kind == TileKind.ENEMY }

    /** Place une tuile par perso et par ennemi, le reste reste vide. */
    fun fill(partySize: Int, enemyCount: Int, random: Random) {
        val cells = allCells().shuffled(random)
        var cursor = 0
        repeat(enemyCount) {
            val c = cells[cursor++]
            tiles[c.x][c.y] = Tile(TileKind.ENEMY, it)
        }
        repeat(partySize) {
            val c = cells[cursor++]
            tiles[c.x][c.y] = Tile(TileKind.PLAYER, it)
        }
    }
}
