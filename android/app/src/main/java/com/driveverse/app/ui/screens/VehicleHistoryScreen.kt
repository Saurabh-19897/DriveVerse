package com.driveverse.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.driveverse.app.VehicleHistoryViewModel
import com.driveverse.app.core.domain.vehicle.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun HistoryPeriod.title(): String = when (this) {
    HistoryPeriod.AllTime -> "All time"
    is HistoryPeriod.Range -> "$start through $end"
}

@Composable
fun VehicleHistoryScreen(
    vehicleId: String, vm: VehicleHistoryViewModel,
    openRecord: (HistoryKind, String) -> Unit,
) {
    val state by vm.state.collectAsState()
    DisposableEffect(vehicleId) { vm.open(vehicleId); onDispose { vm.close(vehicleId) } }
    val current = state?.takeIf { it.vehicleId == vehicleId }
    when (val access = current?.access) {
        null, VehicleHistoryAccess.Loading -> Column(Modifier.padding(20.dp)) {
            CircularProgressIndicator()
            Text("Loading vehicle history")
        }
        VehicleHistoryAccess.Unavailable -> Column(Modifier.padding(20.dp)) {
            Text("Vehicle unavailable", style = MaterialTheme.typography.titleLarge)
            Text("Sign in to the account that owns this vehicle.")
        }
        VehicleHistoryAccess.Error -> Column(Modifier.padding(20.dp)) {
            Text("Vehicle history could not be loaded.")
            OutlinedButton(onClick = vm::retry) { Text("Try again") }
        }
        is VehicleHistoryAccess.Available -> {
            val stats = current.statistics ?: return
            var filter by rememberSaveable(vehicleId) { mutableStateOf("") }
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(access.source.vehicle.nickname, style = MaterialTheme.typography.headlineMedium)
                    Text("Vehicle history and statistics", style = MaterialTheme.typography.titleMedium)
                    Text("Local records · available offline", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text("Selected period: ${current.period.title()}")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { vm.select(HistoryPeriod.AllTime) }) { Text("All time") }
                        OutlinedButton(onClick = { filter = "year" }) { Text("Year") }
                        OutlinedButton(onClick = { filter = "range" }) { Text("Custom") }
                    }
                }
                item { StatisticsCard(stats, access.source.vehicle.fuelType == FuelType.ELECTRIC) }
                item {
                    Text("Current reminders", style = MaterialTheme.typography.titleLarge)
                    Text("Current status uses today's date and the latest overall reading.")
                    if (stats.reminders.isEmpty()) Text("No active reminders.")
                    stats.reminders.sortedByDescending { it.second.ordinal }.forEach { (reminder, status) ->
                        Text("${reminder.category?.title ?: reminder.kind.name} · ${status.name.lowercase()}")
                        reminder.date?.let { Text("Due date $it", style = MaterialTheme.typography.bodySmall) }
                        reminder.odometer?.let { Text("Threshold $it km", style = MaterialTheme.typography.bodySmall) }
                    }
                }
                item {
                    Text("Recorded odometer", style = MaterialTheme.typography.titleLarge)
                    val points = stats.chartReadings.takeLast(12)
                    if (points.isEmpty()) Text("No readings in this period.")
                    else {
                        Text(if (points.size == 1) "One recorded reading" else "Latest ${points.size} readings in this period")
                        val max = points.maxOf { it.km }
                        points.forEach { point ->
                            val day = Instant.ofEpochMilli(point.time).atZone(ZoneId.systemDefault()).toLocalDate()
                            val label = "$day · ${point.km.toPlainString()} km"
                            Text(label, style = MaterialTheme.typography.bodySmall)
                            val fraction = if (max.signum() == 0) 0f else point.km.divide(max, 6, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
                            Box(Modifier.fillMaxWidth().height(8.dp).semantics { contentDescription = label }) {
                                if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                            }
                        }
                    }
                }
                item {
                    Text("Chronological history", style = MaterialTheme.typography.titleLarge)
                    Text("Current saved records and reminder dates. Changes replace the previous values.")
                    if (stats.history.isEmpty()) Text("No history in this period.")
                }
                items(stats.history, key = { "${it.kind}:${it.id}:${it.title}" }) { event ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Text("${event.kind.name.lowercase()} · ${event.date ?: "No date"}", style = MaterialTheme.typography.bodySmall)
                            event.details.forEach { Text(it) }
                            TextButton(onClick = { openRecord(event.kind, event.id) }) { Text("View record") }
                        }
                    }
                }
            }
            if (filter.isNotEmpty()) PeriodDialog(filter, current.period, { filter = "" }) {
                vm.select(it)
                filter = ""
            }
        }
    }
}

