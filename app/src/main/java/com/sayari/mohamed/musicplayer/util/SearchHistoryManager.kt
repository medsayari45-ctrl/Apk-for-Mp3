package com.sayari.mohamed.musicplayer.util

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchHistoryManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs =
        context.getSharedPreferences("search_history", Context.MODE_PRIVATE)
    private val key = "queries"
    private val maxItems = 10

    fun add(query: String) {
        if (query.isBlank() || query.length < 2) return
        val list = getAll().toMutableList()
        list.remove(query); list.add(0, query)
        val trimmed = list.take(maxItems)
        prefs.edit().putString(key, trimmed.joinToString("\u0001")).apply()
    }

    fun getAll(): List<String> {
        val raw = prefs.getString(key, "") ?: ""
        if (raw.isEmpty()) return emptyList()
        return raw.split("\u0001").filter { it.isNotBlank() }
    }

    fun clear() { prefs.edit().remove(key).apply() }

    fun remove(query: String) {
        val list = getAll().toMutableList()
        list.remove(query)
        prefs.edit().putString(key, list.joinToString("\u0001")).apply()
    }
}
