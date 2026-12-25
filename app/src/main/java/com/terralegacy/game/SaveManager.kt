package com.terralegacy.game

import android.content.Context
import com.terralegacy.core.SaveCodec
import com.terralegacy.core.SaveData

/** Persistance 100 % locale via SharedPreferences — aucun serveur requis. */
object SaveManager {
    private const val PREFS = "terra_battle_local_save"
    private const val KEY_SAVE = "save"

    fun load(context: Context): SaveData {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SAVE, "") ?: ""
        return if (raw.isEmpty()) SaveData() else SaveCodec.decode(raw)
    }

    fun save(context: Context, data: SaveData) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SAVE, SaveCodec.encode(data)).apply()
    }
}
