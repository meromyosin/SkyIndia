package com.skyindia.flights.network

import com.skyindia.flights.model.BookingApp
import com.skyindia.flights.model.FlightOffer
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Travelpayouts / Aviasales Prices API (supports Indian domestic routes & OTAs).
 * Docs: https://travelpayouts.github.io/slate/
 */
interface TravelpayoutsApiService {
    @GET("aviasales/v3/prices_for_dates")
    suspend fun getPricesForDates(
        @Query("origin") origin: String,
        @Query("destination") destination: String,
        @Query("departure_at") departureAt: String,
        @Query("currency") currency: String = "inr",
        @Query("sorting") sorting: String = "price",
        @Query("direct") direct: Boolean = false,
        @Query("limit") limit: Int = 15,
        @Query("token") token: String
    ): TravelpayoutsResponse
}

data class TravelpayoutsResponse(
    val success: Boolean = false,
    val data: List<TravelpayoutsTicket> = emptyList()
)

data class TravelpayoutsTicket(
    val airline: String = "",
    val flight_number: String = "",
    val departure_at: String = "",
    val price: Int = 0,
    val transfers: Int = 0,
    val duration_to: Int = 0,
    val link: String = ""
)

/**
 * Amadeus Flight Offers Search v2 API.
 * Docs: https://developers.amadeus.com/self-service/category/flights/api-doc/flight-offers-search
 */
interface AmadeusApiService {
    @GET("v2/shopping/flight-offers")
    suspend fun searchFlightOffers(
        @Header("Authorization") bearerToken: String,
        @Query("originLocationCode") origin: String,
        @Query("destinationLocationCode") destination: String,
        @Query("departureDate") departureDate: String,
        @Query("adults") adults: Int = 1,
        @Query("currencyCode") currency: String = "INR",
        @Query("max") max: Int = 10
    ): AmadeusResponse
}

data class AmadeusResponse(
    val data: List<AmadeusOffer> = emptyList()
)

data class AmadeusOffer(
    val id: String = "",
    val price: AmadeusPrice = AmadeusPrice(),
    val itineraries: List<AmadeusItinerary> = emptyList()
)

data class AmadeusPrice(
    val total: String = "0"
)

data class AmadeusItinerary(
    val duration: String = "PT2H",
    val segments: List<AmadeusSegment> = emptyList()
)

data class AmadeusSegment(
    val carrierCode: String = "",
    val number: String = ""
)

/**
 * Extension point for individual Indian OTA / airline partner APIs
 * (e.g., MakeMyTrip Affiliate, ixigo Partner, Cleartrip, EaseMyTrip, IndiGo).
 */
interface ProviderApiAdapter {
    val app: BookingApp
    suspend fun fetchOffers(origin: String, destination: String, dateIso: String): List<FlightOffer>
}

object NetworkClient {
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    val travelpayouts: TravelpayoutsApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.travelpayouts.com/")
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TravelpayoutsApiService::class.java)
    }

    val amadeus: AmadeusApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://test.api.amadeus.com/")
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AmadeusApiService::class.java)
    }
}
