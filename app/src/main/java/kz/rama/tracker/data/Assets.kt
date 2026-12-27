package kz.rama.tracker.data

/** coinId бар болса — криптоактив (CoinGecko), жоқ болса — валюта (ЦБ). */
data class Asset(val code: String, val title: String, val coinId: String? = null) {
    val isCrypto get() = coinId != null
}

object Assets {
    val all = listOf(
        Asset("USD", "АҚШ доллары"),
        Asset("EUR", "Еуро"),
        Asset("KZT", "Қазақстан теңгесі"),
        Asset("RUB", "Ресей рублі"),
        Asset("CNY", "Қытай юані"),
        Asset("GBP", "Фунт стерлинг"),
        Asset("TRY", "Түрік лирасы"),
        Asset("BTC", "Bitcoin", "bitcoin"),
        Asset("ETH", "Ethereum", "ethereum"),
        Asset("USDT", "Tether", "tether"),
        Asset("SOL", "Solana", "solana"),
        Asset("BNB", "BNB", "binancecoin"),
        Asset("TON", "Toncoin", "the-open-network"),
    )

    fun isCrypto(code: String) = all.any { it.code == code && it.isCrypto }
}
