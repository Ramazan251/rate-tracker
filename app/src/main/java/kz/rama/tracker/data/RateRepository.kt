package kz.rama.tracker.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * [prices] — активтің рубльмен бағасы, [previous] — бір тәулік бұрынғы бағасы,
 * [errors] — жауап бермеген дереккөздер.
 */
data class Rates(
    val prices: Map<String, Double>,
    val previous: Map<String, Double>,
    val errors: List<String>,
)

private data class Quote(val now: Double, val before: Double)

class RateRepository(
    private val dao: PairDao,
    private val cbr: CbrApi = Network.cbr,
    private val coinGecko: CoinGeckoApi = Network.coinGecko,
) {
    val favorites = dao.observeAll()

    /** Екі дереккөз тәуелсіз сұралады: біреуі істемесе, екіншісінің деректері көрсетіледі. */
    suspend fun fetchRates(): Rates = coroutineScope {
        val fiat = async { attempt { fetchFiat() } }
        val crypto = async { attempt { fetchCrypto() } }
        val errors = buildList {
            if (fiat.await() == null) add("ЦБ")
            if (crypto.await() == null) add("CoinGecko")
        }
        val quotes = fiat.await().orEmpty() + crypto.await().orEmpty()
        Rates(quotes.mapValues { it.value.now }, quotes.mapValues { it.value.before }, errors)
    }

    private suspend fun fetchFiat(): Map<String, Quote> =
        cbr.daily().valute.mapValues { (_, v) ->
            Quote(v.value / v.nominal, v.previous / v.nominal)
        } + ("RUB" to Quote(1.0, 1.0))

    private suspend fun fetchCrypto(): Map<String, Quote> {
        val coins = Assets.all.filter { it.isCrypto }
        val response = coinGecko.prices(coins.joinToString(",") { it.coinId!! })
        return coins.mapNotNull { asset ->
            val coin = response[asset.coinId] ?: return@mapNotNull null
            val now = coin["rub"] ?: return@mapNotNull null
            val change = coin["rub_24h_change"] ?: 0.0
            asset.code to Quote(now, now / (1 + change / 100))
        }.toMap()
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** Таңдаулы жұптардың соңғы бағамын Room-ға жазады. */
    suspend fun saveRates(prices: Map<String, Double>) {
        val now = System.currentTimeMillis()
        dao.getAll().forEach { pair ->
            val rate = crossRate(prices, pair.base, pair.quote) ?: return@forEach
            dao.updateRate(pair.base, pair.quote, rate, now)
            if (pair.referenceRate <= 0) dao.updateReference(pair.base, pair.quote, rate, now)
        }
    }

    suspend fun add(base: String, quote: String, prices: Map<String, Double>) {
        val threshold = if (Assets.isCrypto(base) || Assets.isCrypto(quote)) 3.0 else 1.0
        dao.insert(FavoritePair(base, quote, threshold))
        saveRates(prices)
    }

    suspend fun remove(pair: FavoritePair) = dao.delete(pair.base, pair.quote)

    suspend fun setThreshold(pair: FavoritePair, threshold: Double) =
        dao.updateThreshold(pair.base, pair.quote, threshold)
}
