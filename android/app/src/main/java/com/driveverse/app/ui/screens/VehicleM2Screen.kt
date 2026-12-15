package com.driveverse.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.driveverse.app.VehicleM2ViewModel
import com.driveverse.app.core.domain.vehicle.*
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val dateFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss.SSS", Locale.ROOT)
    .withResolverStyle(java.time.format.ResolverStyle.STRICT)
private fun dateText(time: Long) = dateFormat.format(java.time.Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()))
private fun parseTime(text: String): Long? = runCatching {
    LocalDateTime.parse(text.trim(), dateFormat).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}.getOrNull()
private fun currencyText(minor: Long, code: String): String =
    VehicleM2Rules.currency(code)?.let { BigDecimal.valueOf(minor, it.defaultFractionDigits).toPlainString() } ?: "Unavailable"
private fun M2Error.message() = when (this) {
    M2Error.SIGN_IN -> "Sign in to continue."
    M2Error.UNAVAILABLE -> "This record is unavailable."
    M2Error.INVALID -> "Check the date, values and vehicle compatibility. Odometer readings must remain chronological."
    M2Error.DUPLICATE -> "A record already exists at this time. Check the history."
    M2Error.LINKED -> "This reading is required by another record. Edit its source first."
    M2Error.STORAGE -> "The change could not be completed. Try again."
    M2Error.INVALID_DOCUMENT -> "Choose a readable PDF, JPEG or PNG of up to 10,000,000 bytes."
    M2Error.MISSING_FILE -> "The local file is missing or cannot be opened. You can remove its entry and import it again."
}

@Composable
fun VehicleM2Screen(vehicleId: String, section: String, viewModel: VehicleM2ViewModel, recordId: String? = null) {
    val data by viewModel.data.collectAsState()
    val busy by viewModel.busy.collectAsState()
    DisposableEffect(vehicleId) {
        viewModel.open(vehicleId)
        onDispose { viewModel.close(vehicleId) }
    }
    val current = data?.takeIf { it.vehicle.vehicleId == vehicleId }
    if (current == null) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text("Loading vehicle or vehicle unavailable", style = MaterialTheme.typography.bodyLarge)
            Text("Sign in to the account that owns this vehicle to continue.")
        }
        return
    }
    key(vehicleId, section) {
        var error by remember { mutableStateOf<String?>(null) }
        val report: (M2Result<Unit>) -> Boolean = { result ->
            error = (result as? M2Result.Failed)?.error?.message()
            result is M2Result.Ok
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(current.vehicle.nickname, style = MaterialTheme.typography.titleMedium)
            Text("Saved on this device · available offline while signed in.", style = MaterialTheme.typography.bodySmall)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (recordId != null) FocusedM2Record(current, section, recordId, viewModel)
            when (section) {
                "documents" -> DocumentsContent(current, busy, viewModel, report)
                "fuel" -> FuelContent(current, busy, onSave = { id, draft ->
                    report(viewModel.saveFuel(vehicleId, id, draft))
                }, onDelete = { id -> report(viewModel.deleteFuel(vehicleId, id)) })
                "odometer" -> OdometerContent(current, busy, onSave = { id, time, km ->
                    report(viewModel.saveReading(vehicleId, id, time, km))
                }, onDelete = { id -> report(viewModel.deleteReading(vehicleId, id)) })
                else -> Text("This section is unavailable.")
            }
        }
    }
}

