package com.skyindia.flights.network

import com.skyindia.flights.model.BookingApp
import com.skyindia.flights.model.FlightOffer
import com.skyindia.flights.model.ProviderPrice
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * Generic partner REST endpoint shape used by Indian OTA/Airline partner APIs.
 * Replace baseUrl + path + auth header with your partner credentials when onboarding.
 */
interface PartnerFlightEndpoint {
    @GET("v1/flights/search")
    suspend fun search(
        @Header("X-Api-Key") apiKey: String,
        @Query("origin") origin: String,
        @Query("destination") destination: String,
        @Query("date") dateIso: String
    ): PartnerSearchResponse
}

data class PartnerSearchResponse(
    val flights: List<PartnerFlightItem> = emptyList()
)

data class PartnerFlightItem(
    val airline: String = "",
    val flightNumber: String = "",
    val departureTime: String = "",
    val arrivalTime: String = "",
    val durationMinutes: Int = 135,
    val stops: Int = 0,
    val fareInr: Int = 0,
    val offerText: String? = null,
    val bookingUrl: String? = null
)

class PartnerApiAdapter(
    override val app: BookingApp,
    private val apiBaseUrl: String,
    private val apiKey: String
) : ProviderApiAdapter {

    private val endpoint: PartnerFlightEndpoint by lazy {
        Retrofit.Builder()
            .baseUrl(apiBaseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PartnerFlightEndpoint::class.java)
    }

    override suspend fun fetchOffers(
        origin: String,
        destination: String,
        dateIso: String
    ): List<FlightOffer> {
        if (apiKey.isBlank()) return emptyList()
        val resp = endpoint.search(apiKey, origin, destination, dateIso)
        return resp.flights.mapIndexed { idx, item ->
            FlightOffer(
                id = "${app.name}-${item.flightNumber}-$idx",
                airline = item.airline,
                flightNumber = item.flightNumber,
                originCode = origin,
                destinationCode = destination,
                departureTime = item.departureTime,
                arrivalTime = item.arrivalTime,
                durationMinutes = item.durationMinutes,
                stops = item.stops,
                providerPrices = listOf(
                    ProviderPrice(
                        app = app,
                        priceInr = item.fareInr,
                        offerText = item.offerText ?: app.defaultOffer,
                        deepLinkUrl = item.bookingUrl ?: "${app.baseUrl}?from=$origin&to=$destination"
                    )
                )
            )
        }
    }
}

object PartnerApiRegistry {
    /**
     * Direct partner API adapters for Indian OTAs & airlines that expose partner/affiliate APIs.
     * Supply your partner API keys to activate live per-site quotes.
     */
    val adapters: List<ProviderApiAdapter> = listOf(
        PartnerApiAdapter(BookingApp.MAKEMYTRIP, "https://affiliate-api.makemytrip.com/", ""),
        PartnerApiAdapter(BookingApp.IXIGO, "https://api.ixigo.com/", ""),
        PartnerApiAdapter(BookingApp.CLEARTRIP, "https://api.cleartrip.com/", ""),
        PartnerApiAdapter(BookingApp.EASEMYTRIP, "https://api.easemytrip.com/", ""),
        PartnerApiAdapter(BookingApp.YATRA, "https://api.yatra.com/", ""),
        PartnerApiAdapter(BookingApp.IRCTC_AIR, "https://api.air.irctc.co.in/", ""),
        PartnerApiAdapter(BookingApp.INDIGO, "https://api.goindigo.in/", ""),
        PartnerApiAdapter(BookingApp.AIR_INDIA, "https://api.airindia.com/", "")
    )

    suspend fun fetchAllPartnerOffers(
        origin: String,
        destination: String,
        dateIso: String
    ): List<FlightOffer> = coroutineScope {
        adapters.map { adapter ->
            async {
                runCatching { adapter.fetchOffers(origin, destination, dateIso) }
                    .getOrDefault(emptyList())
            }
        }.awaitAll().flatten()
    }
}
