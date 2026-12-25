package com.terralegacy.game

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GameRepo.init(this)
        // Au lancement : choix de l'équipe avant le menu
        if (savedInstanceState == null) {
            startActivity(Intent(this, PartyActivity::class.java))
        }
        setContentView(R.layout.activity_main)
        findViewById<TextView>(R.id.version).text =
            "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

        findViewById<Button>(R.id.btnMissions).setOnClickListener {
            startActivity(Intent(this, MissionsActivity::class.java))
        }
        findViewById<Button>(R.id.btnShop).setOnClickListener {
            startActivity(Intent(this, ShopActivity::class.java))
        }
        findViewById<Button>(R.id.btnParty).setOnClickListener {
            startActivity(Intent(this, PartyActivity::class.java))
        }
        findViewById<Button>(R.id.btnBestiary).setOnClickListener {
            startActivity(Intent(this, BestiaryActivity::class.java))
        }
        findViewById<Button>(R.id.btnUpdate).setOnClickListener {
            UpdateChecker.check(this, manual = true)
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<TextView>(R.id.coins).text = "Pièces : ${GameRepo.meta.coins}"
        UpdateChecker.check(this)
    }
}
