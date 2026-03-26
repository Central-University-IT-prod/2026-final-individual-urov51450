package com.example.lean.data.remote

import android.os.Handler
import android.os.Looper
import com.example.lean.BuildConfig
import com.example.lean.domain.model.SuggestionType
import org.json.JSONObject
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class SuggestionsClient {
    private val executor = Executors.newFixedThreadPool(2)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun fetchSuggestions(type: SuggestionType, query: String, callback: (List<SuggestionItem>) -> Unit) {
        if (BuildConfig.DADATA_TOKEN.isBlank() || query.length < 2) {
            callback(emptyList())
            return
        }
        executor.execute {
            val result = runCatching { request(type, query) }.getOrDefault(emptyList())
            mainHandler.post { callback(result) }
        }
    }

    private fun request(type: SuggestionType, query: String): List<SuggestionItem> {
        val endpoint = when (type) {
            SuggestionType.FIO -> "fio"
            SuggestionType.ADDRESS -> "address"
            SuggestionType.ORGANIZATION -> "party"
            SuggestionType.EMAIL -> "email"
            SuggestionType.PASSPORT_ISSUER,
            SuggestionType.PASSPORT_DEPT_CODE -> "fms_unit"
            SuggestionType.NONE -> return emptyList()
        }
        val url = URL("https://suggestions.dadata.ru/suggestions/api/4_1/rs/suggest/$endpoint")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Authorization", "Token ${BuildConfig.DADATA_TOKEN}")
        conn.doOutput = true
        conn.connectTimeout = 8000
        conn.readTimeout = 8000

        val payload = JSONObject().apply {
            put("query", query)
            put("count", 8)
            if (type == SuggestionType.ADDRESS) {
                put("language", "ru")
                put("division", "administrative")
            }
        }
        BufferedWriter(OutputStreamWriter(conn.outputStream)).use { writer ->
            writer.write(payload.toString())
        }

        val responseCode = conn.responseCode
        if (responseCode !in 200..299) {
            conn.errorStream?.close()
            return emptyList()
        }

        val response = conn.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(response)
        val array = json.optJSONArray("suggestions") ?: return emptyList()
        val result = mutableListOf<SuggestionItem>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val data = item.optJSONObject("data")
            val value = when (type) {
                SuggestionType.PASSPORT_ISSUER -> {
                    val code = data?.optString("code").orEmpty()
                    val name = item.optString("value")
                    if (code.isNotBlank() && name.isNotBlank()) "$code $name" else name
                }
                SuggestionType.PASSPORT_DEPT_CODE -> {
                    val code = data?.optString("code").orEmpty()
                    if (code.isNotBlank()) code else item.optString("value")
                }
                else -> item.optString("value")
            }
            if (value.isNotBlank()) {
                val postalCode = if (type == SuggestionType.ADDRESS) data?.optString("postal_code") else null
                result.add(SuggestionItem(value, postalCode))
            }
        }
        return result
    }
}
