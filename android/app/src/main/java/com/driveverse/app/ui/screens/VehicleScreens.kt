package com.driveverse.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.driveverse.app.VehicleUiState
import com.driveverse.app.core.domain.vehicle.FuelType
import com.driveverse.app.core.domain.vehicle.TransmissionType
import com.driveverse.app.core.domain.vehicle.VehicleDraft
import com.driveverse.app.core.domain.vehicle.VehicleProfile
import com.driveverse.app.core.domain.vehicle.VehicleType
import com.driveverse.app.ui.components.EmptyState
import com.driveverse.app.ui.components.ErrorState
import com.driveverse.app.ui.components.LoadingScreen
import com.driveverse.app.ui.components.PrimaryButton
import java.math.BigDecimal
import java.time.LocalDate

@Composable
fun GarageScreen(
    state: VehicleUiState,
    onAddVehicle: () -> Unit,
    onOpenVehicle: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) {
        LoadingScreen(modifier.fillMaxSize(), "Loading your garage")
        return
    }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Your vehicles", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Your garage is saved on this device and is available offline.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.errorMessage?.let {
            ErrorState("Garage unavailable", it)
            OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth().testTag("vehicle-retry")) { Text("Try again") }
        }
        when {
            !state.signedIn -> EmptyState(
                "Sign in to view your garage",
                "Vehicle records are private to the account that created them.",
                action = { OutlinedButton(onClick = onOpenProfile) { Text("Open Profile") } },
            )
            state.vehicles.isEmpty() -> EmptyState(
                "No vehicles yet",
                "Add a car or motorcycle to start your garage.",
                action = { PrimaryButton("Add a vehicle", onAddVehicle, Modifier.fillMaxWidth()) },
            )
            else -> {
                PrimaryButton("Add a vehicle", onAddVehicle, Modifier.fillMaxWidth().testTag("vehicle-add"))
                state.vehicles.forEach { vehicle ->
                    VehicleListItem(vehicle, onClick = { onOpenVehicle(vehicle.vehicleId) })
                }
            }
        }
        Text("Vehicles are stored locally for this account. They are not synchronized to another device.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VehicleListItem(vehicle: VehicleProfile, onClick: () -> Unit) {
    val subtitle = listOfNotNull(vehicle.manufacturer, vehicle.model, vehicle.variant).joinToString(" ")
        .ifBlank { vehicle.vehicleType.label }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("vehicle-item-${vehicle.vehicleId}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (vehicle.vehicleType == VehicleType.CAR) Icons.Default.DirectionsCar else Icons.AutoMirrored.Filled.DirectionsBike, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(vehicle.nickname, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun VehicleDetailsScreen(
    vehicle: VehicleProfile?,
    signedIn: Boolean,
    loading: Boolean,
    errorMessage: String?,
    busy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDocuments: () -> Unit = {},
    onOpenFuel: () -> Unit = {},
    onOpenOdometer: () -> Unit = {},
    onOpenServices: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenExpenses: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
) {
    var confirmDelete by rememberSaveable(vehicle?.vehicleId) { mutableStateOf(false) }
    if (loading) {
        LoadingScreen(modifier.fillMaxSize(), "Loading vehicle")
        return
    }
    if (!signedIn) {
        EmptyState("Sign in to view this vehicle", "This vehicle is private to its account.", modifier)
        return
    }
    if (vehicle == null) {
        Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ErrorState("Vehicle unavailable", errorMessage ?: "This vehicle is no longer available.")
            OutlinedButton(onClick = onBack) { Text("Back to garage") }
        }
        return
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(vehicle.nickname, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("${vehicle.vehicleType.label} · saved on this device", color = MaterialTheme.colorScheme.onSurfaceVariant)
        errorMessage?.let { ErrorState("Change not saved", it) }
        PrimaryButton("Edit vehicle", onEdit, Modifier.fillMaxWidth().testTag("vehicle-edit"), enabled = !busy)
        OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) { Text("History and statistics") }
        OutlinedButton(onClick = onOpenDocuments, modifier = Modifier.fillMaxWidth()) { Text("Vehicle documents") }
        OutlinedButton(onClick = onOpenFuel, modifier = Modifier.fillMaxWidth()) { Text("Fuel log and mileage") }
        OutlinedButton(onClick = onOpenOdometer, modifier = Modifier.fillMaxWidth()) { Text("Odometer history") }
        OutlinedButton(onClick = onOpenServices, modifier = Modifier.fillMaxWidth()) { Text("Service history") }
        OutlinedButton(onClick = onOpenReminders, modifier = Modifier.fillMaxWidth()) { Text("Maintenance reminders") }
        OutlinedButton(onClick = onOpenExpenses, modifier = Modifier.fillMaxWidth()) { Text("Maintenance expenses") }
        OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth().testTag("vehicle-delete"), enabled = !busy) {
            Icon(Icons.Default.DeleteOutline, contentDescription = null)
            Text("  Delete vehicle")
        }
        VehicleSection("Vehicle details") {
            DetailRow("Manufacturer", vehicle.manufacturer)
            DetailRow("Model", vehicle.model)
            DetailRow("Variant", vehicle.variant)
            DetailRow("Manufacturing year", vehicle.manufacturingYear?.toString())
            DetailRow("Fuel type", vehicle.fuelType?.label)
            DetailRow("Engine capacity", vehicle.engineCapacityCc?.let { "$it cm³" })
            DetailRow("Fuel tank capacity", vehicle.fuelCapacity?.let { "$it ${vehicle.fuelType?.fuelUnit.orEmpty()}" })
            DetailRow("Colour", vehicle.colour)
            if (vehicle.vehicleType == VehicleType.CAR) DetailRow("Transmission", vehicle.transmissionType?.label)
            DetailRow("Purchase date", vehicle.purchaseDate?.toString())
            DetailRow("Odometer", vehicle.currentOdometerKm?.let { "$it km" })
        }
        VehicleSection("Registration and insurance · user-entered information") {
            DetailRow("Registration number", vehicle.registrationNumber)
            DetailRow("Registration date", vehicle.registrationDate?.toString())
            DetailRow("Registration expiry", vehicle.registrationExpiryDate?.toString())
            DetailRow("Insurance provider", vehicle.insuranceProvider)
            DetailRow("Insurance policy number", vehicle.insurancePolicyNumber)
            DetailRow("Insurance start", vehicle.insuranceStartDate?.toString())
            DetailRow("Insurance expiry", vehicle.insuranceExpiryDate?.toString())
            DetailRow("PUC certificate number", vehicle.pucNumber)
            DetailRow("PUC issue date", vehicle.pucIssueDate?.toString())
            DetailRow("PUC expiry date", vehicle.pucExpiryDate?.toString())
            Text("DriveVerse does not verify legal or government records.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmDelete = false },
            title = { Text("Delete ${vehicle.nickname}?") },
            text = { Text("This removes this vehicle and its documents, readings, services, expenses and reminders from this device. Other vehicles and accounts are not affected.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }, enabled = !busy) { Text(if (busy) "Deleting…" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }, enabled = !busy) { Text("Cancel") } },
        )
    }
}

@Composable
private fun VehicleSection(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String?) {
    if (value != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun VehicleFormScreen(
    editingVehicle: VehicleProfile?,
    editing: Boolean,
    loading: Boolean,
    signedIn: Boolean,
    busy: Boolean,
    errorMessage: String?,
    fieldErrors: Map<String, String>,
    onSave: (VehicleDraft) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val key = if (editing) editingVehicle?.vehicleId ?: "loading" else "new"
    var typeName by rememberSaveable(key) { mutableStateOf(editingVehicle?.vehicleType?.name.orEmpty()) }
    var nickname by rememberSaveable(key) { mutableStateOf(editingVehicle?.nickname.orEmpty()) }
    var manufacturer by rememberSaveable(key) { mutableStateOf(editingVehicle?.manufacturer.orEmpty()) }
    var model by rememberSaveable(key) { mutableStateOf(editingVehicle?.model.orEmpty()) }
    var variant by rememberSaveable(key) { mutableStateOf(editingVehicle?.variant.orEmpty()) }
    var year by rememberSaveable(key) { mutableStateOf(editingVehicle?.manufacturingYear?.toString().orEmpty()) }
    var registrationNumber by rememberSaveable(key) { mutableStateOf(editingVehicle?.registrationNumber.orEmpty()) }
    var fuelName by rememberSaveable(key) { mutableStateOf(editingVehicle?.fuelType?.name.orEmpty()) }
    var engine by rememberSaveable(key) { mutableStateOf(editingVehicle?.engineCapacityCc?.toString().orEmpty()) }
    var capacity by rememberSaveable(key) { mutableStateOf(editingVehicle?.fuelCapacity?.toPlainString().orEmpty()) }
    var initialOdometer by rememberSaveable(key) { mutableStateOf("") }
    var purchaseDate by rememberSaveable(key) { mutableStateOf(editingVehicle?.purchaseDate?.toString().orEmpty()) }
    var colour by rememberSaveable(key) { mutableStateOf(editingVehicle?.colour.orEmpty()) }
    var transmissionName by rememberSaveable(key) { mutableStateOf(editingVehicle?.transmissionType?.name.orEmpty()) }
    var registrationDate by rememberSaveable(key) { mutableStateOf(editingVehicle?.registrationDate?.toString().orEmpty()) }
    var registrationExpiry by rememberSaveable(key) { mutableStateOf(editingVehicle?.registrationExpiryDate?.toString().orEmpty()) }
    var insurer by rememberSaveable(key) { mutableStateOf(editingVehicle?.insuranceProvider.orEmpty()) }
    var policyNumber by rememberSaveable(key) { mutableStateOf(editingVehicle?.insurancePolicyNumber.orEmpty()) }
    var insuranceStart by rememberSaveable(key) { mutableStateOf(editingVehicle?.insuranceStartDate?.toString().orEmpty()) }
    var insuranceExpiry by rememberSaveable(key) { mutableStateOf(editingVehicle?.insuranceExpiryDate?.toString().orEmpty()) }
    var pucNumber by rememberSaveable(key) { mutableStateOf(editingVehicle?.pucNumber.orEmpty()) }
    var pucIssue by rememberSaveable(key) { mutableStateOf(editingVehicle?.pucIssueDate?.toString().orEmpty()) }
    var pucExpiry by rememberSaveable(key) { mutableStateOf(editingVehicle?.pucExpiryDate?.toString().orEmpty()) }
    val parseErrors = remember(key) { mutableStateMapOf<String, String>() }
    fun errorFor(field: String): String? = parseErrors[field] ?: fieldErrors[field]
    val type = typeName.takeIf(String::isNotBlank)?.let { runCatching { VehicleType.valueOf(it) }.getOrNull() }
    val fuel = fuelName.takeIf(String::isNotBlank)?.let { runCatching { FuelType.valueOf(it) }.getOrNull() }
    val transmissions = transmissionName.takeIf(String::isNotBlank)?.let { runCatching { TransmissionType.valueOf(it) }.getOrNull() }
    val availableFuels = type?.let { com.driveverse.app.core.domain.vehicle.VehicleInputValidator.supportedFuelTypes(it).toList() }.orEmpty()

    if (loading) {
        LoadingScreen(modifier.fillMaxSize(), "Loading garage")
        return
    }
    if (!signedIn) {
        EmptyState("Sign in to manage vehicles", "Vehicle records are private to their account.", modifier)
        return
    }
    if (editing && editingVehicle == null) {
        if (loading) LoadingScreen(modifier.fillMaxSize(), "Loading vehicle")
        else Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ErrorState("Vehicle unavailable", "This vehicle could not be found in your garage.")
            OutlinedButton(onClick = onCancel) { Text("Back to garage") }
        }
        return
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (editing) "Edit vehicle" else "Add a vehicle", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Only vehicle type and nickname are required. Other details are optional.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        errorMessage?.let { ErrorState("Vehicle not saved", it) }
        VehicleDropdown("Vehicle type *", typeName, VehicleType.entries.map { it.name to it.label }, { selected ->
            val selectedType = runCatching { VehicleType.valueOf(selected) }.getOrNull()
            typeName = selected
            if (fuelName.isNotBlank() && runCatching { FuelType.valueOf(fuelName) }.getOrNull() !in selectedType?.toFuelSet().orEmpty()) fuelName = ""
            if (selectedType == VehicleType.MOTORCYCLE) transmissionName = ""
        }, errorFor("vehicleType"))
        VehicleInputField("Nickname *", nickname, { nickname = it }, errorFor("nickname"), "Required · up to 60 characters", "vehicle-nickname")
        VehicleInputField("Manufacturer", manufacturer, { manufacturer = it }, errorFor("manufacturer"))
        VehicleInputField("Model", model, { model = it }, errorFor("model"))
        VehicleInputField("Variant", variant, { variant = it }, errorFor("variant"))
        VehicleInputField("Manufacturing year", year, { year = it }, errorFor("manufacturingYear"), "1885–current year", numeric = true)
        if (type != null) VehicleDropdown("Fuel type", fuelName, availableFuels.map { it.name to it.label }, { selected ->
            fuelName = selected
            if (selected == FuelType.ELECTRIC.name) { engine = ""; capacity = "" }
        }, errorFor("fuelType"), allowNone = true)
        VehicleInputField("Registration number", registrationNumber, { registrationNumber = it }, errorFor("registrationNumber"), "Optional · up to 32 characters")
        if (fuel != FuelType.ELECTRIC) {
            VehicleInputField("Engine capacity (cm³)", engine, { engine = it }, errorFor("engineCapacityCc"), "Optional · 1–20,000", numeric = true)
            VehicleInputField("Fuel tank capacity (${fuel?.fuelUnit ?: "applicable unit"})", capacity, { capacity = it }, errorFor("fuelCapacity"), "Optional · up to 500 units", numeric = true)
        }
        if (!editing) VehicleInputField("Initial odometer (km)", initialOdometer, { initialOdometer = it }, errorFor("initialOdometerKm"), "Optional · 0–9,999,999.9 km", testTag = "vehicle-initial-odometer", numeric = true)
        else Text("Odometer history is not edited in this profile form.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        VehicleInputField("Purchase date (YYYY-MM-DD)", purchaseDate, { purchaseDate = it }, errorFor("purchaseDate"), "Optional")
        VehicleInputField("Colour", colour, { colour = it }, errorFor("colour"), "Optional · up to 40 characters")
        if (type == VehicleType.CAR) VehicleDropdown("Transmission", transmissionName, TransmissionType.entries.map { it.name to it.label }, { transmissionName = it }, errorFor("transmissionType"), allowNone = true)

        Text("Registration details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        VehicleInputField("Registration date (YYYY-MM-DD)", registrationDate, { registrationDate = it }, errorFor("registrationDate"), "Optional")
        VehicleInputField("Registration expiry (YYYY-MM-DD)", registrationExpiry, { registrationExpiry = it }, errorFor("registrationExpiryDate"), "Optional")
        Text("Insurance details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        VehicleInputField("Insurance provider", insurer, { insurer = it }, errorFor("insuranceProvider"), "Optional · up to 100 characters")
        VehicleInputField("Insurance policy number", policyNumber, { policyNumber = it }, errorFor("insurancePolicyNumber"), "Optional · up to 64 characters")
        VehicleInputField("Insurance start (YYYY-MM-DD)", insuranceStart, { insuranceStart = it }, errorFor("insuranceStartDate"), "Optional")
        VehicleInputField("Insurance expiry (YYYY-MM-DD)", insuranceExpiry, { insuranceExpiry = it }, errorFor("insuranceExpiryDate"), "Optional")
        Text("PUC details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        VehicleInputField("PUC certificate number", pucNumber, { pucNumber = it }, errorFor("pucNumber"), "Optional · up to 64 characters")
        VehicleInputField("PUC issue (YYYY-MM-DD)", pucIssue, { pucIssue = it }, errorFor("pucIssueDate"), "Optional")
        VehicleInputField("PUC expiry (YYYY-MM-DD)", pucExpiry, { pucExpiry = it }, errorFor("pucExpiryDate"), "Optional")
        Text("These details are user-entered and are not verified against legal or government records.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f), enabled = !busy) { Text("Cancel") }
            Button(
                onClick = {
                    parseErrors.clear()
                    fun parseInt(value: String, field: String): Int? {
                        if (value.isBlank()) return null
                        return value.toIntOrNull() ?: run { parseErrors[field] = "Enter a whole number."; null }
                    }
                    fun parseDecimal(value: String, field: String): BigDecimal? {
                        if (value.isBlank()) return null
                        return runCatching { BigDecimal(value.trim()) }.getOrNull()
                            ?: run { parseErrors[field] = "Enter a valid number."; null }
                    }
                    fun parseDate(value: String, field: String): LocalDate? {
                        if (value.isBlank()) return null
                        return runCatching { LocalDate.parse(value.trim()) }.getOrNull()
                            ?: run { parseErrors[field] = "Use YYYY-MM-DD."; null }
                    }
                    val draft = VehicleDraft(
                        vehicleType = type,
                        nickname = nickname,
                        manufacturer = manufacturer,
                        model = model,
                        variant = variant,
                        manufacturingYear = parseInt(year, "manufacturingYear"),
                        registrationNumber = registrationNumber,
                        fuelType = fuel,
                        engineCapacityCc = parseInt(engine, "engineCapacityCc"),
                        fuelCapacity = parseDecimal(capacity, "fuelCapacity"),
                        initialOdometerKm = if (editing) null else parseDecimal(initialOdometer, "initialOdometerKm"),
                        purchaseDate = parseDate(purchaseDate, "purchaseDate"),
                        colour = colour,
                        transmissionType = transmissions,
                        registrationDate = parseDate(registrationDate, "registrationDate"),
                        registrationExpiryDate = parseDate(registrationExpiry, "registrationExpiryDate"),
                        insuranceProvider = insurer,
                        insurancePolicyNumber = policyNumber,
                        insuranceStartDate = parseDate(insuranceStart, "insuranceStartDate"),
                        insuranceExpiryDate = parseDate(insuranceExpiry, "insuranceExpiryDate"),
                        pucNumber = pucNumber,
                        pucIssueDate = parseDate(pucIssue, "pucIssueDate"),
                        pucExpiryDate = parseDate(pucExpiry, "pucExpiryDate"),
                    )
                    if (parseErrors.isEmpty()) onSave(draft)
                },
                modifier = Modifier.weight(1f).testTag("vehicle-save"),
                enabled = !busy,
            ) { Text(if (busy) "Saving…" else "Save vehicle") }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun VehicleInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String? = null,
    helper: String? = null,
    testTag: String? = null,
    numeric: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().then(if (testTag == null) Modifier else Modifier.testTag(testTag)),
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } } ?: helper?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = if (numeric) androidx.compose.ui.text.input.KeyboardType.Decimal else androidx.compose.ui.text.input.KeyboardType.Text,
        ),
    )
}

@Composable
private fun VehicleDropdown(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    error: String? = null,
    allowNone: Boolean = false,
) {
    var expanded by remember(label) { mutableStateOf(false) }
    Column {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().height(56.dp).testTag("dropdown-${label.lowercase().replace(' ', '-')}") ) {
            Text("$label  ·  ${options.firstOrNull { it.first == selected }?.second ?: if (selected.isBlank()) "Choose" else selected}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (allowNone) DropdownMenuItem(text = { Text("Not specified") }, onClick = { onSelect(""); expanded = false })
            options.forEach { (value, title) -> DropdownMenuItem(text = { Text(title) }, onClick = { onSelect(value); expanded = false }) }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

private val VehicleType.label: String get() = when (this) {
    VehicleType.CAR -> "Car"
    VehicleType.MOTORCYCLE -> "Motorcycle"
}

private val FuelType.label: String get() = when (this) {
    FuelType.PETROL -> "Petrol"
    FuelType.DIESEL -> "Diesel"
    FuelType.LPG -> "LPG"
    FuelType.CNG -> "CNG"
    FuelType.HYBRID -> "Hybrid"
    FuelType.ELECTRIC -> "Electric"
    FuelType.OTHER -> "Other"
}

private val FuelType.fuelUnit: String get() = if (this == FuelType.CNG) "kg" else "L"

private val TransmissionType.label: String get() = when (this) {
    TransmissionType.MANUAL -> "Manual"
    TransmissionType.AUTOMATIC -> "Automatic"
    TransmissionType.CVT -> "CVT"
    TransmissionType.DCT -> "DCT"
    TransmissionType.OTHER -> "Other"
}

private fun VehicleType.toFuelSet() = com.driveverse.app.core.domain.vehicle.VehicleInputValidator.supportedFuelTypes(this)
