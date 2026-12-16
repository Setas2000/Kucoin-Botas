package lt.adaptive.kucoinbot

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class MarketQuote(
    val alias: String,
    val contractSymbol: String,
    val last: Double,
    val bid: Double,
    val ask: Double,
    val change24h: Double
)

class KucoinRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    // BTC is displayed as BTCUSDT in the app; KuCoin's linear contract is XBTUSDTM.
    private val aliases = linkedMapOf(
        "BTCUSDT" to "XBTUSDTM",
        "ETHUSDT" to "ETHUSDTM",
        "SOLUSDT" to "SOLUSDTM",
        "XRPUSDT" to "XRPUSDTM",
        "ADAUSDT" to "ADAUSDTM",
        "DOGEUSDT" to "DOGEUSDTM"
    )

    suspend fun getQuotes(): List<MarketQuote> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api-futures.kucoin.com/api/v1/allTickers")
            .get().build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("KuCoin HTTP ${response.code}")
            val body = response.body?.string() ?: error("Tuščias KuCoin atsakymas")
            val root = JSONObject(body)
            if (root.optString("code") != "200000") error(root.optString("msg", "KuCoin API klaida"))
            val arr = root.optJSONArray("data") ?: error("Nėra ticker duomenų")
            val bySymbol = mutableMapOf<String, JSONObject>()
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                bySymbol[item.optString("symbol")] = item
            }
            aliases.mapNotNull { (alias, contract) ->
                val item = bySymbol[contract] ?: return@mapNotNull null
                val last = item.optString("price").toDoubleOrNull() ?: return@mapNotNull null
                val bid = item.optString("bestBidPrice").toDoubleOrNull() ?: last
                val ask = item.optString("bestAskPrice").toDoubleOrNull() ?: last
                MarketQuote(alias, contract, last, bid, ask, 0.0)
            }
        }
    }
}
