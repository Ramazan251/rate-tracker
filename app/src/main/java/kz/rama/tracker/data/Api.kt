package kz.rama.tracker.data

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class CbrResponse(@SerializedName("Valute") val valute: Map<String, CbrValute>)

data class CbrValute(
    @SerializedName("Nominal") val nominal: Int,
    @SerializedName("Value") val value: Double,
    @SerializedName("Previous") val previous: Double,
)

/** Ресей Орталық банкінің күнделікті бағамдары (JSON). */
interface CbrApi {
    @GET("daily_json.js")
    suspend fun daily(): CbrResponse
}

interface CoinGeckoApi {
    @GET("api/v3/simple/price")
    suspend fun prices(
        @Query("ids") ids: String,
        @Query("vs_currencies") vs: String = "rub",
        @Query("include_24hr_change") change: Boolean = true,
    ): Map<String, Map<String, Double?>>
}

object Network {
    private fun retrofit(baseUrl: String) = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val cbr: CbrApi by lazy { retrofit("https://www.cbr-xml-daily.ru/").create(CbrApi::class.java) }
    val coinGecko: CoinGeckoApi by lazy {
        retrofit("https://api.coingecko.com/").create(CoinGeckoApi::class.java)
    }
}
