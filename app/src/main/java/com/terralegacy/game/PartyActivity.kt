package com.terralegacy.game

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.terralegacy.core.GameMeta
import com.terralegacy.core.Roster

class PartyActivity : Activity() {
    private val selected = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GameRepo.init(this)
        setContentView(R.layout.activity_list)

        findViewById<TextView>(R.id.listTitle).text = "Choisis ton équipe (max ${GameMeta.MAX_PARTY_SIZE})"
        findViewById<Button>(R.id.btnBack).apply {
            text = "Jouer ▶"
            setOnClickListener {
                if (selected.size < GameMeta.MIN_PARTY_SIZE) {
                    Toast.makeText(this@PartyActivity, "Il faut au moins ${GameMeta.MIN_PARTY_SIZE} héros !", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                GameRepo.meta.selectParty(selected.toList())
                GameRepo.persist(this@PartyActivity)
                finish()
            }
        }
        selected.addAll(GameRepo.meta.party)
        renderList()
    }

    private fun portrait(id: String): Int =
        resources.getIdentifier("hero_$id", "drawable", packageName)

    private fun renderList() {
        findViewById<TextView>(R.id.listSubtitle).text =
            "Sélection : ${selected.size}/${GameMeta.MAX_PARTY_SIZE} — touchez un héros pour l'ajouter/retirer"
        val container = findViewById<LinearLayout>(R.id.listContainer)
        container.removeAllViews()
        for (def in Roster.CHARACTERS) {
            if (def.id !in GameRepo.meta.unlockedIds) continue
            val inParty = def.id in selected
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 10, 0, 10)
            }
            row.addView(ImageView(this).apply {
                setImageResource(portrait(def.id))
                layoutParams = LinearLayout.LayoutParams(96, 96).apply { setMargins(0, 0, 16, 0) }
            })
            val label = Button(this).apply {
                text = "${if (inParty) "✔ " else ""}${def.icon} ${def.name} ${def.title} — PV ${def.maxHp} / ATK ${def.atk}"
                setOnClickListener {
                    if (inParty) selected.remove(def.id)
                    else if (selected.size < GameMeta.MAX_PARTY_SIZE) selected.add(def.id)
                    else Toast.makeText(this@PartyActivity, "Équipe pleine (${GameMeta.MAX_PARTY_SIZE} max)", Toast.LENGTH_SHORT).show()
                    renderList()
                }
                setOnLongClickListener {
                    AlertDialog.Builder(this@PartyActivity)
                        .setTitle("${def.icon} ${def.name} ${def.title}")
                        .setMessage(def.lore)
                        .setPositiveButton("Fermer", null)
                        .show()
                    true
                }
            }
            row.addView(label)
            container.addView(row)
        }
        if (selected.size < GameMeta.MIN_PARTY_SIZE) {
            container.addView(TextView(this).apply {
                text = "⚠ Il faut au moins ${GameMeta.MIN_PARTY_SIZE} héros dans l'équipe"
                setTextColor(android.graphics.Color.RED)
            })
        }
    }
}
