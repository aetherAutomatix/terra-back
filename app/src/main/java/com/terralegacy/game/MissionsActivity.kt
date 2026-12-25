package com.terralegacy.game

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.terralegacy.core.GameMeta
import com.terralegacy.core.Missions

class MissionsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GameRepo.init(this)
        setContentView(R.layout.activity_list)

        findViewById<TextView>(R.id.listTitle).text = "Missions"
        findViewById<TextView>(R.id.listSubtitle).text = "Gagnez des pièces en combat !"
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        val container = findViewById<LinearLayout>(R.id.listContainer)
        for (mission in Missions.ALL) {
            val times = GameRepo.meta.completedMissions[mission.id] ?: 0
            val row = TextView(this).apply {
                text = "${mission.name} — ennemis: ${mission.enemyIds.size} — récompense: ${mission.reward} (+${mission.firstClearBonus} 1ʳᵉ fois)" +
                    if (times > 0) " — réussie $times fois" else ""
                textSize = 16f
                setPadding(0, 16, 0, 16)
            }
            val fight = Button(this).apply {
                text = "Combattre"
                setOnClickListener {
                    if (GameRepo.meta.party.size < GameMeta.MIN_PARTY_SIZE) {
                        row.setTextColor(Color.RED)
                        return@setOnClickListener
                    }
                    val intent = Intent(this@MissionsActivity, BattleActivity::class.java)
                    intent.putExtra(BattleActivity.EXTRA_MISSION_ID, mission.id)
                    startActivity(intent)
                }
            }
            container.addView(row)
            container.addView(fight)
        }
    }
}
