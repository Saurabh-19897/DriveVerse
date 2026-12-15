package com.driveverse.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.driveverse.app.VehicleMaintenanceViewModel
import com.driveverse.app.core.domain.vehicle.*
import com.driveverse.app.core.integration.notifications.rememberNotificationPermissionRequest
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VehicleMaintenanceScreen(vehicle: String, section: String, vm: VehicleMaintenanceViewModel, recordId: String? = null, editVehicle: () -> Unit) {
    val data by vm.data.collectAsState()
    val busy by vm.busy.collectAsState()
    val loading by vm.loading.collectAsState()
    val online by vm.online.collectAsState()
    DisposableEffect(vehicle) { vm.open(vehicle); onDispose { vm.close(vehicle) } }
    val current = data?.takeIf { it.vehicle.vehicleId == vehicle }
    if (current == null) {
        Column(Modifier.padding(20.dp)) {
            if (loading) { CircularProgressIndicator(); Text("Loading vehicle records") }
            else { Text("Vehicle unavailable"); Text("Sign in to the account that owns this vehicle to continue.") }
        }
        return
    }
    key(vehicle, section) {
        var page by rememberSaveable { mutableStateOf(if (section == "services" && recordId != null) "detail" else "") }
        var selected by rememberSaveable { mutableStateOf(recordId) }
        var deleting by rememberSaveable { mutableStateOf<String?>(null) }
        var error by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()
        fun report(result: M2Result<Unit>): Boolean {
            error = if (result is M2Result.Failed) when (result.error) {
                M2Error.SIGN_IN -> "Sign in to continue."
                M2Error.UNAVAILABLE -> "This record is unavailable."
                M2Error.DUPLICATE -> "This record is already linked or being saved."
                M2Error.LINKED -> "This reading is shared with another record. Remove its other link before changing it."
                M2Error.INVALID -> "Check dates, currency precision, amounts and odometer history."
                else -> "The change could not be saved. Try again."
            } else null
            return result is M2Result.Ok
        }
        fun closePage() { page = ""; selected = null; error = null }
        BackHandler(page.isNotEmpty()) { closePage() }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(current.vehicle.nickname, style = MaterialTheme.typography.titleMedium)
            Text("Saved on this device · available offline while signed in", style = MaterialTheme.typography.bodySmall)
            if (online == false) Text("Offline · local changes remain available", color = MaterialTheme.colorScheme.onSurfaceVariant)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (recordId != null && page.isEmpty() && section != "services") {
                MaintenanceCard("Selected record") {
                    val expense = current.expenses.firstOrNull { section == "expenses" && it.id == recordId }
                    val reminder = current.reminders.firstOrNull { section == "reminders" && it.id == recordId }
                    when {
                        expense != null -> {
                            Text("${expense.draft.date} · ${expense.draft.category.title}")
                            Text("${expense.draft.money.currency} ${expense.draft.money.amount.toPlainString()}")
                            Text(expense.draft.description)
                            TextButton(onClick = { selected = expense.id; page = "expense" }) { Text("Edit expense") }
                        }
                        reminder != null -> {
                            Text("${reminder.category?.title ?: reminder.kind.name} · ${reminder.status.name}")
                            reminder.date?.let { Text("Due date $it") }
                            reminder.odometer?.let { Text("Threshold $it km") }
                        }
                        else -> Text("This record is unavailable.")
                    }
                }
            }
            when {
                page == "service" -> {
                    val record = current.services.firstOrNull { it.id == selected }
                    val request = rememberSaveable { UUID.randomUUID().toString() }
                    ServiceForm(record?.draft, current.vehicle.fuelType, busy, ::closePage) { draft ->
                        scope.launch { if (report(vm.saveService(vehicle, selected, request, draft))) closePage() }
                    }
                }
                page == "detail" -> {
                    val record = current.services.firstOrNull { it.id == selected }
                    Text("Service record details", style = MaterialTheme.typography.headlineSmall)
                    if (record == null) Text("This record is unavailable.") else {
                        ServiceDescription(record.draft)
                        Button(onClick = { page = "service" }, enabled = !busy) { Text("Edit service") }
                        TextButton(onClick = { deleting = record.id }, enabled = !busy) { Text("Delete service") }
                    }
                    TextButton(onClick = ::closePage) { Text("Back to service history") }
                }
                page == "expense" -> {
                    val record = current.expenses.firstOrNull { it.id == selected }
                    val request = rememberSaveable { UUID.randomUUID().toString() }
                    ExpenseForm(record?.draft, current, busy, ::closePage) { draft ->
                        scope.launch { if (report(vm.saveExpense(vehicle, selected, request, draft))) closePage() }
                    }
                }
                page == "reminder" -> {
                    val reminder = current.reminders.firstOrNull { it.id == selected }
                    if (reminder == null) Text("This reminder is unavailable.") else ReminderForm(reminder, busy, ::closePage) { date, km ->
                        scope.launch { if (report(vm.modifyReminder(vehicle, reminder.id, date, km))) closePage() }
                    }
                }
                section == "services" -> {
                    Text("Service history", style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = { selected = null; page = "service" }, enabled = !busy) { Text("Add service record") }
                    if (current.services.isEmpty()) Text("No service records yet.")
                    current.services.forEach { record ->
                        MaintenanceCard(record.draft.category.title) {
                            Text(record.draft.date.toString())
                            TextButton(onClick = { selected = record.id; page = "detail" }) { Text("View details") }
                        }
                    }
                }
                section == "expenses" -> {
                    Text("Maintenance expenses", style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = { selected = null; page = "expense" }, enabled = !busy) { Text("Add expense") }
                    if (current.expenses.isEmpty()) Text("No maintenance expenses yet.")
                    val totals = current.expenses.groupBy { it.draft.money.currency }
                    totals.forEach { (currency, rows) ->
                        val total = rows.fold(BigDecimal.ZERO) { sum, row -> sum + row.draft.money.amount }
                        Text("Total $currency ${total.toPlainString()}", style = MaterialTheme.typography.titleMedium)
                    }
                    current.expenses.forEach { expense ->
                        MaintenanceCard(expense.draft.category.title) {
                            Text("${expense.draft.date} · ${expense.draft.money.currency} ${expense.draft.money.amount.toPlainString()}")
                            Text(expense.draft.description)
                            if (expense.draft.serviceId != null) Text("Linked to a service record")
                            Row {
                                TextButton(onClick = { selected = expense.id; page = "expense" }, enabled = !busy) { Text("Edit") }
                                TextButton(onClick = { deleting = expense.id }, enabled = !busy) { Text("Delete") }
                            }
                        }
                    }
                }
                section == "reminders" -> {
                    var today by remember { mutableStateOf(LocalDate.now()) }
                    LaunchedEffect(Unit) { while (true) { today = LocalDate.now(); delay(60_000) } }
                    val permission = rememberNotificationPermissionRequest { granted ->
                        error = if (granted) null else "Notifications are unavailable. In-app reminders remain available."
                        vm.refreshNotifications()
                    }
                    Text("Maintenance reminders", style = MaterialTheme.typography.headlineSmall)
                    Text("Local notifications target 09:00 at 30, 7 and 1 day before expiry and on the due date. Delivery is best effort.")
                    Text("Enable Vehicle maintenance in Profile notification preferences and allow Android notifications for alerts. In-app states remain available without permission.")
                    OutlinedButton(onClick = permission) { Text("Request notification permission") }
                    OutlinedButton(onClick = editVehicle) { Text("Edit insurance and PUC dates") }
                    val active = current.reminders.filter { it.status == ReminderStatus.ACTIVE }
                    if (active.isEmpty()) Text("No active reminders. Add a next service threshold or an optional expiry date.")
                    active.forEach { r ->
                        val state = MaintenanceRules.state(r.date, r.odometer, current.currentOdometer, today)
                        MaintenanceCard(r.category?.title ?: if (r.kind == ReminderKind.PUC) "PUC expiry" else "Insurance renewal") {
                            Text(state.name.lowercase().replaceFirstChar { it.uppercase() })
                            r.date?.let { Text("Date $it") }
                            r.odometer?.let { Text("Odometer ${it.toPlainString()} km") }
                            if (r.kind == ReminderKind.SERVICE) Row {
                                TextButton(onClick = { selected = r.id; page = "reminder" }, enabled = !busy) { Text("Modify") }
                                TextButton(onClick = { scope.launch { report(vm.finishReminder(vehicle, r.id, false)) } }, enabled = !busy) { Text("Complete") }
                                TextButton(onClick = { scope.launch { report(vm.finishReminder(vehicle, r.id, true)) } }, enabled = !busy) { Text("Cancel") }
                            }
                        }
                    }
                    Text("Expiry information is user-entered and has no insurer or government verification.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        deleting?.let { id ->
            val service = section == "services"
            AlertDialog(onDismissRequest = { deleting = null }, title = { Text(if (service) "Delete service record?" else "Delete expense?") },
                text = { Text(if (service) "A linked expense will be preserved as a standalone expense. The service and its associated reading will be removed when no other record needs it."
                    else "The expense will be removed. Any linked service will remain without a cost.") },
                confirmButton = { TextButton(onClick = {
                    deleting = null
                    scope.launch {
                        val result = if (service) vm.deleteService(vehicle, id) else vm.deleteExpense(vehicle, id)
                        if (report(result)) closePage()
                    }
                }, enabled = !busy) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
        }
    }
}

@Composable
private fun ServiceDescription(d: ServiceDraft) {
    Text("${d.category.title} · ${d.date}")
    d.description?.let { Text(it) }
    d.centre?.let { Text("Service centre $it") }
    d.odometer?.let { Text("Odometer ${it.toPlainString()} km") }
    d.cost?.let { Text("Cost ${it.currency} ${it.amount.toPlainString()}") }
    d.nextDate?.let { Text("Next service $it") }
    d.nextOdometer?.let { Text("Next service at ${it.toPlainString()} km") }
    d.notes?.let { Text(it) }
}

@Composable
private fun MaintenanceCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun Field(label: String, value: String, change: (String) -> Unit, numeric: Boolean = false) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text))
}

@Composable
private fun Select(label: String, current: String, options: List<Pair<String, String>>, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("$label · $current") }
        DropdownMenu(expanded, { expanded = false }) {
            options.forEach { (id, title) -> DropdownMenuItem(text = { Text(title) }, onClick = { select(id); expanded = false }) }
        }
    }
}

