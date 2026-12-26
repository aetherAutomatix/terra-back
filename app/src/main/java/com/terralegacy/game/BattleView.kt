package com.terralegacy.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.terralegacy.core.BattleEngine
import com.terralegacy.core.BattleUnit
import com.terralegacy.core.Cell
import com.terralegacy.core.TileKind

/** Vue de la grille 6×8 (comme Terra Battle) : on glisse un perso de case en case avec le doigt. */
class BattleView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    var engine: BattleEngine? = null
        set(value) {
            field = value
            cancelDrag()
            invalidate()
        }

    /**
     * Déplacement libre façon Terra Battle : le perso dragué suit le doigt case par case,
     * on peut repasser plusieurs fois sur la même case, et chaque case alliée croisée
     * swap immédiatement ses coordonnées avec le perso dragué. Les ennemis bloquent.
     */
    var draggedIndex: Int? = null
        private set
    var draggedCell: Cell? = null
        private set
    val visitedCells = mutableSetOf<Cell>()
    var stepCount = 0
        private set
    var onMoveSubmitted: ((draggedIndex: Int, visitedCells: Set<Cell>, stepCount: Int) -> Unit)? = null
    var onDebugLog: ((String) -> Unit)? = null

    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 56f
    }
    private val orderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.YELLOW
        textAlign = Paint.Align.CENTER
        textSize = 26f
        setFakeBoldText(true)
    }
    private val hpBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val hpPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val zonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E74C3C")
        alpha = 90
    }
    private val zoneBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E74C3C")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val portraits = mutableMapOf<String, android.graphics.Bitmap?>()

    // Timer de mouvement façon Terra Battle : 2 s de drag par tour, validation auto à 0
    private var moveDeadlineMs = 0L
    private var moveTimer: Runnable? = null

    private fun cancelDrag() {
        draggedIndex = null
        draggedCell = null
        visitedCells.clear()
        stepCount = 0
    }

    private fun submitCurrentMove() {
        val d = draggedIndex ?: return
        val cells = visitedCells.toSet()
        val steps = stepCount
        onDebugLog?.invoke("✔ Validation du déplacement : perso #$d, $steps pas, ${cells.size} cases visitées : ${cells.joinToString(" ") { "(${it.x},${it.y})" }}")
        cancelDrag()
        invalidate()
        onMoveSubmitted?.invoke(d, cells, steps)
    }

    private fun portraitOf(id: String): android.graphics.Bitmap? {
        if (id !in portraits) {
            val pkg = context.packageName
            var resId = resources.getIdentifier("hero_$id", "drawable", pkg)
            if (resId == 0) resId = resources.getIdentifier("enemy_$id", "drawable", pkg)
            portraits[id] = if (resId != 0) {
                android.graphics.BitmapFactory.decodeResource(resources, resId)
            } else null
        }
        return portraits[id]
    }

    private fun metrics(): Triple<Float, Float, Float> {
        val e = engine ?: return Triple(0f, 0f, 0f)
        val size = minOf(width / e.board.cols, height / e.board.rows).toFloat()
        val offsetX = (width - size * e.board.cols) / 2f
        val offsetY = (height - size * e.board.rows) / 2f
        return Triple(size, offsetX, offsetY)
    }

    private fun cellSize(): Float = metrics().first

    private fun cellAt(px: Float, py: Float): Cell? {
        val e = engine ?: return null
        val (size, offX, offY) = metrics()
        if (size <= 0f) return null
        val x = ((px - offX) / size).toInt()
        val y = ((py - offY) / size).toInt()
        return if (x in 0 until e.board.cols && y in 0 until e.board.rows) Cell(x, y) else null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val e = engine ?: return
        val (size, offX, offY) = metrics()
        if (size <= 0f) return

        // Pendant le drag, le plateau est déjà muté en direct (swaps case par case) :
        // chaque tuile est donc dessinée à sa vraie position courante.
        for (cell in e.board.allCells()) {
            val tile = e.board.tileAt(cell)
            val left = offX + cell.x * size
            val top = offY + cell.y * size
            if (tile == null) {
                // case vide : fond sombre pour bien voir la grille
                tilePaint.color = Color.parseColor("#1E1E24")
                canvas.drawRoundRect(RectF(left + 3, top + 3, left + size - 3, top + size - 3), 14f, 14f, tilePaint)
                continue
            }
            val unit: BattleUnit = if (tile.kind == TileKind.PLAYER) e.party[tile.unitIndex] else e.enemies[tile.unitIndex]

            tilePaint.color = Color.parseColor(unit.def.colorHex)
            canvas.drawRoundRect(RectF(left + 3, top + 3, left + size - 3, top + size - 3), 14f, 14f, tilePaint)

            borderPaint.color = if (tile.kind == TileKind.ENEMY) Color.parseColor("#E74C3C") else Color.WHITE
            canvas.drawRoundRect(RectF(left + 3, top + 3, left + size - 3, top + size - 3), 14f, 14f, borderPaint)

            val portrait = portraitOf(unit.def.id)
            if (portrait != null) {
                val pad = size * 0.10f
                canvas.drawBitmap(portrait, null, RectF(left + pad, top + pad, left + size - pad, top + size - pad - size * 0.12f), bitmapPaint)
            } else {
                canvas.drawText(unit.def.icon, left + size / 2, top + size / 2 + 20, iconPaint)
            }

            // Barre de PV sous chaque tuile
            val barH = size * 0.09f
            val barY = top + size - barH - 4
            canvas.drawRect(left + 6, barY, left + size - 6, barY + barH, hpBgPaint)
            hpPaint.color = if (unit.isAlive) Color.parseColor("#2ECC71") else Color.GRAY
            val ratio = unit.hp.toFloat() / unit.def.maxHp.toFloat()
            canvas.drawRect(left + 6, barY, left + 6 + (size - 12) * ratio, barY + barH, hpPaint)
        }

        // Zones d'attaque du perso déplacé (selon sa portée) surlignées en rouge
        val dragIdx = draggedIndex
        val dragCell = draggedCell
        if (dragIdx != null && dragCell != null) {
            val range = e.party[dragIdx].def.range
            val end = dragCell
            for (cell in e.board.enemyCells()) {
                val dist = maxOf(kotlin.math.abs(cell.x - end.x), kotlin.math.abs(cell.y - end.y))
                if (dist <= range) {
                    val left = offX + cell.x * size
                    val top = offY + cell.y * size
                    canvas.drawRoundRect(RectF(left + 3, top + 3, left + size - 3, top + size - 3), 14f, 14f, zonePaint)
                    canvas.drawRoundRect(RectF(left + 3, top + 3, left + size - 3, top + size - 3), 14f, 14f, zoneBorderPaint)
                }
            }
        }

        // Compte à rebours du mouvement (4 s, comme le Timer Gauge de Terra Battle),
        // affiché dans le coin supérieur droit de la vue
        if (draggedIndex != null) {
            val remaining = ((moveDeadlineMs - android.os.SystemClock.uptimeMillis()) / 1000f).coerceAtLeast(0f)
            canvas.drawText("${"%.1f".format(remaining)}s", offX + e.board.cols * size - 100, offY + 40, orderPaint)
        }

        // Pas de ligne de chemin ni de numéros pendant le drag (comme Terra Battle :
        // le perso suit le doigt, aucun tracé affiché)
    }

    /**
     * Avance le perso dragué d'une case vers [target] (drag rapide = rattrapage fluide,
     * plusieurs cases par événement MOVE). On peut revisiter les cases, mais jamais
     * entrer sur un ennemi. Si la case visée contient un allié, les deux swappent.
     */
    private fun stepDragToward(target: Cell) {
        val e = engine ?: return
        var guard = 0
        while (draggedCell != null && draggedCell != target && guard++ < 64) {
            val cur = draggedCell!!
            val inBounds = { c: Cell -> c.x in 0 until e.board.cols && c.y in 0 until e.board.rows }
            val passable = { c: Cell -> inBounds(c) && e.board.tileAt(c)?.kind != TileKind.ENEMY }
            var next = Cell(cur.x + Integer.signum(target.x - cur.x), cur.y + Integer.signum(target.y - cur.y))
            if (!passable(next)) {
                next = listOf(
                    Cell(cur.x + Integer.signum(target.x - cur.x), cur.y),
                    Cell(cur.x, cur.y + Integer.signum(target.y - cur.y)),
                ).firstOrNull { passable(it) } ?: run {
                    onDebugLog?.invoke("⛔ MOVE vers (${target.x},${target.y}) bloqué (ennemi) — perso reste en (${cur.x},${cur.y})")
                    return
                }
            }
            val occupant = e.board.tileAt(next)
            if (occupant != null && occupant.kind == TileKind.PLAYER) {
                val ally = e.party[occupant.unitIndex]
                onDebugLog?.invoke("🔄 SWAP perso #${draggedIndex} (${cur.x},${cur.y}) ↔ ${ally.def.name} (${next.x},${next.y})")
            } else {
                onDebugLog?.invoke("➡️ perso #${draggedIndex} : (${cur.x},${cur.y}) → (${next.x},${next.y})")
            }
            e.board.swap(cur, next)
            draggedCell = next
            visitedCells.add(next)
            stepCount++
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val e = engine ?: return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                cancelDrag()
                val cell = cellAt(event.x, event.y)
                val tile = cell?.let { e.board.tileAt(it) }
                if (cell != null && tile?.kind == TileKind.PLAYER) {
                    draggedIndex = tile.unitIndex
                    draggedCell = cell
                    visitedCells.add(cell)
                    stepCount = 0
                    onDebugLog?.invoke("👆 DOWN sur ${e.party[tile.unitIndex].def.name} en (${cell.x},${cell.y}) — début du drag")
                    // Début du compte à rebours de mouvement (4 s, comme le Timer Gauge de Terra Battle)
                    moveDeadlineMs = android.os.SystemClock.uptimeMillis() + 4000L
                    moveTimer?.let { removeCallbacks(it) }
                    moveTimer = Runnable { submitCurrentMove() }
                    postDelayed(moveTimer, 4000L)
                    invalidate()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val cell = cellAt(event.x, event.y)
                if (draggedCell != null && cell != null && cell != draggedCell) {
                    stepDragToward(cell)
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                moveTimer?.let { removeCallbacks(it) }
                moveTimer = null
                submitCurrentMove()
            }
        }
        return true
    }
}
