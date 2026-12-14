package com.mtgmanager.core.network

import com.mtgmanager.core.network.dto.FrankfurterRatesDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header

class FxRatesApiClient(
    private val httpClient: HttpClient,
) {
    suspend fun fetchEurToUsdRate(): Double {
        val response: FrankfurterRatesDto = httpClient.get(NetworkConfig.FRANKFURTER_EUR_USD_URL) {
            header("User-Agent", NetworkConfig.USER_AGENT)
            header("Accept", NetworkConfig.ACCEPT_JSON)
        }.body()
        return response.rates["USD"]
            ?: error("Tasso EUR/USD non presente nella risposta Frankfurter")
    }
}