private fun date(value: String) = runCatching { LocalDate.parse(value.trim()) }.getOrNull()
private fun decimal(value: String) = runCatching { BigDecimal(value.trim()) }.getOrNull()
private fun optional(value: String) = value.trim().takeIf { it.isNotEmpty() }

@Composable
private fun FormActions(busy: Boolean, cancel: () -> Unit, save: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = cancel, enabled = !busy) { Text("Cancel") }
        Button(onClick = save, enabled = !busy) { Text(if (busy) "Saving…" else "Save") }
    }
}

@Composable
private fun ServiceForm(d: ServiceDraft?, fuel: FuelType?, busy: Boolean, onCancel: () -> Unit, save: (ServiceDraft) -> Unit) {
    var day by rememberSaveable { mutableStateOf(d?.date?.toString() ?: LocalDate.now().toString()) }
    var category by rememberSaveable { mutableStateOf(d?.category ?: ServiceCategory.GENERAL) }
    var description by rememberSaveable { mutableStateOf(d?.description.orEmpty()) }
    var centre by rememberSaveable { mutableStateOf(d?.centre.orEmpty()) }
    var odo by rememberSaveable { mutableStateOf(d?.odometer?.toPlainString().orEmpty()) }
    var cost by rememberSaveable { mutableStateOf(d?.cost?.amount?.toPlainString().orEmpty()) }
    var currency by rememberSaveable { mutableStateOf(d?.cost?.currency ?: "INR") }
    var next by rememberSaveable { mutableStateOf(d?.nextDate?.toString().orEmpty()) }
    var nextOdo by rememberSaveable { mutableStateOf(d?.nextOdometer?.toPlainString().orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(d?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    Text(if (d == null) "Add service record" else "Edit service record", style = MaterialTheme.typography.headlineSmall)
    Field("Service date (YYYY-MM-DD)", day, { day = it })
    Select("Category", category.title, ServiceCategory.entries.filter { it.appliesTo(fuel) }.map { it.name to it.title }) { category = ServiceCategory.valueOf(it) }
    Field("Description (optional)", description, { description = it })
    Field("Service centre (optional)", centre, { centre = it })
    Field("Odometer km (optional)", odo, { odo = it }, true)
    Field("Maintenance cost (optional)", cost, { cost = it }, true)
    if (cost.isNotBlank()) Field("ISO currency", currency, { currency = it.uppercase(java.util.Locale.ROOT) })
    Field("Next service date (YYYY-MM-DD, optional)", next, { next = it })
    Field("Next service odometer km (optional)", nextOdo, { nextOdo = it }, true)
    Field("Notes (optional)", notes, { notes = it })
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    FormActions(busy, onCancel) {
        val parsedDay = date(day)
        val parsedNext = date(next)
        val parsedOdo = decimal(odo)
        val parsedNextOdo = decimal(nextOdo)
        val parsedCost = decimal(cost)
        if (parsedDay == null || next.isNotBlank() && parsedNext == null || odo.isNotBlank() && parsedOdo == null ||
            nextOdo.isNotBlank() && parsedNextOdo == null || cost.isNotBlank() && parsedCost == null) error = "Enter valid dates and numbers."
        else {
            val draft = ServiceDraft(parsedDay, category, optional(description), optional(centre), parsedOdo,
                parsedCost?.let { MoneyInput(it, currency.trim()) }, parsedNext, parsedNextOdo, optional(notes))
            if (!MaintenanceRules.validService(draft, fuel, LocalDate.now())) error = "Check service dates, thresholds, currency precision and amounts."
            else { error = null; save(draft) }
        }
    }
}

@Composable
private fun ExpenseForm(d: ExpenseDraft?, data: MaintenanceData, busy: Boolean, cancel: () -> Unit, save: (ExpenseDraft) -> Unit) {
    var day by rememberSaveable { mutableStateOf(d?.date?.toString() ?: LocalDate.now().toString()) }
    var category by rememberSaveable { mutableStateOf(d?.category ?: MaintenanceCategory.GENERAL) }
    var description by rememberSaveable { mutableStateOf(d?.description.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf(d?.money?.amount?.toPlainString().orEmpty()) }
    var currency by rememberSaveable { mutableStateOf(d?.money?.currency ?: "INR") }
    var service by rememberSaveable { mutableStateOf(d?.serviceId) }
    var notes by rememberSaveable { mutableStateOf(d?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    val links = data.services.filter { row -> data.expenses.none { it.draft.serviceId == row.id && it.draft != d } }
    Text(if (d == null) "Add maintenance expense" else "Edit maintenance expense", style = MaterialTheme.typography.headlineSmall)
    Field("Expense date (YYYY-MM-DD)", day, { day = it })
    Select("Category", category.title, MaintenanceCategory.entries.map { it.name to it.title }) { category = MaintenanceCategory.valueOf(it) }
    Field("Description", description, { description = it })
    Field("Amount", amount, { amount = it }, true)
    Field("ISO currency", currency, { currency = it.uppercase(java.util.Locale.ROOT) })
    Select("Service relationship", links.firstOrNull { it.id == service }?.let { "${it.draft.category.title} · ${it.draft.date}" } ?: "Standalone",
        listOf("" to "Standalone") + links.map { it.id to "${it.draft.category.title} · ${it.draft.date}" }) { service = it.takeIf(String::isNotEmpty) }
    Field("Notes (optional)", notes, { notes = it })
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    FormActions(busy, cancel) {
        val date = date(day); val value = decimal(amount)
        if (date == null || value == null) error = "Enter a valid date and amount."
        else {
            val draft = ExpenseDraft(date, category, description, MoneyInput(value, currency.trim()), service, optional(notes))
            if (!MaintenanceRules.validExpense(draft, LocalDate.now())) error = "Enter a description and a positive amount with valid currency precision."
            else { error = null; save(draft) }
        }
    }
}

@Composable
private fun ReminderForm(r: MaintenanceReminder, busy: Boolean, cancel: () -> Unit, save: (LocalDate?, BigDecimal?) -> Unit) {
    var day by rememberSaveable { mutableStateOf(r.date?.toString().orEmpty()) }
    var odo by rememberSaveable { mutableStateOf(r.odometer?.toPlainString().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    Text("Modify service reminder", style = MaterialTheme.typography.headlineSmall)
    Field("Due date (YYYY-MM-DD, optional)", day, { day = it })
    Field("Due odometer km (optional)", odo, { odo = it }, true)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    FormActions(busy, cancel) {
        val d = date(day); val km = decimal(odo)
        if (day.isNotBlank() && d == null || odo.isNotBlank() && km == null || d == null && km == null) error = "Enter at least one valid threshold."
        else { error = null; save(d, km) }
    }
}
