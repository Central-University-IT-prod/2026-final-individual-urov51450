package com.example.lean.data.local.prefs

import android.content.Context

class FavoritesStore(context: Context) {
    private val prefs = context.getSharedPreferences("credit_favorites", Context.MODE_PRIVATE)

    fun get(): Set<String> = prefs.getStringSet(KEY, emptySet()) ?: emptySet()

    fun toggle(typeName: String): Set<String> {
        val current = get().toMutableSet()
        if (current.contains(typeName)) current.remove(typeName) else current.add(typeName)
        prefs.edit().putStringSet(KEY, current).apply()
        return current
    }

    companion object {
        private const val KEY = "favorites"
    }
}
