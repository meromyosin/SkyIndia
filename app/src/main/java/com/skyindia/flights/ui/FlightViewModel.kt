package com.skyindia.flights.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.skyindia.flights.data.FlightRepository
import com.skyindia.flights.model.Airport
import com.skyindia.flights.model.CabinClass
import com.skyindia.flights.model.FlightOffer
import com.skyindia.flights.model.SortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class FlightUiState(
    val origin: Airport = FlightRepository.majorIndianAirports[0], // DEL
    val destination: Airport = FlightRepository.majorIndianAirports[1], // BOM
    val selectedDate: String = LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
    val selectedDateIso: String = LocalDate.now().plusDays(1).toString(),
    val passengers: Int = 1,
    val cabinClass: CabinClass = CabinClass.ECONOMY,
    val sortOption: SortOption = SortOption.CHEAPEST,
    val nonStopOnly: Boolean = false,
    val flights: List<FlightOffer> = emptyList(),
    val expandedFlightId: String? = null,
    val isLiveData: Boolean = false
) {
    val displayedFlights: List<FlightOffer>
        get() {
            val filtered = if (nonStopOnly) flights.filter { it.stops == 0 } else flights
            return when (sortOption) {
                SortOption.CHEAPEST -> filtered.sortedBy { it.lowestPrice.priceInr }
                SortOption.FASTEST -> filtered.sortedBy { it.durationMinutes }
                SortOption.EARLIEST -> filtered.sortedBy { it.departureTime }
            }
        }
}

class FlightViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(FlightUiState())
    val uiState: StateFlow<FlightUiState> = _uiState.asStateFlow()

    init {
        FlightRepository.initWorldAirports(application)
        refreshFlights()
    }

    fun setOrigin(airport: Airport) {
        _uiState.update { it.copy(origin = airport) }
        refreshFlights()
    }

    fun setDestination(airport: Airport) {
        _uiState.update { it.copy(destination = airport) }
        refreshFlights()
    }

    fun swapAirports() {
        _uiState.update { it.copy(origin = it.destination, destination = it.origin) }
        refreshFlights()
    }

    fun selectRoute(originCode: String, destCode: String) {
        val pool = FlightRepository.allAirports.ifEmpty { FlightRepository.majorIndianAirports }
        val origin = pool.find { it.code == originCode } ?: return
        val dest = pool.find { it.code == destCode } ?: return
        _uiState.update { it.copy(origin = origin, destination = dest) }
        refreshFlights()
    }

    fun setDateMillis(utcMillis: Long) {
        val localDate = Instant.ofEpochMilli(utcMillis)
            .atZone(ZoneId.of("UTC"))
            .toLocalDate()
        val formatted = localDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        _uiState.update {
            it.copy(selectedDate = formatted, selectedDateIso = localDate.toString())
        }
        refreshFlights()
    }

    fun setPassengers(count: Int) {
        _uiState.update { it.copy(passengers = count.coerceIn(1, 6)) }
        refreshFlights()
    }

    fun setCabinClass(cabinClass: CabinClass) {
        _uiState.update { it.copy(cabinClass = cabinClass) }
        refreshFlights()
    }

    fun setSortOption(option: SortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun toggleNonStopOnly() {
        _uiState.update { it.copy(nonStopOnly = !it.nonStopOnly) }
    }

    fun toggleExpanded(flightId: String) {
        _uiState.update {
            it.copy(expandedFlightId = if (it.expandedFlightId == flightId) null else flightId)
        }
    }

    private fun refreshFlights() {
        val s = _uiState.value
        viewModelScope.launch {
            val (results, isLive) = FlightRepository.searchFlightsLiveOrFallback(
                origin = s.origin,
                destination = s.destination,
                dateLabel = s.selectedDate,
                passengers = s.passengers,
                cabinClass = s.cabinClass
            )
            _uiState.update {
                it.copy(
                    flights = results,
                    expandedFlightId = results.firstOrNull()?.id,
                    isLiveData = isLive
                )
            }
        }
    }
}
