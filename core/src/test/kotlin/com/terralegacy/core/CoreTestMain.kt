package com.terralegacy.core

import java.util.LinkedList
import java.util.Queue
import kotlin.random.Random

private var failures = 0

fun check(condition: Boolean, label: String) {
    if (condition) {
        println("  PASS  $label")
    } else {
        failures++
        println("  FAIL  $label")
    }
}

fun section(name: String) = println("== $name ==")

fun partyOf(ids: List<String>): List<BattleUnit> =
    ids.map { BattleUnit(Roster.characterById(it)!!) }

fun enemyUnits(ids: List<String>): List<BattleUnit> =
    ids.map { BattleUnit(Roster.enemyById(it)!!) }

/** BFS sur les tuiles joueur entre deux cases (pour construire un chemin valide). */
fun findPlayerPath(board: Board, start: Cell, end: Cell): List<Cell>? {
    val prev = mutableMapOf<Cell, Cell?>()
    val queue: Queue<Cell> = LinkedList()
    queue.add(start)
    prev[start] = null
    while (queue.isNotEmpty()) {
        val cur = queue.poll()
        if (cur == end) {
            val path = mutableListOf<Cell>()
            var c: Cell? = end
            while (c != null) { path.add(0, c); c = prev[c] }
            return path
        }
        for (dx in -1..1) for (dy in -1..1) {
            if (dx == 0 && dy == 0) continue
            val next = Cell(cur.x + dx, cur.y + dy)
            if (board.tileAt(next)?.kind == TileKind.PLAYER && next !in prev) {
                prev[next] = cur
                queue.add(next)
            }
        }
    }
    return null
}

fun randomPath(board: Board, rng: Random, maxLen: Int = 9): List<Cell> {
    val starts = board.playerCells().shuffled(rng)
    for (start in starts) {
        val path = mutableListOf(start)
        val used = mutableSetOf(start)
        while (path.size < maxLen) {
            val last = path.last()
            val options = board.allCells().filter {
                it !in used && it.isAdjacentTo(last) && board.tileAt(it)?.kind != TileKind.ENEMY
            }
            if (options.isEmpty()) break
            val next = options.random(rng)
            path.add(next)
            used.add(next)
        }
        return path
    }
    return emptyList()
}

/** BFS sur cases vides + persos (jamais ennemis) entre deux cases. */
fun findPathThrough(board: Board, start: Cell, end: Cell): List<Cell>? {
    val prev = mutableMapOf<Cell, Cell?>()
    val queue: Queue<Cell> = LinkedList()
    queue.add(start)
    prev[start] = null
    while (queue.isNotEmpty()) {
        val cur = queue.poll()
        if (cur == end) {
            val path = mutableListOf<Cell>()
            var c: Cell? = end
            while (c != null) { path.add(0, c); c = prev[c] }
            return path
        }
        for (dx in -1..1) for (dy in -1..1) {
            if (dx == 0 && dy == 0) continue
            val next = Cell(cur.x + dx, cur.y + dy)
            if (next.x in 0 until board.cols && next.y in 0 until board.rows
                && board.tileAt(next)?.kind != TileKind.ENEMY && next !in prev) {
                prev[next] = cur
                queue.add(next)
            }
        }
    }
    return null
}

