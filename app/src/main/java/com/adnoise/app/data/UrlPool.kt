package com.adnoise.app.data

import android.content.Context
import org.json.JSONObject
import kotlin.random.Random

/**
 * Bundled + user-extensible noise-target URL pool, loaded from `assets/urls.json`
 * ({category: [url, ...]}). Category selection is equal-weighted across all
 * categories regardless of size (see wayfinder #17) — a real user doesn't browse
 * government sites ~28% of the time just because that category has the most URLs.
 */
class UrlPool(context: Context) {

    private val categories: Map<String, List<String>> by lazy {
        val raw = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        val json = JSONObject(raw)
        json.keys().asSequence().associateWith { key ->
            val array = json.getJSONArray(key)
            List(array.length()) { i -> array.getString(i) }
        }
    }

    fun categoryNames(): List<String> = categories.keys.toList()

    fun pickCategory(random: Random = Random.Default): String {
        val names = categoryNames()
        return names[random.nextInt(names.size)]
    }

    fun pickUrls(category: String, count: Int, random: Random = Random.Default): List<String> {
        val pool = categories[category].orEmpty()
        if (pool.isEmpty()) return emptyList()
        return List(count) { pool[random.nextInt(pool.size)] }
    }

    private companion object {
        const val ASSET_NAME = "urls.json"
    }
}
