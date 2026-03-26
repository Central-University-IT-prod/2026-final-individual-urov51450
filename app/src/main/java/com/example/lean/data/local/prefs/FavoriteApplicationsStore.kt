package com.example.lean.data.local.prefs

import android.content.Context

class FavoriteApplicationsStore(context: Context) {
    private val prefs = context.getSharedPreferences("favorite_applications", Context.MODE_PRIVATE)

    fun get(): Set<String> = prefs.getStringSet(KEY, emptySet()) ?: emptySet()

    fun toggle(appId: String): Set<String> {
        val current = get().toMutableSet()
        if (current.contains(appId)) current.remove(appId) else current.add(appId)
        prefs.edit().putStringSet(KEY, current).apply()
        return current
    }

    companion object {
        private const val KEY = "favorites"
    }
}
