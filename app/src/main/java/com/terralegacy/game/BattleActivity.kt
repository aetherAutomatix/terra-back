package com.terralegacy.game

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.widget.TextView
import com.terralegacy.core.BattleEngine
import com.terralegacy.core.BattleUnit
import com.terralegacy.core.EventKind
import com.terralegacy.core.Missions
import com.terralegacy.core.Roster

class BattleActivity : Activity() {

    companion object {
        const val EXTRA_MISSION_ID = "mission_id"
    }

    private lateinit var engine: BattleEngine
    private lateinit var view: BattleView
    private lateinit var logView: TextView
    private lateinit var missionId: String
    private val logLines = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GameRepo.init(this)
        setContentView(R.layout.activity_battle)

        missionId = intent.getStringExtra(EXTRA_MISSION_ID) ?: "m1"
        val mission = Missions.byId(missionId)!!
        val party = GameRepo.meta.partyUnits()
        val enemies = mission.enemyIds.map { BattleUnit(Roster.enemyById(it)!!) }
        engine = BattleEngine(party, enemies)

        findViewById<TextView>(R.id.battleTitle).text = "${mission.name} — Tour 1"
        view = findViewById(R.id.battleView)
        logView = findViewById(R.id.battleLog)
        view.engine = engine
        view.onPathSubmitted = { submit(it) }
        appendLog("Début du combat — glisse un perso avec le doigt !")
        refreshPartyStatus()
        showHelp()
    }

    private fun showHelp() {
        AlertDialog.Builder(this)
            .setTitle("Comment jouer ?")
            .setMessage(
                "• Glisse un de TES persos (bord blanc) : il suit ton doigt, sans tracé de chemin.\n" +
                "• Tu peux passer par les cases vides et tes autres persos (ils swappent), jamais par les ennemis (bord rouge).\n" +
                "• Seul le PINCER inflige des dégâts : encadre un ennemi entre 2 de tes persos sur côtés opposés.\n" +
                "• Les persos du chemin alignés avec un pincer enchaînent à 66% de leur ATK.\n" +
                "• Les cases ROUGES sont à portée d'attaque du perso déplacé (selon sa portée).\n" +
                "• Vous avez 4 secondes de drag par tour : le mouvement se valide automatiquement à la fin du chrono.\n" +
                "• Chemin de 4+ cases = compétence du perso déplacé !\n" +
                "• Relâche pour valider, puis les ennemis jouent."
            )
            .setPositiveButton("C'est parti !", null)
            .show()
    }

    private fun submit(path: List<com.terralegacy.core.Cell>) {
        val events = engine.submitPath(path)
        for (event in events) {
            if (event.kind == EventKind.INVALID) appendLog("⚠ ${event.message}")
            else appendLog(event.message)
        }
        refreshPartyStatus()
        view.engine = engine
        if (engine.phase != com.terralegacy.core.BattlePhase.PLAYER_TURN) {
            val won = engine.phase == com.terralegacy.core.BattlePhase.WON
            val earned = GameRepo.meta.completeMission(missionId, won)
            GameRepo.persist(this)
            AlertDialog.Builder(this)
                .setTitle(if (won) "Victoire !" else "Défaite...")
                .setMessage(if (won) "Vous gagnez $earned pièces." else "Aucune pièce gagnée. Recommencez !")
                .setPositiveButton("OK") { _, _ -> finish() }
                .setCancelable(false)
                .show()
        }
    }

    private fun refreshPartyStatus() {
        findViewById<TextView>(R.id.partyStatus).text =
            "Équipe : " + engine.party.joinToString("  ") { "${it.def.icon}${it.def.name} ${it.hp}/${it.def.maxHp}" } +
            "\nEnnemis : " + engine.enemies.joinToString("  ") { "${it.def.icon}${it.def.name} ${it.hp}/${it.def.maxHp}" } +
            "\nTour ${engine.turnCount}"
        findViewById<TextView>(R.id.battleTitle).text = "${Missions.byId(missionId)?.name} — Tour ${engine.turnCount}"
    }

    private fun appendLog(line: String) {
        logLines.add(line)
        if (logLines.size > 60) logLines.removeAt(0)
        logView.text = logLines.joinToString("\n")
    }
}
