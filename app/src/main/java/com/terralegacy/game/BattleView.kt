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
    private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 12f
        strokeCap = Paint.Cap.ROUND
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

    private var animating = false
    private var animPath: List<Cell> = emptyList()
    private var animIndex = 0
    private var animUnitId: String? = null

    /**
     * Anime le déplacement du perso le long du chemin pendant 2 secondes
     * (drag & drop), puis déclenche le resolución du combat via [onDone].
     */
    fun animatePath(cells: List<Cell>, onDone: () -> Unit) {
        if (cells.isEmpty()) {
            onDone()
            return
        }
        animating = true
        animPath = cells
        animIndex = 0
        val startTile = engine?.board?.tileAt(cells.first())
        animUnitId = if (startTile?.kind == TileKind.PLAYER) engine!!.party[startTile.unitIndex].def.id else null
        invalidate()
        val stepMs = 2000L / cells.size.coerceAtLeast(1)
        fun step() {
            animIndex++
            if (animIndex >= cells.size) {
                animating = false
                animPath = emptyList()
                animUnitId = null
                invalidate()
                onDone()
            } else {
                invalidate()
                postDelayed({ step() }, stepMs)
            }
        }
        postDelayed({ step() }, stepMs)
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

        // Fantôme du perso en cours de déplacement (animation 2 s)
        if (animating && animUnitId != null && animPath.isNotEmpty()) {
            val cell = animPath[animIndex.coerceAtMost(animPath.size - 1)]
            val bmp = portraitOf(animUnitId!!)
            if (bmp != null) {
                val pad = size * 0.10f
                canvas.drawBitmap(
                    bmp, null,
                    RectF(offX + cell.x * size + pad, offY + cell.y * size + pad,
                        offX + (cell.x + 1) * size - pad, offY + (cell.y + 1) * size - pad - size * 0.12f),
                    bitmapPaint,
                )
            }
        }

        // Chemin tracé : ligne blanche + numéros d'ordre
        for (i in 1 until path.size) {
            val a = path[i - 1]
            val b = path[i]
            canvas.drawLine(
                offX + a.x * size + size / 2, offY + a.y * size + size / 2,
                offX + b.x * size + size / 2, offY + b.y * size + size / 2, pathPaint,
            )
        }
        for ((i, cell) in path.withIndex()) {
            canvas.drawText("${i + 1}", offX + cell.x * size + size - 16, offY + cell.y * size + 24, orderPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (animating) return true // 2 s de mouvement : on bloque les entrées pendant l'animation
        val e = engine ?: return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                path.clear()
                val cell = cellAt(event.x, event.y)
                if (cell != null && e.board.tileAt(cell)?.kind == TileKind.PLAYER) {
                    path.add(cell)
                    invalidate()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val cell = cellAt(event.x, event.y)
                if (cell != null && cell != path.lastOrNull() && cell !in path) {
                    val last = path.lastOrNull()
                    val tile = e.board.tileAt(cell)
                    if (last != null && cell.isAdjacentTo(last) && tile?.kind != TileKind.ENEMY) {
                        path.add(cell)
                        invalidate()
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (path.isNotEmpty()) {
                    onPathSubmitted?.invoke(path.toList())
                    path.clear()
                    invalidate()
                }
            }
        }
        return true
    }
}
