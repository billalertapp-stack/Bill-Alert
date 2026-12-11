package uk.ac.tees.mad.billalert.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import uk.ac.tees.mad.billalert.BuildConfig
import uk.ac.tees.mad.billalert.data.model.Bill
import uk.ac.tees.mad.billalert.data.model.BillCategory
import uk.ac.tees.mad.billalert.notification.BillReminderWorker
import uk.ac.tees.mad.billalert.ui.theme.BillAlertTheme
import uk.ac.tees.mad.billalert.ui.viewmodel.SettingsUiState
import uk.ac.tees.mad.billalert.ui.viewmodel.SettingsViewModel
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@Composable
fun SettingsScreen(
    onLogout: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadPreferences(context) }
    LaunchedEffect(uiState.isLoggedOut) { if (uiState.isLoggedOut) onLogout() }

    SettingsContent(
        uiState         = uiState,
        onToggleNotif   = { viewModel.toggleNotifications(context, it) },
        onClearCache    = { viewModel.clearLocalCache(context) },
        onLogout        = viewModel::logout,
        onNavigateBack  = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onToggleNotif: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onLogout: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showCacheDialog  by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sign Out") },
            text  = { Text("Are you sure you want to sign out?") },
            confirmButton = {
                Button(
                    onClick = { showLogoutDialog = false; onLogout() },
                    colors  = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Sign Out") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLogoutDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCacheDialog) {
        AlertDialog(
            onDismissRequest = { showCacheDialog = false },
            title = { Text("Clear Cache") },
            text  = { Text("This will remove locally saved preferences. Bill data in Supabase will not be affected.") },
            confirmButton = {
                Button(onClick = { showCacheDialog = false; onClearCache() }) { Text("Clear") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCacheDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Preferences",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            // Notifications toggle
            SettingsSwitchItem(
                icon    = Icons.Default.Notifications,
                title   = "Push Notifications",
                subtitle= "Receive bill due-date reminders",
                checked = uiState.notificationsEnabled,
                onToggle= onToggleNotif
            )

            Divider()

            Text(
                "Data",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp, top = 8.dp)
            )

            // Clear cache
            SettingsClickItem(
                icon     = Icons.Default.DeleteSweep,
                title    = "Clear Local Cache",
                subtitle = "Remove locally stored preferences",
                onClick  = { showCacheDialog = true }
            )

            Divider()

            Text(
                "Account",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp, top = 8.dp)
            )

            Divider()

            // Temporary debug button in SettingsContent (remove before submission)
            if (BuildConfig.DEBUG) {
                Button(onClick = {
                    val testBill = Bill(
                        id = "test-123",
                        userId = "",
                        title = "Test Electricity Bill",
                        category = BillCategory.ELECTRICITY,
                        amount = 1200.0,
                        dueDate = LocalDate.now().plusDays(1).toString(),
                        reminderDays = 0,  // 0 days before = fires today
                        isPaid = false
                    )
                    // Schedule with 10 second delay for testing
                    val data = workDataOf(
                        BillReminderWorker.KEY_BILL_TITLE  to testBill.title,
                        BillReminderWorker.KEY_BILL_AMOUNT to testBill.amount,
                        BillReminderWorker.KEY_DUE_DATE    to testBill.dueDate,
                        BillReminderWorker.KEY_BILL_ID     to testBill.id
                    )
                    val request = OneTimeWorkRequestBuilder<BillReminderWorker>()
                        .setInitialDelay(10, TimeUnit.SECONDS)
                        .setInputData(data)
                        .build()
                    WorkManager.getInstance(context).enqueue(request)
                }) {
                    Text("Test Notification (10s)")
                }
            }

            // Logout
            SettingsClickItem(
                icon     = Icons.Default.Logout,
                title    = "Sign Out",
                subtitle = "You will be redirected to the sign-in screen",
                tint     = MaterialTheme.colorScheme.error,
                onClick  = { showLogoutDialog = true }
            )
        }
    }
}

@Composable
fun SettingsSwitchItem(
    icon: ImageVector, title: String, subtitle: String,
    checked: Boolean, onToggle: (Boolean) -> Unit
) {
    Card(
        shape  = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
            Switch(checked = checked, onCheckedChange = onToggle)
        }
    }
}

@Composable
fun SettingsClickItem(
    icon: ImageVector, title: String, subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape   = RoundedCornerShape(14.dp),
        colors  = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = tint)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = tint)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    BillAlertTheme {
        SettingsContent(
            uiState        = SettingsUiState(notificationsEnabled = true),
            onToggleNotif  = {}, onClearCache = {}, onLogout = {}, onNavigateBack = {}
        )
    }
}