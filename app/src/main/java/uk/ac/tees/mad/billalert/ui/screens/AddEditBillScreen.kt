package uk.ac.tees.mad.billalert.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import uk.ac.tees.mad.billalert.data.model.BillCategory
import uk.ac.tees.mad.billalert.ui.theme.BillAlertTheme
import uk.ac.tees.mad.billalert.ui.viewmodel.AddEditBillViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AddEditBillScreen(
    billId: String?,
    onNavigateBack: () -> Unit,
    viewModel: AddEditBillViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val isEditMode = billId != null

    LaunchedEffect(billId) { viewModel.loadBill(billId) }

    LaunchedEffect(uiState.isSaved, uiState.isDeleted) {
        if (uiState.isSaved || uiState.isDeleted) onNavigateBack()
    }

    AddEditBillContent(
        isEditMode       = isEditMode,
        uiState          = uiState,
        onTitleChange    = viewModel::onTitleChange,
        onCategoryChange = viewModel::onCategoryChange,
        onAmountChange   = viewModel::onAmountChange,
        onDueDateChange  = viewModel::onDueDateChange,
        onReminderChange = viewModel::onReminderDaysChange,
        onSave           = { viewModel.saveBill(context, isEditMode) },
        onDelete         = viewModel::requestDelete,
        onDismissDelete  = viewModel::dismissDelete,
        onConfirmDelete  = { viewModel.confirmDelete(context) },
        onBack           = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditBillContent(
    isEditMode: Boolean,
    uiState: uk.ac.tees.mad.billalert.ui.viewmodel.AddEditUiState,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (BillCategory) -> Unit,
    onAmountChange: (String) -> Unit,
    onDueDateChange: (String) -> Unit,
    onReminderChange: (Int) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onBack: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    val bill = uiState.bill

    // Date picker state
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = runCatching {
            LocalDate.parse(bill.dueDate)
                .atStartOfDay()
                .toInstant(java.time.ZoneOffset.UTC)
                .toEpochMilli()
        }.getOrNull()
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDate()
                        onDueDateChange(date.toString())
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    // Delete confirmation dialog — spec requires "preview before delete"
    if (uiState.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete Bill", fontWeight = FontWeight.Bold) },
            text  = {
                Column {
                    Text("Are you sure you want to delete this bill?")
                    Spacer(Modifier.height(12.dp))
                    // Preview of bill being deleted
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(bill.title, fontWeight = FontWeight.SemiBold)
                            Text("₹%.2f · Due: ${bill.dueDate}".format(bill.amount))
                            Text(bill.category.displayName())
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDelete,
                    colors  = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismissDelete) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title  = { Text(if (isEditMode) "Edit Bill" else "Add Bill", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = {
                    if (isEditMode) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Title
            OutlinedTextField(
                value = bill.title,
                onValueChange = onTitleChange,
                label = { Text("Bill Title *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Category dropdown
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it }
            ) {
                OutlinedTextField(
                    value = "${bill.category.emoji()} ${bill.category.displayName()}",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    BillCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text("${cat.emoji()} ${cat.displayName()}") },
                            onClick = { onCategoryChange(cat); categoryExpanded = false }
                        )
                    }
                }
            }

            // Amount
            OutlinedTextField(
                value = if (bill.amount == 0.0) "" else bill.amount.toString(),
                onValueChange = onAmountChange,
                label = { Text("Amount (₹) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                prefix = { Text("₹") }
            )

            // Due date — calendar picker
            OutlinedTextField(
                value = bill.dueDate.ifBlank { "Select date" },
                onValueChange = {},
                readOnly = true,
                label = { Text("Due Date *") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, null)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Reminder days slider
            Column {
                Text(
                    "Remind me ${bill.reminderDays} day(s) before",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value    = bill.reminderDays.toFloat(),
                    onValueChange = { onReminderChange(it.toInt()) },
                    valueRange = 1f..14f,
                    steps    = 12,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1 day", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Text("14 days", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }

            // Error
            uiState.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick  = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape    = RoundedCornerShape(12.dp),
                enabled  = !uiState.isLoading
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (isEditMode) "Save Changes" else "Add Bill", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AddBillScreenPreview() {
    BillAlertTheme {
        AddEditBillContent(
            isEditMode       = false,
            uiState          = uk.ac.tees.mad.billalert.ui.viewmodel.AddEditUiState(),
            onTitleChange    = {}, onCategoryChange = {}, onAmountChange = {},
            onDueDateChange  = {}, onReminderChange = {}, onSave = {},
            onDelete         = {}, onDismissDelete = {}, onConfirmDelete = {}, onBack = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun EditBillScreenPreview() {
    BillAlertTheme {
        AddEditBillContent(
            isEditMode = true,
            uiState = uk.ac.tees.mad.billalert.ui.viewmodel.AddEditUiState(
                bill = uk.ac.tees.mad.billalert.data.model.Bill(
                    id = "1", title = "Electricity", category = BillCategory.ELECTRICITY,
                    amount = 1200.0, dueDate = "2025-07-10", reminderDays = 3
                )
            ),
            onTitleChange = {}, onCategoryChange = {}, onAmountChange = {},
            onDueDateChange = {}, onReminderChange = {}, onSave = {},
            onDelete = {}, onDismissDelete = {}, onConfirmDelete = {}, onBack = {}
        )
    }
}