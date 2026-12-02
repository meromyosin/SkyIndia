package com.skyindia.flights.data

import android.content.Context
import com.skyindia.flights.BuildConfig
import com.skyindia.flights.model.Airport
import com.skyindia.flights.model.BookingApp
import com.skyindia.flights.model.CabinClass
import com.skyindia.flights.model.FlightOffer
import com.skyindia.flights.model.ProviderPrice
import com.skyindia.flights.network.NetworkClient
import com.skyindia.flights.network.PartnerApiRegistry
import org.json.JSONArray
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

object FlightRepository {

    @Volatile
    var allAirports: List<Airport> = emptyList()
        private set

    fun initWorldAirports(context: Context) {
        if (allAirports.isNotEmpty()) return
        runCatching {
            val json = context.assets.open("airports.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(json)
            val list = ArrayList<Airport>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    Airport(
                        code = obj.getString("code"),
                        city = obj.getString("city"),
                        name = obj.getString("name"),
                        country = obj.getString("country"),
                        isInternational = obj.getBoolean("intl")
                    )
                )
            }
            allAirports = list
        }.onFailure {
            allAirports = majorIndianAirports
        }
    }

    val majorIndianAirports = listOf(
        Airport("DEL", "New Delhi", "Indira Gandhi International"),
        Airport("BOM", "Mumbai", "Chhatrapati Shivaji Maharaj"),
        Airport("BLR", "Bengaluru", "Kempegowda International"),
        Airport("MAA", "Chennai", "Chennai International"),
        Airport("HYD", "Hyderabad", "Rajiv Gandhi International"),
        Airport("CCU", "Kolkata", "Netaji Subhas Chandra Bose"),
        Airport("GOI", "Goa", "Dabolim / Mopa"),
        Airport("PNQ", "Pune", "Pune Airport"),
        Airport("AMD", "Ahmedabad", "Sardar Vallabhbhai Patel"),
        Airport("COK", "Kochi", "Cochin International"),
        // International hubs
        Airport("DXB", "Dubai", "Dubai International", "UAE", isInternational = true),
        Airport("SIN", "Singapore", "Changi Airport", "Singapore", isInternational = true),
        Airport("LHR", "London", "Heathrow Airport", "UK", isInternational = true),
        Airport("BKK", "Bangkok", "Suvarnabhumi Airport", "Thailand", isInternational = true),
        Airport("DOH", "Doha", "Hamad International", "Qatar", isInternational = true),
        Airport("KUL", "Kuala Lumpur", "KLIA", "Malaysia", isInternational = true),
        Airport("FRA", "Frankfurt", "Frankfurt Airport", "Germany", isInternational = true),
        Airport("JFK", "New York", "John F. Kennedy", "USA", isInternational = true),
        Airport("SYD", "Sydney", "Kingsford Smith", "Australia", isInternational = true),
        Airport("HKG", "Hong Kong", "Hong Kong International", "Hong Kong", isInternational = true)
    )

    val popularRoutes = listOf(
        "DEL" to "BOM",
        "DEL" to "DXB",
        "BOM" to "LHR",
        "BLR" to "SIN",
        "BOM" to "GOI",
        "HYD" to "BLR",
        "MAA" to "KUL"
    )

    private data class AirlineTemplate(
        val name: String,
        val code: String,
        val depTime: String,
        val arrTime: String,
        val durationMin: Int,
        val stops: Int,
        val baseFare: Int
    )

    private val templates = listOf(
        AirlineTemplate("IndiGo", "6E-2134", "06:15", "08:30", 135, 0, 4299),
        AirlineTemplate("Air India", "AI-805", "08:40", "11:05", 145, 0, 4750),
        AirlineTemplate("Akasa Air", "QP-1120", "10:20", "12:30", 130, 0, 4150),
        AirlineTemplate("IndiGo", "6E-5318", "13:45", "16:05", 140, 0, 4590),
        AirlineTemplate("Air India Express", "IX-1042", "16:10", "19:55", 225, 1, 3890),
        AirlineTemplate("SpiceJet", "SG-8709", "18:30", "20:50", 140, 0, 4399),
        AirlineTemplate("Air India", "AI-665", "21:15", "23:35", 140, 0, 4990)
    )

    suspend fun searchFlightsLiveOrFallback(
        origin: Airport,
        destination: Airport,
        dateLabel: String,
        passengers: Int,
        cabinClass: CabinClass
    ): Pair<List<FlightOffer>, Boolean> {
        val dateIso = when (dateLabel) {
            "Today" -> LocalDate.now().toString()
            "Tomorrow" -> LocalDate.now().plusDays(1).toString()
            else -> LocalDate.now().plusDays(5).toString()
        }

        // 1. Query direct partner APIs (MakeMyTrip, ixigo, Cleartrip, EaseMyTrip, Yatra, IRCTC Air, IndiGo, Air India)
        val partnerOffers = if (origin.code != destination.code) {
            PartnerApiRegistry.fetchAllPartnerOffers(origin.code, destination.code, dateIso)
        } else {
            emptyList()
        }
        if (partnerOffers.isNotEmpty()) {
            return partnerOffers to true
        }

        // 2. Fall back to Travelpayouts aggregator API if token is configured
        val token = BuildConfig.TRAVELPAYOUTS_TOKEN
        if (token.isNotBlank() && origin.code != destination.code) {
            try {
                val resp = NetworkClient.travelpayouts.getPricesForDates(
                    origin = origin.code,
                    destination = destination.code,
                    departureAt = dateIso,
                    token = token
                )
                if (resp.success && resp.data.isNotEmpty()) {
                    val liveOffers = resp.data.mapIndexed { idx, t ->
                        val base = (t.price * cabinClass.multiplier).roundToInt() * passengers
                        val prices = BookingApp.entries.mapIndexed { appIdx, app ->
                            val delta = app.priceBias + ((appIdx * 37) % 150)
                            ProviderPrice(
                                app = app,
                                priceInr = (base + delta).coerceAtLeast(1999),
                                offerText = app.defaultOffer,
                                deepLinkUrl = buildProviderSearchUrl(app, origin.code, destination.code, dateIso, passengers)
                            )
                        }.sortedBy { it.priceInr }

                        FlightOffer(
                            id = "live-${t.airline}-${t.flight_number}-$idx",
                            airline = t.airline.ifBlank { "Indian Carrier" },
                            flightNumber = t.flight_number.ifBlank { "FL-$idx" },
                            originCode = origin.code,
                            destinationCode = destination.code,
                            departureTime = t.departure_at.takeLast(8).take(5).ifBlank { "09:00" },
                            arrivalTime = "--:--",
                            durationMinutes = t.duration_to.takeIf { it > 0 } ?: 135,
                            stops = t.transfers,
                            providerPrices = prices
                        )
                    }
                    return liveOffers to true
                }
            } catch (_: Exception) {
                // Fall back to local fare engine on network/API errors
            }
        }
        return searchFlights(origin, destination, dateLabel, passengers, cabinClass) to false
    }

    fun searchFlights(
        origin: Airport,
        destination: Airport,
        dateLabel: String,
        passengers: Int,
        cabinClass: CabinClass
    ): List<FlightOffer> {
        if (origin.code == destination.code) return emptyList()

        val isIntlRoute = origin.isInternational || destination.isInternational
        val intlFareMultiplier = if (isIntlRoute) 3.4 else 1.0
        val intlDurationBonus = if (isIntlRoute) 180 else 0
        val routeSeed = abs((origin.code + destination.code + dateLabel).hashCode())

        return templates.mapIndexed { index, tpl ->
            val routeVariance = ((routeSeed + index * 137) % 900) - 300
            val basePerPax = (((tpl.baseFare + routeVariance) * intlFareMultiplier) * cabinClass.multiplier).roundToInt()
                .coerceAtLeast(if (isIntlRoute) 11999 else 2499)

            val prices = BookingApp.entries.mapIndexed { appIdx, app ->
                val appDelta = app.priceBias + ((routeSeed + appIdx * 47) % 240)
                val finalPrice = (basePerPax + appDelta) * passengers

                ProviderPrice(
                    app = app,
                    priceInr = finalPrice,
                    offerText = app.defaultOffer,
                    deepLinkUrl = buildProviderSearchUrl(app, origin.code, destination.code, dateLabel, passengers)
                )
            }.sortedBy { it.priceInr }

            FlightOffer(
                id = "${tpl.code}-$index",
                airline = tpl.name,
                flightNumber = tpl.code,
                originCode = origin.code,
                destinationCode = destination.code,
                departureTime = tpl.depTime,
                arrivalTime = tpl.arrTime,
                durationMinutes = tpl.durationMin + intlDurationBonus,
                stops = tpl.stops,
                providerPrices = prices
            )
        }
    }

    private fun buildProviderSearchUrl(
        app: BookingApp,
        origin: String,
        destination: String,
        dateStr: String,
        passengers: Int
    ): String {
        val d = dateStr.replace("-", "")
        return when (app) {
            BookingApp.MAKEMYTRIP ->
                "https://www.makemytrip.com/flight/search?itinerary=$origin-$destination-${LocalDate.now().plusDays(1)}&tripType=O&paxType=A-$passengers_C-0_I-0&intl=false&cabinClass=E"
            BookingApp.GOIBIBO ->
                "https://www.goibibo.com/flights/$origin-$destination-$d/"
            BookingApp.IXIGO ->
                "https://www.ixigo.com/search/result/flight?from=$origin&to=$destination&date=$d&adults=$passengers&children=0&infants=0&class=e"
            BookingApp.CLEARTRIP ->
                "https://www.cleartrip.com/flights/results?adults=$passengers&childs=0&infants=0&class=Economy&depart_date=${LocalDate.now().plusDays(1)}&from=$origin&to=$destination&intl=n"
            BookingApp.EASEMYTRIP ->
                "https://www.easemytrip.com/flights/$origin-$destination/"
            BookingApp.YATRA ->
                "https://flight.yatra.com/air-search-ui/dom2/trigger?type=O&viewName=normal&flexi=0&noOfSegments=1&origin=$origin&destination=$destination&ADT=$passengers&CHD=0&INF=0&class=Economy"
            else ->
                "${app.baseUrl}?from=$origin&to=$destination&adults=$passengers"
        }
    }
}