@Composable
private fun StatisticsCard(stats: VehicleStatistics, electric: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Statistics", style = MaterialTheme.typography.titleLarge)
            fun km(value: BigDecimal?) = value?.setScale(1, RoundingMode.HALF_UP)?.toPlainString()?.let { "$it km" } ?: "Insufficient data"
            Text("Latest overall odometer · ${km(stats.latestOdometer)}")
            Text("Recorded distance in period · ${km(stats.distance)}")
            if (!electric) {
                if (stats.averages.isEmpty()) Text("Fuel economy · Insufficient data")
                stats.averages.forEach { Text("Average ${it.type.name.lowercase()} · ${it.value} km/${it.unit.title}") }
                stats.best.forEach { Text("Best ${it.type.name.lowercase()} · ${it.value} km/${it.unit.title}") }
            }
            fun quantity(label: String, values: List<FuelAmount>) =
                if (values.isEmpty()) "$label · Insufficient data" else values.joinToString("; ", "$label · ") {
                    "${it.type.name.lowercase()} ${it.quantity.toPlainString()} ${it.unit.title}"
                }
            if (!electric) {
                Text(quantity("Fuel purchased", stats.purchased))
                Text(quantity("Estimated fuel consumed", stats.consumed))
            }
            fun money(label: String, amounts: Map<String, BigDecimal>) =
                if (amounts.isEmpty()) "$label · Insufficient data" else amounts.entries.joinToString("; ", "$label · ") {
                    "${it.key} ${it.value.toPlainString()}"
                }
            Text(money("Fuel expenditure", stats.fuelSpend))
            Text(money("Maintenance expenditure", stats.maintenanceSpend))
            if (!electric) {
                if (stats.costPerKm.isEmpty()) Text("Fuel cost/km · Insufficient data")
                stats.costPerKm.forEach {
                    Text("Fuel cost/km · ${it.type.name.lowercase()} ${it.currency} ${it.perKm.toPlainString()}")
                }
            }
            Text("Fuel intervals are attributed to the date of the ending full fill.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PeriodDialog(mode: String, period: HistoryPeriod, dismiss: () -> Unit, apply: (HistoryPeriod) -> Unit) {
    val range = period as? HistoryPeriod.Range
    var year by rememberSaveable { mutableStateOf(LocalDate.now().year.toString()) }
    var start by rememberSaveable { mutableStateOf(range?.start?.toString().orEmpty()) }
    var end by rememberSaveable { mutableStateOf(range?.end?.toString().orEmpty()) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = dismiss, title = { Text(if (mode == "year") "Calendar year" else "Custom date range") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mode == "year") OutlinedTextField(year, { year = it }, label = { Text("Year") }, singleLine = true)
                else {
                    OutlinedTextField(start, { start = it }, label = { Text("Start (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(end, { end = it }, label = { Text("End (YYYY-MM-DD)") }, singleLine = true)
                    Text("Both dates are included.")
                }
                if (error) Text("Enter valid dates in order.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val result = runCatching {
                    if (mode == "year") {
                        val y = year.toInt().also { require(it in 1..9999) }
                        HistoryPeriod.Range(LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31))
                    } else HistoryPeriod.Range(LocalDate.parse(start.trim()), LocalDate.parse(end.trim()))
                }.getOrNull()
                if (result == null) error = true else apply(result)
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}