@Composable
private fun FocusedM2Record(data: VehicleM2Data, section: String, id: String, vm: VehicleM2ViewModel) {
    var preview by remember(id) { mutableStateOf(false) }
    val document = data.documents.firstOrNull { section == "documents" && it.id == id && !it.deleting }
    val fuel = data.fuel.firstOrNull { section == "fuel" && it.id == id }
    val reading = data.readings.firstOrNull { section == "odometer" && it.id == id }
    RecordCard("Selected record") {
        when {
            document != null -> {
                Text("${document.category.title} · ${document.name}")
                Text("${document.mime} · ${document.size} bytes")
                TextButton(onClick = { preview = true }) { Text("View document") }
            }
            fuel != null -> {
                Text("Fuel log · ${dateText(fuel.time)}")
                Text("${fuel.type.name} · ${fuel.quantity} ${fuel.unit.title}")
                Text("${fuel.currency} ${currencyText(fuel.costMinor, fuel.currency)}")
                fuel.odometer?.let { Text("$it km") }
                fuel.station?.let { Text(it) }
                fuel.notes?.let { Text(it) }
            }
            reading != null -> {
                Text("${reading.km} km · ${dateText(reading.time)}")
                Text(reading.source.lowercase())
            }
            else -> Text("This record is unavailable.")
        }
    }
    if (preview && document != null) DocumentPreview(data.vehicle.vehicleId, document.id, vm) { preview = false }
}

@Composable
private fun DocumentsContent(
    data: VehicleM2Data, busy: Boolean, vm: VehicleM2ViewModel, report: (M2Result<Unit>) -> Boolean,
) {
    val id = data.vehicle.vehicleId
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(DocumentCategory.OTHER) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var viewing by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { report(vm.importDocument(id, uri.toString(), category)) }
    }
    Text("Vehicle documents", style = MaterialTheme.typography.headlineSmall)
    Text("PDF, JPEG or PNG · up to 10,000,000 bytes. Files stay on this device.")
    Button(onClick = { choosing = true }, enabled = !busy) { Text("Import document") }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text("Choose document category") },
            text = {
                Column {
                    Choice("Category", category.title, DocumentCategory.entries.map { it.title }, { title ->
                        category = DocumentCategory.entries.first { it.title == title }
                    })
                }
            },
            confirmButton = { TextButton(onClick = {
                choosing = false
                picker.launch(arrayOf("application/pdf", "image/jpeg", "image/png"))
            }) { Text("Choose file") } },
            dismissButton = { TextButton(onClick = { choosing = false }) { Text("Cancel") } },
        )
    }
    if (data.documents.isEmpty()) Text("No documents yet.")
    data.documents.forEach { doc ->
        RecordCard(doc.category.title) {
            Text(doc.name)
            Text("${doc.mime} · ${doc.size} bytes")
            if (doc.deleting) Text("Deletion pending")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { viewing = doc.id }, enabled = !busy && !doc.deleting) { Text("View") }
                TextButton(onClick = { deleting = doc.id }, enabled = !busy) { Text("Delete") }
            }
        }
    }
    deleting?.let { doc ->
        ConfirmDelete({ deleting = null }) {
            deleting = null
            scope.launch { report(vm.deleteDocument(id, doc)) }
        }
    }
    viewing?.let { doc -> DocumentPreview(id, doc, vm) { viewing = null } }
}

