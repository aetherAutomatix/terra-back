package com.terralegacy.game

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.terralegacy.core.Roster

class ShopActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GameRepo.init(this)
        setContentView(R.layout.activity_list)

        findViewById<TextView>(R.id.listTitle).text = "Boutique des héros"
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        renderList()
    }

    private fun portrait(id: String): Int =
        resources.getIdentifier("hero_$id", "drawable", packageName)

    private fun renderList() {
        findViewById<TextView>(R.id.listSubtitle).text =
            "Pièces : ${GameRepo.meta.coins} — déblocage définitif, pas de gacha. Touchez un héros pour lire son histoire."
        val container = findViewById<LinearLayout>(R.id.listContainer)
        container.removeAllViews()
        for (def in Roster.CHARACTERS) {
            val owned = def.id in GameRepo.meta.unlockedIds

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 14, 0, 14)
            }
            val img = ImageView(this).apply {
                setImageResource(portrait(def.id))
                layoutParams = LinearLayout.LayoutParams(120, 120).apply { setMargins(0, 0, 20, 0) }
                setOnClickListener { showLore(def) }
            }
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            texts.addView(TextView(this).apply {
                text = "${def.icon} ${def.name} ${def.title}"
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            texts.addView(TextView(this).apply {
                text = "PV ${def.maxHp} · ATK ${def.atk} · ${def.skillName} (x${def.skillMultiplier})"
                textSize = 14f
            })
            texts.addView(TextView(this).apply {
                text = def.lore
                textSize = 12f
                setTextColor(Color.parseColor("#9AA5B8"))
                maxLines = 3
            })
            row.addView(img)
            row.addView(texts)
            row.setOnClickListener { showLore(def) }

            val buy = Button(this).apply {
                text = if (owned) "Recruté ✔" else "Recruter (${def.price} pièces)"
                isEnabled = !owned
                setOnClickListener {
                    if (GameRepo.meta.buy(def.id)) {
                        GameRepo.persist(this@ShopActivity)
                        Toast.makeText(this@ShopActivity, "${def.name} rejoint l'équipe !", Toast.LENGTH_SHORT).show()
                        renderList()
                    } else {
                        Toast.makeText(this@ShopActivity, "Pas assez de pièces", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            container.addView(row)
            container.addView(buy)
        }
    }

    private fun showLore(def: com.terralegacy.core.CharacterDef) {
        AlertDialog.Builder(this)
            .setTitle("${def.icon} ${def.name} ${def.title}")
            .setMessage(def.lore + "\n\nPV ${def.maxHp} · ATK ${def.atk} · Compétence : ${def.skillName} (x${def.skillMultiplier})")
            .setPositiveButton("Fermer", null)
            .show()
    }
}
