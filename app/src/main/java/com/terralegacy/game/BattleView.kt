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

/** Vue de la grille 6×8 (comme Terra Battle) : on trace un chemin en glissant sur ses persos. */
class BattleView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    var engine: BattleEngine? = null
        set(value) {
            field = value
            path.clear()
            invalidate()
        }

    val path = mutableListOf<Cell>()
    var onPathSubmitted: ((List<Cell>) -> Unit)? = null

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

    private fun submitCurrentPath() {
        if (path.isNotEmpty()) {
            val p = path.toList()
            path.clear()
            invalidate()
            onPathSubmitted?.invoke(p)
        }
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

        // Pendant le drag : déplacement en direct (swap immédiat) — le perso déplacé
        // rendu à la dernière case du chemin, les autres tuiles du chemin glissent d'une case
        val renderPos = mutableMapOf<Cell, Cell>()
        if (path.isNotEmpty()) {
            renderPos[path.first()] = path.last()
            for (i in 1 until path.size) renderPos[path[i]] = path[i - 1]
        }

        for (cell in e.board.allCells()) {
            val tile = e.board.tileAt(cell)
            val drawCell = renderPos[cell] ?: cell
            val left = offX + drawCell.x * size
            val top = offY + drawCell.y * size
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
        if (path.isNotEmpty()) {
            val startTile = e.board.tileAt(path.first())
            if (startTile?.kind == TileKind.PLAYER) {
                val range = e.party[startTile.unitIndex].def.range
                val end = path.last()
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
        }

        // Compte à rebours du mouvement (4 s, comme le Timer Gauge de Terra Battle),
        // affiché dans le coin supérieur droit de la vue
        if (path.isNotEmpty()) {
            val remaining = ((moveDeadlineMs - android.os.SystemClock.uptimeMillis()) / 1000f).coerceAtLeast(0f)
            canvas.drawText("${"%.1f".format(remaining)}s", offX + e.board.cols * size - 100, offY + 40, orderPaint)
        }

        // Pas de ligne de chemin ni de numéros pendant le drag (comme Terra Battle :
        // le perso suit le doigt, aucun tracé affiché)
    }

    /**
     * Prolonge le chemin jusqu'à [target] en ajoutant toutes les cases intermédiaires
     * (drag rapide = tracé toujours continu et fluide), sans jamais passer sur un
     * ennemi ni revisiter une case. Les alliés traversés swappent en direct.
     */
    private fun extendPathTo(target: Cell) {
        val e = engine ?: return
        var guard = 0
        while (path.isNotEmpty() && path.last() != target && guard++ < 64) {
            val last = path.last()
            val inBounds = { c: Cell -> c.x in 0 until e.board.cols && c.y in 0 until e.board.rows }
            val free = { c: Cell -> inBounds(c) && e.board.tileAt(c)?.kind != TileKind.ENEMY && c !in path }
            var next = Cell(last.x + Integer.signum(target.x - last.x), last.y + Integer.signum(target.y - last.y))
            if (!free(next)) {
                next = listOf(
                    Cell(last.x + Integer.signum(target.x - last.x), last.y),
                    Cell(last.x, last.y + Integer.signum(target.y - last.y)),
                ).firstOrNull { free(it) } ?: return
            }
            path.add(next)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val e = engine ?: return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                path.clear()
                val cell = cellAt(event.x, event.y)
                if (cell != null && e.board.tileAt(cell)?.kind == TileKind.PLAYER) {
                    path.add(cell)
                    // Début du compte à rebours de mouvement (4 s, comme le Timer Gauge de Terra Battle)
                    moveDeadlineMs = android.os.SystemClock.uptimeMillis() + 4000L
                    moveTimer?.let { removeCallbacks(it) }
                    moveTimer = Runnable { submitCurrentPath() }
                    postDelayed(moveTimer, 4000L)
                    invalidate()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val cell = cellAt(event.x, event.y)
                if (cell != null && cell != path.lastOrNull()) {
                    if (cell in path) {
                        // drag vers l'arrière = on annule les dernières cases (comme Terra Battle)
                        while (path.last() != cell) path.removeAt(path.size - 1)
                    } else {
                        extendPathTo(cell)
                    }
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                moveTimer?.let { removeCallbacks(it) }
                moveTimer = null
                submitCurrentPath()
            }
        }
        return true
    }
}
