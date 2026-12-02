package com.skyindia.flights.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.skyindia.flights.data.FlightRepository
import com.skyindia.flights.model.Airport
import com.skyindia.flights.model.FlightOffer
import com.skyindia.flights.model.ProviderPrice
import com.skyindia.flights.model.SortOption
import java.text.NumberFormat
import java.util.Locale

private val PrimaryBlue = Color(0xFF0B57D0)
private val BestGreen = Color(0xFF0D7A3E)
private val BestGreenBg = Color(0xFFE6F4EA)
private val SurfaceBg = Color(0xFFF5F7FB)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkyIndiaApp(vm: FlightViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current

    Scaffold(
        containerColor = SurfaceBg,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FlightTakeoff,
                            contentDescription = null,
                            tint = PrimaryBlue
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "SkyIndia",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (state.isLiveData) "Live API Fares" else "Estimated Fares (Demo)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.isLiveData) BestGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SearchCard(
                    state = state,
                    onSelectOrigin = vm::setOrigin,
                    onSelectDestination = vm::setDestination,
                    onSwap = vm::swapAirports,
                    onSelectDateMillis = vm::setDateMillis,
                    onChangePassengers = vm::setPassengers
                )
            }

            item {
                PopularRoutesRow(onSelectRoute = vm::selectRoute)
            }

            item {
                SortAndFilterRow(
                    sortOption = state.sortOption,
                    nonStopOnly = state.nonStopOnly,
                    onSelectSort = vm::setSortOption,
                    onToggleNonStop = vm::toggleNonStopOnly
                )
            }

            items(state.displayedFlights, key = { it.id }) { flight ->
                FlightCompareCard(
                    flight = flight,
                    expanded = state.expandedFlightId == flight.id,
                    onToggleExpand = { vm.toggleExpanded(flight.id) },
                    onBookClick = { provider ->
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(provider.deepLinkUrl))
                        context.startActivity(intent)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchCard(
    state: FlightUiState,
    onSelectOrigin: (Airport) -> Unit,
    onSelectDestination: (Airport) -> Unit,
    onSwap: () -> Unit,
    onSelectDateMillis: (Long) -> Unit,
    onChangePassengers: (Int) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onSelectDateMillis)
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AirportPicker(
                    label = "FROM",
                    selected = state.origin,
                    onSelect = onSelectOrigin,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onSwap,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(CircleShape)
                        .background(SurfaceBg)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap airports", tint = PrimaryBlue)
                }

                AirportPicker(
                    label = "TO",
                    selected = state.destination,
                    onSelect = onSelectDestination,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceBg,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Select Date",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.selectedDate,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceBg,
                    modifier = Modifier.clickable {
                        val next = if (state.passengers >= 6) 1 else state.passengers + 1
                        onChangePassengers(next)
                    }
                ) {
                    Text(
                        text = "${state.passengers} Pax",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun AirportPicker(
    label: String,
    selected: Airport,
    onSelect: (Airport) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceBg)
                .clickable { showDialog = true }
                .padding(12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = selected.code,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = selected.city,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }

    if (showDialog) {
        var query by remember { mutableStateOf("") }
        val pool = remember { FlightRepository.allAirports.ifEmpty { FlightRepository.majorIndianAirports } }
        val filtered = remember(query, pool) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) {
                pool.take(80)
            } else {
                pool.filter {
                    it.code.lowercase().contains(q) ||
                        it.city.lowercase().contains(q) ||
                        it.country.lowercase().contains(q) ||
                        it.name.lowercase().contains(q)
                }.take(80)
            }
        }

        Dialog(onDismissRequest = { showDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Select $label Airport (${pool.size} worldwide)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search code, city, or country...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filtered, key = { it.code }) { airport ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(airport)
                                        showDialog = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "${airport.code} — ${airport.city}, ${airport.country}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = airport.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            HorizontalDivider(color = Color(0xFFF0F2F5))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopularRoutesRow(onSelectRoute: (String, String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlightRepository.popularRoutes.forEach { (from, to) ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                modifier = Modifier
                    .border(1.dp, Color(0xFFE0E5EC), RoundedCornerShape(20.dp))
                    .clickable { onSelectRoute(from, to) }
            ) {
                Text(
                    text = "$from → $to",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SortAndFilterRow(
    sortOption: SortOption,
    nonStopOnly: Boolean,
    onSelectSort: (SortOption) -> Unit,
    onToggleNonStop: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SortOption.entries.forEach { option ->
            FilterChip(
                selected = sortOption == option,
                onClick = { onSelectSort(option) },
                label = { Text(option.label) }
            )
        }
        FilterChip(
            selected = nonStopOnly,
            onClick = onToggleNonStop,
            label = { Text("Non-stop only") }
        )
    }
}

@Composable
private fun FlightCompareCard(
    flight: FlightOffer,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onBookClick: (ProviderPrice) -> Unit
) {
    val lowest = flight.lowestPrice

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${flight.airline} • ${flight.flightNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = flight.departureTimeAmPm,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "  — ${flight.formattedDuration} —  ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = flight.arrivalTimeAmPm,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (flight.stops == 0) "Non-stop" else "${flight.stops} Stop",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (flight.stops == 0) BestGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        color = BestGreenBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Best on ${lowest.app.displayName}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = BestGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatInr(lowest.priceInr),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = BestGreen
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Toggle prices"
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = Color(0xFFEDF0F5))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Compare across Indian apps",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))

                    flight.providerPrices.forEachIndexed { idx, provider ->
                        ProviderPriceRow(
                            provider = provider,
                            isLowest = idx == 0,
                            onClick = { onBookClick(provider) }
                        )
                        if (idx < flight.providerPrices.lastIndex) {
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderPriceRow(
    provider: ProviderPrice,
    isLowest: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isLowest) BestGreenBg.copy(alpha = 0.6f) else SurfaceBg)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(provider.app.accentHex))
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = provider.app.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (provider.offerText != null) {
                    Text(
                        text = provider.offerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatInr(provider.priceInr),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isLowest) BestGreen else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.OpenInNew,
                contentDescription = "Book on ${provider.app.displayName}",
                modifier = Modifier.size(16.dp),
                tint = PrimaryBlue
            )
        }
    }
}

private fun formatInr(amount: Int): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = 0
    return formatter.format(amount)
}