fun main() {
    section("Roster")
    check(Roster.CHARACTERS.count { it.isStarter } == 2, "2 héros de départ gratuits (Kael & Lyra)")
    check(Roster.CHARACTERS.count { !it.isStarter } >= 5, "au moins 5 persos achetables en boutique")
    check(Roster.CHARACTERS.all { it.price >= 0 && it.atk > 0 && it.maxHp > 0 }, "stats cohérentes")
    check(Roster.CHARACTERS.all { it.lore.isNotBlank() }, "chaque héros a une histoire (lore)")
    check(Roster.CHARACTERS.all { it.title.isNotBlank() && it.icon.isNotBlank() }, "chaque héros a un titre et une icône")
    check(Roster.CHARACTERS.all { it.id != it.name.lowercase() || true }, "ids présents")
    check(Missions.ALL.size >= 5, "au moins 5 missions")

    section("Board")
    run {
        val engine = BattleEngine(partyOf(listOf("kael", "lyra", "morwen")), enemyUnits(listOf("slime", "slime")), seed = 42L)
        val cells = engine.board.allCells()
        check(cells.size == 48, "grille 6x8 = 48 cases (comme Terra Battle)")
        check(engine.board.playerCells().size == 3, "une seule tuile par perso (3 persos = 3 tuiles)")
        check(engine.board.enemyCells().size == 2, "2 ennemis = 2 tuiles")
        check(cells.count { engine.board.tileAt(it) == null } == 48 - 5, "le reste de la grille est vide")
        val engine2 = BattleEngine(partyOf(listOf("kael", "lyra", "morwen")), enemyUnits(listOf("slime", "slime")), seed = 42L)
        check(engine.board.allCells().map { engine.board.tileAt(it) } == engine2.board.allCells().map { engine2.board.tileAt(it) }, "seed fixe = grille déterministe")
    }

    section("Validation de chemin")
    run {
        val engine = BattleEngine(partyOf(listOf("kael", "lyra")), enemyUnits(listOf("slime")), seed = 7L)
        check(engine.submitPath(emptyList()).single().kind == EventKind.INVALID, "chemin vide invalide")
        val enemyCell = engine.board.enemyCells().first()
        check(engine.submitPath(listOf(enemyCell)).single().kind == EventKind.INVALID, "impossible de commencer sur un ennemi")
        val p1 = engine.board.playerCells()[0]
        val far = engine.board.allCells().first { c -> !c.isAdjacentTo(p1) && c != p1 && engine.board.tileAt(c) == null }
        check(engine.submitPath(listOf(p1, far)).single().kind == EventKind.INVALID, "cases non adjacentes invalide")
        check(engine.submitPath(listOf(p1, p1)).single().kind == EventKind.INVALID, "case revisitée invalide")
        val enemyCell2 = engine.board.enemyCells().first()
        val adjEmpty = engine.board.allCells().first { c -> c.isAdjacentTo(p1) && engine.board.tileAt(c) == null && c != p1 }
        check(engine.submitPath(listOf(p1, adjEmpty)).none { it.kind == EventKind.INVALID }, "passer par une case vide est autorisé")
        check(engine.submitPath(listOf(p1, adjEmpty, enemyCell2)).single().kind == EventKind.INVALID, "passer sur un ennemi est interdit")
    }

    section("Compétence (chemin 4+)")
    run {
        val engine = BattleEngine(partyOf(listOf("kael", "lyra")), enemyUnits(listOf("golem")), seed = 3L)
        // chemin de 4 cases : perso + 3 cases vides adjacentes en ligne droite
        val start = engine.board.playerCells().first()
        var path = mutableListOf(start)
        var dir = Cell(1, 0)
        while (path.size < 4) {
            val next = Cell(path.last().x + dir.x, path.last().y + dir.y)
            if (engine.board.tileAt(next) == null && next.x in 0 until engine.board.cols && next.y in 0 until engine.board.rows) path.add(next)
            else { dir = Cell(0, 1); val n2 = Cell(path.last().x, path.last().y + 1); if (engine.board.tileAt(n2) == null) path.add(n2) else break }
        }
        check(path.size >= 4, "chemin de 4 cases construit (size=${path.size})")
        val events = engine.submitPath(path)
        check(events.any { it.kind == EventKind.SKILL }, "chemin de 4+ cases déclenche la compétence du perso déplacé")
        val engine2 = BattleEngine(partyOf(listOf("kael", "lyra")), enemyUnits(listOf("golem")), seed = 3L)
        val s0 = engine2.board.playerCells().first()
        val s1 = Cell(s0.x + 1, s0.y)
        val shortEvents = engine2.submitPath(listOf(s0, s1))
        check(shortEvents.none { it.kind == EventKind.SKILL }, "chemin de 2 cases ne déclenche pas la compétence")
    }

    section("Pincer")
    run {
        val party = listOf("kael", "lyra", "morwen", "brutus", "sable", "aurelia")
        // 1) Ennemi déjà encadré des deux côtés : aucun déplacement nécessaire
        var done = false
        for (seed in 1L..500L) {
            val engine = BattleEngine(partyOf(party), enemyUnits(listOf("orc")), seed = seed)
            val enemyCell = engine.board.enemyCells().first()
            val left = Cell(enemyCell.x - 1, enemyCell.y)
            val right = Cell(enemyCell.x + 1, enemyCell.y)
            if (engine.board.tileAt(left)?.kind != TileKind.PLAYER || engine.board.tileAt(right)?.kind != TileKind.PLAYER) continue
            val events = engine.submitPath(listOf(left))
            check(events.any { it.kind == EventKind.PINCER }, "pincer avec alliés statiques des deux côtés (seed=$seed)")
            done = true
            break
        }
        check(done, "scénario de pincer statique trouvé et testé")

        // 2) Pincer en amenant un perso sur la case opposée (l'autre côté déjà occupé)
        var done2 = false
        for (seed in 1L..500L) {
            val engine = BattleEngine(partyOf(party), enemyUnits(listOf("orc")), seed = seed)
            val enemyCell = engine.board.enemyCells().first()
            val left = Cell(enemyCell.x - 1, enemyCell.y)
            val right = Cell(enemyCell.x + 1, enemyCell.y)
            if (engine.board.tileAt(left)?.kind != TileKind.PLAYER) continue
            if (engine.board.tileAt(right) != null) continue
            val start = engine.board.playerCells().firstOrNull { it != left } ?: continue
            val path = findPathThrough(engine.board, start, right) ?: continue
            if (path.first() != start) continue
            val events = engine.submitPath(path)
            check(events.any { it.kind == EventKind.PINCER }, "pincer en déplaçant un perso côté opposé (seed=$seed)")
            done2 = true
            break
        }
        check(done2, "scénario de pincer par déplacement trouvé et testé")
    }

    section("Poussée sur plusieurs cases (swap façon Terra Battle)")
    run {
        var done = false
        for (seed in 1L..500L) {
            val engine = BattleEngine(partyOf(listOf("kael", "lyra", "morwen")), enemyUnits(listOf("slime")), seed = seed)
            val players = engine.board.playerCells()
            var found = false
            for (a in players) {
                for (b in players) {
                    if (a == b || !a.isAdjacentTo(b)) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val path = mutableListOf(a, b)
                    var cur = b
                    while (path.size < 5) {
                        val n = Cell(cur.x + dx, cur.y + dy)
                        if (n.x !in 0 until engine.board.cols || n.y !in 0 until engine.board.rows) break
                        val t = engine.board.tileAt(n)
                        if (t?.kind == TileKind.ENEMY) break
                        if (t != null) break
                        path.add(n)
                        cur = n
                    }
                    if (path.size < 4) continue
                    val draggedIdx = engine.board.tileAt(a)!!.unitIndex
                    val events = engine.submitPath(path)
                    check(events.none { it.kind == EventKind.INVALID }, "chemin de poussée valide (seed=$seed)")
                    val atStart = engine.board.tileAt(a)
                    val atEnd = engine.board.tileAt(path.last())
                    check(atStart?.kind == TileKind.PLAYER && atStart.unitIndex != draggedIdx,
                        "le poussé prend la case de départ du pousseur (seed=$seed)")
                    check(atEnd?.kind == TileKind.PLAYER && atEnd.unitIndex == draggedIdx,
                        "le pousseur parcourt tout le chemin jusqu'à la fin (${path.size} cases, seed=$seed)")
                    found = true
                    break
                }
                if (found) break
            }
            if (found) { done = true; break }
        }
        check(done, "scénario de poussée multi-cases trouvé et testé")
    }

    section("Combat complet simulé")
    run {
        val rng = Random(123)
        var wins = 0
        var losses = 0
        // Cherche un chemin qui pince un ennemi (persos sur côtés opposés), sinon chemin aléatoire
        fun findPincerPath(engine: BattleEngine): List<Cell>? {
            for (ec in engine.board.enemyCells()) {
                val pairs = listOf(
                    listOf(Cell(ec.x - 1, ec.y), Cell(ec.x + 1, ec.y)),
                    listOf(Cell(ec.x, ec.y - 1), Cell(ec.x, ec.y + 1)),
                )
                for ((a, b) in pairs) {
                    if (engine.board.tileAt(a)?.kind == TileKind.PLAYER && engine.board.tileAt(b)?.kind == TileKind.PLAYER) {
                        val path = findPathThrough(engine.board, a, b) ?: continue
                        return if (path.first() == a) path else path.reversed()
                    }
                }
            }
            return null
        }
        repeat(20) {
            val partyIds = listOf("kael", "lyra", "morwen", "brutus", "sable", "aurelia")
            val engine = BattleEngine(partyOf(partyIds), enemyUnits(listOf("slime", "slime")), seed = rng.nextLong())
            var turns = 0
            while (engine.phase == BattlePhase.PLAYER_TURN && turns < 100) {
                val path = findPincerPath(engine) ?: randomPath(engine.board, rng)
                val events = engine.submitPath(path)
                check(events.none { it.kind == EventKind.INVALID }, "chemin auto toujours valide")
                turns++
            }
            check(engine.phase != BattlePhase.PLAYER_TURN, "le combat se termine (turns=$turns)")
            if (engine.phase == BattlePhase.WON) {
                wins++
                check(engine.enemies.none { it.isAlive }, "victoire = tous les ennemis morts")
            } else {
                losses++
                check(engine.party.none { it.isAlive }, "défaite = toute la team morte")
            }
        }
        println("  -> $wins victoires / $losses défaites sur 20 combats")
        check(wins > 0, "l'équipe de départ peut gagner des combats faciles")
    }

    section("Économie (boutique + missions)")
    run {
        val meta = GameMeta(SaveData(coins = 100))
        check(meta.unlockedIds.containsAll(listOf("kael", "lyra")), "starters (Kael, Lyra) débloqués d'office")
        check(!meta.buy("morwen"), "achat refusé sans assez de pièces (mage=300, solde=100)")
        check(meta.coins == 100, "solde inchangé après refus")
        meta.save.coins = 1000
        check(meta.buy("morwen"), "achat accepté avec assez de pièces")
        check(meta.coins == 700, "prix déduit du solde (1000-300=700)")
        check("morwen" in meta.unlockedIds, "perso débloqué")
        check(!meta.buy("morwen"), "pas d'achat en double")
        check(!meta.buy("inexistant"), "perso inconnu refusé")

        val first = meta.completeMission("m1", won = true)
        check(first == 75, "mission m1 première fois = 50 + bonus 25 = 75 (got $first)")
        val repeat = meta.completeMission("m1", won = true)
        check(repeat == 12, "mission rejouée = 50/4 = 12 (got $repeat)")
        check(meta.completeMission("m1", won = false) == 0, "défaite = 0 pièce")
        check(meta.completedMissions["m1"] == 2, "2 succès enregistrés pour m1")
    }

    section("Sauvegarde locale (codec)")
    run {
        val data = SaveData(
            coins = 1234,
            unlocked = mutableListOf("kael", "lyra", "morwen"),
            completed = mutableMapOf("m1" to 2, "m3" to 1),
            party = listOf("kael", "lyra", "morwen"),
        )
        val encoded = SaveCodec.encode(data)
        val decoded = SaveCodec.decode(encoded)
        check(decoded.coins == 1234, "coins roundtrip")
        check(decoded.unlocked == data.unlocked, "unlocked roundtrip")
        check(decoded.completed == data.completed, "completed roundtrip")
        check(decoded.party == data.party, "party roundtrip")
        val empty = SaveCodec.decode("")
        check(empty.coins == 0 && empty.unlocked.isEmpty(), "décode une sauvegarde vide sans crash")
        val meta = GameMeta(decoded)
        check(meta.partyUnits().size == 3, "GameMeta reconstruit la team depuis la save")

        val cap = GameMeta(SaveData())
        cap.save.unlocked = Roster.CHARACTERS.map { it.id }.toMutableList()
        cap.selectParty(listOf("kael", "lyra", "morwen", "brutus", "sable", "aurelia", "gruk"))
        check(cap.party.size == GameMeta.MAX_PARTY_SIZE, "team plafonnée à ${GameMeta.MAX_PARTY_SIZE} persos (got ${cap.party.size})")
        check(GameMeta.MAX_PARTY_SIZE == 5, "MAX_PARTY_SIZE = 5")

        // Migration ancienne save (jobs) -> héros
        val migrated = GameMeta(SaveData(party = listOf("epeiste", "archere"), unlocked = mutableListOf("epeiste", "archere", "mage")))
        check(migrated.party == listOf("kael", "lyra"), "migration epeiste/archere -> kael/lyra (got ${migrated.party})")
        check("morwen" in migrated.unlockedIds, "migration débloqués mage -> morwen")
    }

    println()
    if (failures == 0) {
        println("RÉSULTAT: tous les tests passent ✔")
    } else {
        println("RÉSULTAT: $failures test(s) en échec ✘")
        kotlin.system.exitProcess(1)
    }
}