@Composable
private fun DocumentPreview(vehicle: String, doc: String, vm: VehicleM2ViewModel, close: () -> Unit) {
    var page by remember(doc) { mutableIntStateOf(0) }
    var result by remember(doc, page) { mutableStateOf<M2Result<Pair<android.graphics.Bitmap, Int>>?>(null) }
    LaunchedEffect(doc, page) { result = vm.render(vehicle, doc, page) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Document preview") },
        text = {
            Column {
                when (val r = result) {
                    null -> CircularProgressIndicator()
                    is M2Result.Failed -> Text(r.error.message())
                    is M2Result.Ok -> {
                        Image(r.value.first.asImageBitmap(), "Document page", Modifier.fillMaxWidth().heightIn(max = 380.dp))
                        if (r.value.second > 1) Row {
                            TextButton(onClick = { page-- }, enabled = page > 0) { Text("Previous") }
                            Text("${page + 1}/${r.value.second}")
                            TextButton(onClick = { page++ }, enabled = page + 1 < r.value.second) { Text("Next") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } },
    )
}

@Composable
private fun FuelContent(
    data: VehicleM2Data, busy: Boolean, onSave: suspend (String?, FuelDraft) -> Boolean, onDelete: suspend (String) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<String?>(null) }
    var form by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<String?>(null) }
    val vehicle = data.vehicle
    val allowed = VehicleInputValidator.supportedFuelTypes(vehicle.vehicleType)
        .filter { it != FuelType.ELECTRIC && (vehicle.fuelType == null || vehicle.fuelType == it) }
    if (form) {
        val existing = data.fuel.firstOrNull { it.id == editing }
        FuelForm((allowed + listOfNotNull(existing?.type)).distinct(), existing, busy, { form = false; editing = null }) { draft ->
            scope.launch { if (onSave(editing, draft)) { form = false; editing = null } }
        }
        return
    }
    Text("Fuel log and mileage", style = MaterialTheme.typography.headlineSmall)
    if (allowed.isEmpty()) { Text("Fuel logs are unavailable for electric vehicles."); return }
    val intervals = data.intervals
    if (intervals.isEmpty()) Text("Mileage: insufficient data")
    MileageCalculator.averages(intervals).forEach {
        Text("Average ${it.type.name.lowercase()} · ${it.value} km/${it.unit.title}")
    }
    MileageCalculator.best(intervals).forEach {
        Text("Best ${it.type.name.lowercase()} · ${it.value} km/${it.unit.title}")
    }
    Button(onClick = { editing = null; form = true }, enabled = !busy) { Text("Add fuel log") }
    if (data.fuel.isEmpty()) Text("No fuel logs yet.")
    data.fuel.asReversed().forEach { log ->
        RecordCard("${log.type.name.lowercase()} · ${if (log.full) "Full tank" else "Partial fill"}") {
            Text(dateText(log.time))
            Text("${log.quantity.toPlainString()} ${log.unit.title} · ${log.currency} ${currencyText(log.costMinor, log.currency)}")
            log.odometer?.let { Text("$it km") }
            log.station?.let { Text(it) }
            log.notes?.let { Text(it) }
            Row {
                TextButton(onClick = { editing = log.id; form = true }, enabled = !busy) { Text("Edit") }
                TextButton(onClick = { deleting = log.id }, enabled = !busy) { Text("Delete") }
            }
        }
    }
    deleting?.let { id -> ConfirmDelete({ deleting = null }) { deleting = null; scope.launch { onDelete(id) } } }
}

@Composable
private fun FuelForm(types: List<FuelType>, log: FuelLog?, busy: Boolean, cancel: () -> Unit, save: (FuelDraft) -> Unit) {
    var time by remember { mutableStateOf(dateText(log?.time ?: System.currentTimeMillis())) }
    var type by remember { mutableStateOf(log?.type ?: types.firstOrNull() ?: FuelType.OTHER) }
    var unit by remember { mutableStateOf(log?.unit ?: VehicleM2Rules.units(type).first()) }
    var quantity by remember { mutableStateOf(log?.quantity?.toPlainString().orEmpty()) }
    var currency by remember { mutableStateOf(log?.currency ?: "INR") }
    var cost by remember { mutableStateOf(log?.let { currencyText(it.costMinor, it.currency) }.orEmpty()) }
    var full by remember { mutableStateOf(log?.full ?: true) }
    var odometer by remember { mutableStateOf(log?.odometer?.toPlainString().orEmpty()) }
    var station by remember { mutableStateOf(log?.station.orEmpty()) }
    var notes by remember { mutableStateOf(log?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    Text(if (log == null) "Add fuel log" else "Edit fuel log", style = MaterialTheme.typography.headlineSmall)
    Field("Refuelled at (YYYY-MM-DD HH:mm:ss.SSS)", time) { time = it }
    Choice("Fuel type", type.name, types.map { it.name }, {
        type = FuelType.valueOf(it); unit = VehicleM2Rules.units(type).first()
    })
    Choice("Unit", unit.title, VehicleM2Rules.units(type).map { it.title }, { title -> unit = FuelUnit.entries.first { it.title == title } })
    Field("Quantity", quantity, true) { quantity = it }
    Field("Total cost", cost, true) { cost = it }
    Field("ISO currency", currency) { currency = it.uppercase(Locale.ROOT) }
    Row { Checkbox(full, { full = it }); Text("Full tank") }
    Field("Odometer km (optional)", odometer, true) { odometer = it }
    Field("Station (optional)", station) { station = it }
    Field("Notes (optional)", notes) { notes = it }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Button(onClick = {
        val t = parseTime(time)
        val q = quantity.toBigDecimalOrNull()
        val c = cost.toBigDecimalOrNull()
        val o = odometer.takeIf { it.isNotBlank() }?.toBigDecimalOrNull()
        if (t == null || q == null || c == null || (odometer.isNotBlank() && o == null)) error = "Enter valid dates and numbers."
        else {
            val draft = FuelDraft(t, type, unit, q, c, currency, full, o, station, notes)
            if (!VehicleM2Rules.validFuel(draft, VehicleType.CAR, null, System.currentTimeMillis())) error = "Check quantities, currency, date and units."
            else { error = null; save(draft) }
        }
    }, enabled = !busy) { Text("Save fuel log") }
    TextButton(onClick = cancel) { Text("Back to fuel log") }
}

@Composable
private fun OdometerContent(
    data: VehicleM2Data, busy: Boolean, onSave: suspend (String?, Long, BigDecimal) -> Boolean, onDelete: suspend (String) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    if (form) {
        val reading = data.readings.firstOrNull { it.id == editing }
        var time by remember { mutableStateOf(dateText(reading?.time ?: System.currentTimeMillis())) }
        var km by remember { mutableStateOf(reading?.km?.toPlainString().orEmpty()) }
        var error by remember { mutableStateOf(false) }
        Text(if (reading == null) "Add reading" else "Edit reading", style = MaterialTheme.typography.headlineSmall)
        Field("Recorded at (YYYY-MM-DD HH:mm:ss.SSS)", time) { time = it }
        Field("Odometer km", km, true) { km = it }
        if (error) Text("Enter a valid date and reading to 0.1 km.", color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val t = parseTime(time); val v = km.toBigDecimalOrNull()
            if (t == null || v == null || VehicleM2Rules.reading(v) == null) error = true
            else {
                error = false
                scope.launch { if (onSave(editing, t, v)) { form = false; editing = null } }
            }
        }, enabled = !busy) { Text("Save reading") }
        TextButton(onClick = { form = false; editing = null }) { Text("Back to history") }
        return
    }
    Text("Odometer history", style = MaterialTheme.typography.headlineSmall)
    Text(data.vehicle.currentOdometerKm?.let { "Current: $it km" } ?: "No current reading")
    Button(onClick = { editing = null; form = true }, enabled = !busy) { Text("Add reading") }
    if (data.readings.isEmpty()) Text("No readings yet.")
    data.readings.asReversed().forEach { reading ->
        RecordCard("${reading.km} km") {
            Text(dateText(reading.time))
            Text(reading.source.lowercase())
            if (reading.linked) Text("Linked to a fuel log. Edit it through the fuel log.")
            Row {
                TextButton(onClick = { editing = reading.id; form = true }, enabled = !busy && !reading.linked && reading.source != "FUEL") { Text("Edit") }
                TextButton(onClick = { deleting = reading.id }, enabled = !busy && !reading.linked && reading.source == "STANDALONE") { Text("Delete") }
            }
        }
    }
    deleting?.let { id -> ConfirmDelete({ deleting = null }) { deleting = null; scope.launch { onDelete(id) } } }
}

@Composable
private fun RecordCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ConfirmDelete(cancel: () -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, title = { Text("Delete this record?") },
        text = { Text("This removes the selected record from this device.") },
        confirmButton = { TextButton(onClick = confirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } })
}

@Composable
private fun Field(label: String, value: String, numeric: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text))
}

@Composable
private fun Choice(label: String, selected: String, options: List<String>, change: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("$label · $selected") }
        DropdownMenu(expanded, { expanded = false }) {
            options.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { change(option); expanded = false }) }
        }
    }
}
