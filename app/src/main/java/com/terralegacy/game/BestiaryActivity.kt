package com.terralegacy.game

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.terralegacy.core.Roster

class BestiaryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GameRepo.init(this)
        setContentView(R.layout.activity_list)

        findViewById<TextView>(R.id.listTitle).text = "📖 Bestiaire"
        findViewById<TextView>(R.id.listSubtitle).text =
            "${Roster.ENEMIES.size} créatures répertoriées dans les terres de Valombre"
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        val container = findViewById<LinearLayout>(R.id.listContainer)
        for (def in Roster.ENEMIES.values) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 14, 0, 14)
            }
            val resId = resources.getIdentifier("enemy_${def.id}", "drawable", packageName)
            row.addView(ImageView(this).apply {
                if (resId != 0) setImageResource(resId)
                layoutParams = LinearLayout.LayoutParams(110, 110).apply { setMargins(0, 0, 18, 0) }
            })
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            texts.addView(TextView(this).apply {
                text = "${def.icon} ${def.name}"
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            texts.addView(TextView(this).apply {
                text = "PV ${def.maxHp} · ATK ${def.atk} · ${def.skillName} (x${def.skillMultiplier})"
                textSize = 13f
                setTextColor(Color.parseColor("#9AA5B8"))
            })
            texts.addView(TextView(this).apply {
                text = def.lore
                textSize = 12f
                setTextColor(Color.parseColor("#9AA5B8"))
                maxLines = 3
            })
            row.addView(texts)
            container.addView(row)
        }
    }
}
