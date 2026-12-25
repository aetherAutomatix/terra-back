package com.terralegacy.game

import android.content.Context
import com.terralegacy.core.GameMeta

/** Point d'accès unique à la méta-progression, persistée localement. */
object GameRepo {
    lateinit var meta: GameMeta
        private set

    fun init(context: Context) {
        if (!::meta.isInitialized) {
            meta = GameMeta(SaveManager.load(context.applicationContext))
        }
    }

    fun persist(context: Context) {
        if (::meta.isInitialized) {
            SaveManager.save(context.applicationContext, meta.save)
        }
    }
}
