package uk.ac.tees.mad.billalert.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import uk.ac.tees.mad.billalert.data.model.Bill
import uk.ac.tees.mad.billalert.data.model.BillCategory
import uk.ac.tees.mad.billalert.ui.components.BillCard
import uk.ac.tees.mad.billalert.ui.components.RequestNotificationPermission
import uk.ac.tees.mad.billalert.ui.theme.BillAlertTheme
import uk.ac.tees.mad.billalert.ui.viewmodel.HomeUiState
import uk.ac.tees.mad.billalert.ui.viewmodel.HomeViewModel
import java.time.LocalDate

@Composable
fun HomeScreen(
    onAddBill: () -> Unit,
    onEditBill: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    // Inside HomeScreen composable, replace LaunchedEffect:
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.init(context) }
    val uiState by viewModel.uiState.collectAsState()

    HomeContent(
        uiState              = uiState,
        onAddBill            = onAddBill,
        onEditBill           = onEditBill,
        onMarkPaid           = { id, paid -> viewModel.markPaid(id, paid) },
        onNavigateToSettings = onNavigateToSettings
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    uiState: HomeUiState,
    onAddBill: () -> Unit,
    onEditBill: (String) -> Unit,
    onMarkPaid: (String, Boolean) -> Unit,
    onNavigateToSettings: () -> Unit
) {

    RequestNotificationPermission()
    val tabs = listOf("All", "Pending", "Paid")
    var selectedTab by remember { mutableStateOf(0) }

    val filteredBills = when (selectedTab) {
        1    -> uiState.bills.filter { !it.isPaid }
        2    -> uiState.bills.filter { it.isPaid }
        else -> uiState.bills
    }

    val pendingCount = uiState.bills.count { !it.isPaid }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("BillAlert", fontWeight = FontWeight.Bold)
                        Text(
                            "$pendingCount pending",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddBill,
                containerColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Bill", tint = androidx.compose.ui.graphics.Color.White)
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->

        Column(modifier = Modifier.padding(padding)) {
            // Summary card
            if (uiState.bills.isNotEmpty()) {
                BillSummaryBanner(bills = uiState.bills)
            }

            // Filter tabs
            TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.background) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick  = { selectedTab = idx },
                        text     = { Text(label) }
                    )
                }
            }

            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                filteredBills.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No bills here 🎉", style = MaterialTheme.typography.bodyLarge)
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredBills, key = { it.id }) { bill ->
                            BillCard(
                                bill        = bill,
                                onEditClick = onEditBill,
                                onMarkPaid  = onMarkPaid
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BillSummaryBanner(bills: List<Bill>) {
    val total   = bills.filter { !it.isPaid }.sumOf { it.amount }
    val overdue = bills.count { !it.isPaid && LocalDate.parse(it.dueDate).isBefore(LocalDate.now()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape  = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Total Due", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodyMedium)
                Text("₹%.2f".format(total),
                    color = androidx.compose.ui.graphics.Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
            }
            if (overdue > 0) {
                Surface(shape = RoundedCornerShape(8.dp), color = androidx.compose.ui.graphics.Color(0xFFDC2626)) {
                    Text(
                        "$overdue Overdue",
                        color = androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    BillAlertTheme {
        HomeContent(
            uiState = HomeUiState(
                isLoading = false,
                bills = listOf(
                    Bill(id="1", title="Electricity", category=BillCategory.ELECTRICITY,
                        amount=1200.0, dueDate=LocalDate.now().plusDays(2).toString()),
                    Bill(id="2", title="Rent", category=BillCategory.RENT,
                        amount=15000.0, dueDate=LocalDate.now().minusDays(1).toString()),
                    Bill(id="3", title="Internet", category=BillCategory.INTERNET,
                        amount=999.0, dueDate=LocalDate.now().plusDays(8).toString(), isPaid=true),
                )
            ),
            onAddBill = {}, onEditBill = {}, onMarkPaid = { _, _ -> }, onNavigateToSettings = {}
        )
    }
}