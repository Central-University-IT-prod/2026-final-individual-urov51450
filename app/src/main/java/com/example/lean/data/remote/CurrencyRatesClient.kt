package com.example.lean.data.remote

import android.os.Handler
import android.os.Looper
import com.example.lean.BuildConfig
import com.example.lean.domain.model.Currency
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class CurrencyRatesClient {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    // Кэшируем курс, чтобы не дергать API на каждое изменение поля.
    private val cache: MutableMap<Currency, Pair<Double, Long>> = mutableMapOf()
    // TTL 30 минут — компромисс между актуальностью и нагрузкой на сеть.
    private val ttlMs = 30 * 60 * 1000L

    fun getRateToRub(currency: Currency, callback: (Double?) -> Unit) {
        if (currency == Currency.RUB) {
            callback(1.0)
            return
        }
        val cached = cache[currency]
        if (cached != null && System.currentTimeMillis() - cached.second < ttlMs) {
            callback(cached.first)
            return
        }
        executor.execute {
            val rate = runCatching { requestRate(currency) }.getOrNull()
            if (rate != null) {
                cache[currency] = rate to System.currentTimeMillis()
            }
            mainHandler.post { callback(rate) }
        }
    }

    private fun requestRate(currency: Currency): Double? {
        val url = URL("https://api.unirateapi.com/api/convert?api_key=${BuildConfig.UNIRATE_API_KEY}&from=${currency.code}&to=${Currency.RUB.code}&amount=1&format=json")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 8000
        conn.readTimeout = 8000

        val response = conn.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(response)
        val direct = json.optDouble("result", -1.0)
        if (direct > 0) return direct
        val rate = json.optDouble("rate", -1.0)
        if (rate > 0) return rate
        val rates = json.optJSONObject("rates") ?: json.optJSONObject("data")
        val fallback = rates?.optDouble(Currency.RUB.code, -1.0) ?: -1.0
        return if (fallback > 0) fallback else null
    }
}
