package com.gpaytracker.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gpaytracker.app.data.AppSettings
import com.gpaytracker.app.data.CategoryRule
import com.gpaytracker.app.data.Expense
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.ExpenseDatabase
import com.gpaytracker.app.data.MoneyUtils
import com.gpaytracker.app.data.ThemeMode
import com.gpaytracker.app.data.TransactionType
import com.gpaytracker.app.parser.ExpenseParser
import com.gpaytracker.app.service.CaptureNotifier
import com.gpaytracker.app.service.QuickAddNotificationHelper
import com.gpaytracker.app.service.UpiNotificationListener
import com.gpaytracker.app.widget.ExpenseWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale("en", "IN"))
    return sdf.format(Date(millis))
}

private fun formatMonthYear(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale("en", "IN")).format(cal.time)
}

private fun isInMonth(millis: Long, year: Int, monthZeroBased: Int): Boolean {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
}

private fun isToday(millis: Long): Boolean {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    db: ExpenseDatabase,
    settings: AppSettings,
    pendingExpenseId: Long?,
    onPendingExpenseHandled: () -> Unit,
    onLeavingForSystemUi: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val expenses by db.expenses.collectAsState()
    val rules by db.rules.collectAsState()
    val themeMode by settings.themeMode.collectAsState()
    val highRefreshRateEnabled by settings.highRefreshRateEnabled.collectAsState()
    val listenAllApps by settings.listenAllApps.collectAsState()
    val captureAlertsEnabled by settings.captureAlertsEnabled.collectAsState()
    val appLockEnabled by settings.appLockEnabled.collectAsState()
    val quickAddShortcutEnabled by settings.quickAddShortcutEnabled.collectAsState()
    val defaultQuickAddCategory by settings.defaultQuickAddCategory.collectAsState()
    val privacyModeEnabled by settings.privacyModeEnabled.collectAsState()
    val monthlyBudgetPaise by settings.monthlyBudgetPaise.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var notifEnabled by remember { mutableStateOf(UpiNotificationListener.isNotificationAccessEnabled(context)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }

    // Month switcher state (default: current month)
    val todayCal = remember { Calendar.getInstance() }
    val currentYear = todayCal.get(Calendar.YEAR)
    val currentMonth = todayCal.get(Calendar.MONTH)
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }

    // CSV Backup Restore launcher (no storage permission needed)
    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (content.isNullOrBlank()) {
                    Toast.makeText(context, "Selected file is empty", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val added = db.importCsvAsync(content)
                Toast.makeText(
                    context,
                    if (added > 0) "Imported $added expense(s)" else "No new expenses found in CSV",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Permission launcher for Android 13+ category pop-up & Quick Add shortcut notifications
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            settings.setCaptureAlertsEnabled(true)
            if (settings.isQuickAddShortcutEnabled()) {
                QuickAddNotificationHelper.show(context)
            }
            Toast.makeText(context, "Notifications enabled", Toast.LENGTH_SHORT).show()
        } else {
            settings.setCaptureAlertsEnabled(false)
            settings.setQuickAddShortcutEnabled(false)
            QuickAddNotificationHelper.hide(context)
            Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    // Handle deep link from instant category pop-up notification
    LaunchedEffect(pendingExpenseId, expenses) {
        if (pendingExpenseId != null) {
            val target = expenses.firstOrNull { it.id == pendingExpenseId }
            if (target != null) {
                editingExpense = target
                onPendingExpenseHandled()
            }
        }
    }

    // Load DB & re-check notification access off main thread on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifEnabled = UpiNotificationListener.isNotificationAccessEnabled(context)
                scope.launch { db.refreshAllAsync() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (selectedTab) {
                            0 -> "Expense"
                            1 -> "History"
                            2 -> "Category Rules"
                            else -> "Settings"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    if (selectedTab == 0 || selectedTab == 1) {
                        IconButton(onClick = {
                            onLeavingForSystemUi()
                            scope.launch { shareCsvExport(context, db) }
                        }) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = "Export CSV")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Outlined.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Outlined.History, contentDescription = "History") },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.AutoMirrored.Outlined.Rule, contentDescription = "Rules") },
                    label = { Text("Rules") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 1) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Expense")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> HomeTab(
                    expenses = expenses,
                    selectedYear = selectedYear,
                    selectedMonth = selectedMonth,
                    isCurrentMonth = selectedYear == currentYear && selectedMonth == currentMonth,
                    monthlyBudgetPaise = monthlyBudgetPaise,
                    privacyModeEnabled = privacyModeEnabled,
                    onPrevMonth = {
                        if (selectedMonth == 0) {
                            selectedMonth = 11
                            selectedYear -= 1
                        } else {
                            selectedMonth -= 1
                        }
                    },
                    onNextMonth = {
                        if (!(selectedYear == currentYear && selectedMonth == currentMonth)) {
                            if (selectedMonth == 11) {
                                selectedMonth = 0
                                selectedYear += 1
                            } else {
                                selectedMonth += 1
                            }
                        }
                    },
                    notifEnabled = notifEnabled,
                    onEnableAccess = {
                        onLeavingForSystemUi()
                        openNotificationSettings(context)
                    },
                    onExpenseClick = { editingExpense = it },
                    onSeeAll = { selectedTab = 1 }
                )
                1 -> HistoryTab(
                    expenses = expenses,
                    onExpenseClick = { editingExpense = it }
                )
                2 -> RulesTab(
                    rules = rules,
                    onAddRule = { kw, cat ->
                        scope.launch {
                            val updated = db.addRuleAndRetagAsync(kw, cat)
                            val msg = if (updated > 0) {
                                "Rule saved · Re-tagged $updated expense(s)"
                            } else {
                                "Rule saved for future expenses"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDeleteRule = { rule ->
                        scope.launch { db.deleteRuleAsync(rule.id) }
                    }
                )
                3 -> SettingsTab(
                    themeMode = themeMode,
                    onThemeChange = { settings.setThemeMode(it) },
                    highRefreshRateEnabled = highRefreshRateEnabled,
                    onToggleHighRefreshRate = { enabled ->
                        settings.setHighRefreshRateEnabled(enabled)
                        (context as? FragmentActivity)?.let {
                            DisplayRefreshHelper.applyRefreshRate(it, enabled)
                        }
                    },
                    monthlyBudgetPaise = monthlyBudgetPaise,
                    onSaveMonthlyBudget = { paise ->
                        settings.setMonthlyBudgetPaise(paise)
                        Toast.makeText(
                            context,
                            if (paise > 0L) "Monthly budget set to ${MoneyUtils.formatInr(paise)}" else "Monthly budget cleared",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    notifEnabled = notifEnabled,
                    onManageNotifAccess = {
                        onLeavingForSystemUi()
                        openNotificationSettings(context)
                    },
                    onOpenAppInfo = {
                        onLeavingForSystemUi()
                        openAppInfoSettings(context)
                    },
                    listenAllApps = listenAllApps,
                    onToggleListenAll = { settings.setListenAllApps(it) },
                    captureAlertsEnabled = captureAlertsEnabled,
                    onToggleCaptureAlerts = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                onLeavingForSystemUi()
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                return@SettingsTab
                            }
                        }
                        settings.setCaptureAlertsEnabled(enabled)
                    },
                    quickAddShortcutEnabled = quickAddShortcutEnabled,
                    onToggleQuickAddShortcut = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                settings.setQuickAddShortcutEnabled(true)
                                onLeavingForSystemUi()
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                return@SettingsTab
                            }
                        }
                        settings.setQuickAddShortcutEnabled(enabled)
                        QuickAddNotificationHelper.sync(context, enabled)
                    },
                    defaultQuickAddCategory = defaultQuickAddCategory,
                    onChangeDefaultQuickAddCategory = { cat ->
                        settings.setDefaultQuickAddCategory(cat)
                        Toast.makeText(context, "Quick Add defaults to ${cat.displayName}", Toast.LENGTH_SHORT).show()
                    },
                    appLockEnabled = appLockEnabled,
                    onToggleAppLock = { enabled ->
                        if (enabled && !BiometricHelper.canAuthenticate(context)) {
                            Toast.makeText(
                                context,
                                "Set up fingerprint or screen lock on your phone first",
                                Toast.LENGTH_LONG
                            ).show()
                            return@SettingsTab
                        }
                        val activity = context as? FragmentActivity
                        if (enabled && activity != null) {
                            BiometricHelper.authenticate(
                                activity = activity,
                                title = "Enable App Lock",
                                subtitle = "Confirm to protect your expenses",
                                onStart = { onLeavingForSystemUi() },
                                onSuccess = {
                                    settings.setAppLockEnabled(true)
                                    Toast.makeText(context, "App Lock enabled", Toast.LENGTH_SHORT).show()
                                },
                                onError = { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            )
                        } else {
                            settings.setAppLockEnabled(enabled)
                        }
                    },
                    privacyModeEnabled = privacyModeEnabled,
                    onTogglePrivacyMode = { enabled ->
                        settings.setPrivacyModeEnabled(enabled)
                        scope.launch(Dispatchers.IO) {
                            ExpenseWidgetProvider.refreshAll(context)
                        }
                    },
                    onExportCsv = {
                        onLeavingForSystemUi()
                        scope.launch { shareCsvExport(context, db) }
                    },
                    onImportCsv = {
                        onLeavingForSystemUi()
                        importCsvLauncher.launch(arrayOf("text/*", "text/csv", "application/csv"))
                    },
                    onClearAllExpenses = {
                        scope.launch {
                            db.clearAllExpensesAsync()
                            Toast.makeText(context, "All expenses deleted", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRefreshWidget = {
                        scope.launch(Dispatchers.IO) {
                            ExpenseWidgetProvider.refreshAll(context)
                        }
                        Toast.makeText(context, "Home widget refreshed", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        AddExpenseDialog(
            rules = rules,
            onDismiss = { showAddDialog = false },
            onAddManual = { amountPaise, merchant, type, category, source ->
                showAddDialog = false
                scope.launch {
                    val id = db.addExpenseAsync(
                        Expense(
                            amountPaise = amountPaise,
                            merchant = merchant,
                            category = category,
                            type = type,
                            source = source,
                            rawText = merchant,
                            timestampMillis = System.currentTimeMillis()
                        ),
                        deduplicate = false
                    )
                    if (id > 0L) {
                        val prefix = if (type == TransactionType.CREDIT) {
                            if (source == "Cash") "Cash In" else "Received"
                        } else {
                            if (source == "Cash") "Cash Out" else "Saved"
                        }
                        Toast.makeText(
                            context,
                            "$prefix ${MoneyUtils.formatInr(amountPaise)} → ${category.displayName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onAddFromNotification = { rawText ->
                scope.launch {
                    val saved = db.parseAndSaveAsync(rawText, source = "Test")
                    if (saved != null) {
                        showAddDialog = false
                        if (settings.isCaptureAlertsEnabled()) {
                            CaptureNotifier.showCaptured(context, saved)
                        }
                        Toast.makeText(
                            context,
                            "Saved ${MoneyUtils.formatInr(saved.amountPaise)} (${saved.merchant}) → ${saved.category.displayName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            "Could not detect an expense. Try: Paid ₹250 to Zomato",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    editingExpense?.let { exp ->
        EditExpenseDialog(
            expense = exp,
            onDismiss = { editingExpense = null },
            onUpdateCategory = { newCat, rememberRule ->
                editingExpense = null
                scope.launch {
                    db.updateExpenseCategoryAsync(exp.id, newCat)
                    if (rememberRule && exp.type == TransactionType.DEBIT) {
                        db.addRuleAndRetagAsync(exp.merchant, newCat)
                        Toast.makeText(
                            context,
                            "Always tagging \"${exp.merchant}\" as ${newCat.displayName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(context, "Updated to ${newCat.displayName}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDelete = {
                editingExpense = null
                scope.launch {
                    db.deleteExpenseAsync(exp.id)
                    Toast.makeText(context, "Expense deleted", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
private fun HomeTab(
    expenses: List<Expense>,
    selectedYear: Int,
    selectedMonth: Int,
    isCurrentMonth: Boolean,
    monthlyBudgetPaise: Long,
    privacyModeEnabled: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    notifEnabled: Boolean,
    onEnableAccess: () -> Unit,
    onExpenseClick: (Expense) -> Unit,
    onSeeAll: () -> Unit
) {
    fun formatAmt(paise: Long): String = if (privacyModeEnabled) "₹••••" else MoneyUtils.formatInr(paise)

    val monthExpenses = remember(expenses, selectedYear, selectedMonth) {
        expenses.filter { isInMonth(it.timestampMillis, selectedYear, selectedMonth) }
    }
    val totalSpentPaise = remember(monthExpenses) {
        monthExpenses.filter { it.type == TransactionType.DEBIT }.sumOf { it.amountPaise }
    }
    val totalReceivedPaise = remember(monthExpenses) {
        monthExpenses.filter { it.type == TransactionType.CREDIT }.sumOf { it.amountPaise }
    }
    val todaySpentPaise = remember(expenses) {
        expenses.filter { it.type == TransactionType.DEBIT && isToday(it.timestampMillis) }.sumOf { it.amountPaise }
    }
    val cashInPaise = remember(monthExpenses) {
        monthExpenses.filter { it.source.equals("Cash", ignoreCase = true) && it.type == TransactionType.CREDIT }
            .sumOf { it.amountPaise }
    }
    val cashOutPaise = remember(monthExpenses) {
        monthExpenses.filter { it.source.equals("Cash", ignoreCase = true) && it.type == TransactionType.DEBIT }
            .sumOf { it.amountPaise }
    }
    val hasCash = cashInPaise > 0L || cashOutPaise > 0L
    val categoryTotals = remember(monthExpenses) {
        monthExpenses
            .filter { it.type == TransactionType.DEBIT }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountPaise } }
            .entries
            .sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Notification Access Status Banner
        item {
            if (!notifEnabled) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Turn on Auto-Track",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "Allow notification access so Expense automatically logs UPI, bank, and SMS payment alerts offline on your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(onClick = onEnableAccess) {
                            Text("Enable Notification Access")
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF059669).copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Auto-tracking active · Private & offline",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF059669),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Monthly Summary Card with Month Switcher
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onPrevMonth, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = formatMonthYear(selectedYear, selectedMonth),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onNextMonth,
                            enabled = !isCurrentMonth,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month")
                        }
                    }

                    Column {
                        Text(
                            text = if (isCurrentMonth) "Spent this month" else "Total spent",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatAmt(totalSpentPaise),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (monthlyBudgetPaise > 0L && isCurrentMonth) {
                        val budgetRatio = (totalSpentPaise.toDouble() / monthlyBudgetPaise.toDouble()).toFloat()
                        val barColor = when {
                            budgetRatio >= 1f -> MaterialTheme.colorScheme.error
                            budgetRatio >= 0.8f -> Color(0xFFD97706)
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val pct = (budgetRatio * 100f).toInt()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Monthly Budget ($pct%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barColor,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${formatAmt(totalSpentPaise)} / ${formatAmt(monthlyBudgetPaise)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { budgetRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Received",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatAmt(totalReceivedPaise),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF059669),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isCurrentMonth) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    formatAmt(todaySpentPaise),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Transactions",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${monthExpenses.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (hasCash) {
                        val netCash = cashInPaise - cashOutPaise
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Cash In ${formatAmt(cashInPaise)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF059669),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Cash Out ${formatAmt(cashOutPaise)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Net ${formatAmt(netCash)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Breakdown
        if (categoryTotals.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Top Categories",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        categoryTotals.take(5).forEach { (category, amountPaise) ->
                            val ratio = if (totalSpentPaise > 0L) {
                                (amountPaise.toDouble() / totalSpentPaise.toDouble()).toFloat()
                            } else {
                                0f
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        category.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "${formatAmt(amountPaise)} (${(ratio * 100).toInt()}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = category.color,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Month Expenses Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isCurrentMonth) "Recent Expenses" else "Expenses",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (expenses.isNotEmpty()) {
                    TextButton(onClick = onSeeAll) {
                        Text("See all")
                    }
                }
            }
        }

        if (monthExpenses.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            if (isCurrentMonth) "No expenses yet" else "No expenses in this month",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (isCurrentMonth) {
                                "Make a UPI payment with Auto-Track on, or tap + to add/test a notification."
                            } else {
                                "Use the arrows above to switch months."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(monthExpenses.take(8), key = { it.id }) { expense ->
                ExpenseRow(expense = expense, onClick = { onExpenseClick(expense) })
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun HistoryTab(
    expenses: List<Expense>,
    onExpenseClick: (Expense) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var selectedSource by remember { mutableStateOf("All") } // "All", "Cash", "UPI / Bank"

    val filtered = remember(expenses, query, selectedCategory, selectedSource) {
        expenses.filter { exp ->
            val isCash = exp.source.equals("Cash", ignoreCase = true)
            val matchesSource = when (selectedSource) {
                "Cash" -> isCash
                "UPI / Bank" -> !isCash
                else -> true
            }
            val matchesCat = selectedCategory == null || exp.category == selectedCategory
            val q = query.trim().lowercase(Locale.ROOT)
            val matchesQuery = q.isEmpty() ||
                exp.merchant.lowercase(Locale.ROOT).contains(q) ||
                exp.category.displayName.lowercase(Locale.ROOT).contains(q) ||
                exp.source.lowercase(Locale.ROOT).contains(q)
            matchesSource && matchesCat && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            placeholder = { Text("Search merchant, cash, or app...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Cash", "UPI / Bank").forEach { src ->
                FilterChip(
                    selected = selectedSource == src,
                    onClick = { selectedSource = src },
                    label = { Text(src) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All") }
            )
            ExpenseCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.displayName) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No matching expenses",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { expense ->
                    ExpenseRow(expense = expense, onClick = { onExpenseClick(expense) })
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RulesTab(
    rules: List<CategoryRule>,
    onAddRule: (String, ExpenseCategory) -> Unit,
    onDeleteRule: (CategoryRule) -> Unit
) {
    var keyword by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Auto-Category Rule",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Keyword (e.g. chai, gym, dmart)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCat.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.displayName) },
                                    onClick = {
                                        selectedCat = cat
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (keyword.isNotBlank()) {
                                onAddRule(keyword.trim(), selectedCat)
                                keyword = ""
                            }
                        },
                        enabled = keyword.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Rule & Re-tag")
                    }
                }
            }
        }

        item {
            Text(
                "Active Rules (${rules.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(rules, key = { it.id }) { rule ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(rule.category.color)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                rule.keyword,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                rule.category.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onDeleteRule(rule) }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete rule",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    highRefreshRateEnabled: Boolean,
    onToggleHighRefreshRate: (Boolean) -> Unit,
    monthlyBudgetPaise: Long,
    onSaveMonthlyBudget: (Long) -> Unit,
    notifEnabled: Boolean,
    onManageNotifAccess: () -> Unit,
    onOpenAppInfo: () -> Unit,
    listenAllApps: Boolean,
    onToggleListenAll: (Boolean) -> Unit,
    captureAlertsEnabled: Boolean,
    onToggleCaptureAlerts: (Boolean) -> Unit,
    quickAddShortcutEnabled: Boolean,
    onToggleQuickAddShortcut: (Boolean) -> Unit,
    defaultQuickAddCategory: ExpenseCategory,
    onChangeDefaultQuickAddCategory: (ExpenseCategory) -> Unit,
    appLockEnabled: Boolean,
    onToggleAppLock: (Boolean) -> Unit,
    privacyModeEnabled: Boolean,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onClearAllExpenses: () -> Unit,
    onRefreshWidget: () -> Unit
) {
    val context = LocalContext.current
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Appearance & Display
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Appearance & Display",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingSwitchRow(
                        title = "Smooth 120Hz display",
                        subtitle = "Turn off to use system default refresh rate and save battery",
                        checked = highRefreshRateEnabled,
                        onCheckedChange = onToggleHighRefreshRate
                    )
                }
            }
        }

        // Monthly Budget
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Monthly Budget",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (monthlyBudgetPaise > 0L) {
                                    "Limit: ${MoneyUtils.formatInr(monthlyBudgetPaise)} / month"
                                } else {
                                    "No monthly limit set"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { showBudgetDialog = true }) {
                            Text(if (monthlyBudgetPaise > 0L) "Edit" else "Set")
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(500_000L, 1_000_000L, 1_500_000L, 2_500_000L).forEach { preset ->
                            FilterChip(
                                selected = monthlyBudgetPaise == preset,
                                onClick = { onSaveMonthlyBudget(preset) },
                                label = { Text(MoneyUtils.formatInr(preset)) }
                            )
                        }
                        if (monthlyBudgetPaise > 0L) {
                            FilterChip(
                                selected = false,
                                onClick = { onSaveMonthlyBudget(0L) },
                                label = { Text("Off") }
                            )
                        }
                    }
                }
            }
        }

        // Auto-Tracking
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Auto-Tracking",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SettingSwitchRow(
                        title = "Capture bank & SMS alerts",
                        subtitle = "Only bank & SMS apps — chat apps like WhatsApp are blocked",
                        checked = listenAllApps,
                        onCheckedChange = onToggleListenAll
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingSwitchRow(
                        title = "Instant category pop-up",
                        subtitle = "Pops up after each payment asking Food, Grocery, Dress, or more",
                        checked = captureAlertsEnabled,
                        onCheckedChange = onToggleCaptureAlerts
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingSwitchRow(
                        title = "Quick Add button (Lock Screen & Quick Bar)",
                        subtitle = "Keeps a tiny button ready for amount + category only. You can also add the \"Add Expense\" tile to Quick Settings.",
                        checked = quickAddShortcutEnabled,
                        onCheckedChange = onToggleQuickAddShortcut
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Default Quick Add category",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                                FilterChip(
                                    selected = defaultQuickAddCategory == cat,
                                    onClick = { onChangeDefaultQuickAddCategory(cat) },
                                    label = { Text(cat.displayName) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onManageNotifAccess,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (notifEnabled) "Notif Access" else "Enable Access")
                        }
                        OutlinedButton(
                            onClick = onOpenAppInfo,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Battery / Info")
                        }
                    }
                }
            }
        }

        // Security & Privacy
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Security & Privacy",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SettingSwitchRow(
                        title = "App Lock (Fingerprint / PIN)",
                        subtitle = "Require fingerprint, face, or screen lock when opening Expense",
                        checked = appLockEnabled,
                        onCheckedChange = onToggleAppLock
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingSwitchRow(
                        title = "Hide amounts (Privacy Mode)",
                        subtitle = "Masks totals as ₹•••• on the Home screen and Home widget",
                        checked = privacyModeEnabled,
                        onCheckedChange = onTogglePrivacyMode
                    )
                }
            }
        }

        // Data, Backup & Widget
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Data, Backup & Widget",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "To add the widget: long-press your home screen → Widgets → Expense.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onExportCsv,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export CSV")
                        }
                        OutlinedButton(
                            onClick = onImportCsv,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Import CSV")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRefreshWidget,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Refresh Widget")
                        }
                        TextButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear Data", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Updates
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Updates",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Open the latest GitHub release to download newer APKs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { openLatestRelease(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Check for updates")
                    }
                }
            }
        }

        item {
            Text(
                text = "Expense v1.5.0 · Private & offline",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (showBudgetDialog) {
        var input by remember {
            mutableStateOf(if (monthlyBudgetPaise > 0L) (monthlyBudgetPaise / 100L).toString() else "")
        }
        val parsedPaise = MoneyUtils.parseToPaise(input)
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Monthly Budget") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Limit (₹ per month)") },
                    placeholder = { Text("e.g. 15000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveMonthlyBudget(parsedPaise ?: 0L)
                        showBudgetDialog = false
                    },
                    enabled = input.isBlank() || (parsedPaise != null && parsedPaise > 0L)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row {
                    if (monthlyBudgetPaise > 0L) {
                        TextButton(onClick = {
                            onSaveMonthlyBudget(0L)
                            showBudgetDialog = false
                        }) {
                            Text("Remove")
                        }
                    }
                    TextButton(onClick = { showBudgetDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all expenses?") },
            text = {
                Text(
                    "This permanently deletes all saved transactions on this phone. Export a CSV backup first if you want to keep them."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showClearConfirm = false
                    onClearAllExpenses()
                }) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    onClick: () -> Unit
) {
    val isCredit = expense.type == TransactionType.CREDIT
    val amountText = (if (isCredit) "+" else "−") + MoneyUtils.formatInr(expense.amountPaise)
    val amountColor = if (isCredit) Color(0xFF059669) else MaterialTheme.colorScheme.onSurface

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(expense.category.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = expense.category.displayName.take(1),
                        style = MaterialTheme.typography.titleSmall,
                        color = expense.category.color,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.merchant,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${expense.category.displayName} · ${expense.source} · ${formatDate(expense.timestampMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = amountText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun AddExpenseDialog(
    rules: List<CategoryRule>,
    onDismiss: () -> Unit,
    onAddManual: (Long, String, TransactionType, ExpenseCategory, String) -> Unit,
    onAddFromNotification: (String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Cash / Manual, 1 = Paste Alert
    var isCash by remember { mutableStateOf(true) }
    var notifText by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.DEBIT) }
    var category by remember { mutableStateOf(ExpenseCategory.FOOD) }

    val preview = remember(notifText, rules) {
        if (notifText.isBlank()) null else ExpenseParser.parse(notifText, rules, "Test")
    }
    val manualPaise = remember(amountStr) { MoneyUtils.parseToPaise(amountStr) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = mode) {
                    Tab(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        text = { Text("Cash / Manual") }
                    )
                    Tab(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        text = { Text("Paste Alert") }
                    )
                }

                if (mode == 0) {
                    // Payment source: Cash vs Bank/Other
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isCash,
                            onClick = { isCash = true },
                            label = { Text("Cash") }
                        )
                        FilterChip(
                            selected = !isCash,
                            onClick = { isCash = false },
                            label = { Text("Bank / Other") }
                        )
                    }

                    // Direction: Outgoing vs Incoming
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == TransactionType.DEBIT,
                            onClick = {
                                type = TransactionType.DEBIT
                                if (category == ExpenseCategory.INCOME) category = ExpenseCategory.FOOD
                            },
                            label = { Text(if (isCash) "Cash Out" else "Expense") }
                        )
                        FilterChip(
                            selected = type == TransactionType.CREDIT,
                            onClick = {
                                type = TransactionType.CREDIT
                                category = ExpenseCategory.INCOME
                            },
                            label = { Text(if (isCash) "Cash In" else "Received") }
                        )
                    }

                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (isCash) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("50", "100", "200", "500").forEach { quick ->
                                FilterChip(
                                    selected = amountStr == quick,
                                    onClick = { amountStr = quick },
                                    label = { Text("₹$quick") }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        label = {
                            Text(
                                when {
                                    isCash && type == TransactionType.CREDIT -> "From whom / note"
                                    isCash -> "What for / note"
                                    else -> "Merchant / Note"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (type == TransactionType.DEBIT) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.displayName) }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = notifText,
                        onValueChange = { notifText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("UPI notification or bank SMS") },
                        placeholder = { Text("Paid ₹340 to Zomato via UPI") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (preview != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${MoneyUtils.formatInr(preview.amountPaise)} · ${preview.merchant} → ${preview.category.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Paid ₹340 to Zomato via UPI",
                            "Sent ₹685 to Blinkit",
                            "Paid ₹999 to Zudio (₹100 discount applied)"
                        ).forEach { sample ->
                            FilterChip(
                                selected = false,
                                onClick = { notifText = sample },
                                label = { Text(sample.take(20) + "…") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (mode == 1) {
                        onAddFromNotification(notifText)
                    } else if (manualPaise != null && manualPaise > 0L) {
                        val source = if (isCash) "Cash" else "Manual"
                        val cleanMerchant = merchant.trim().ifEmpty {
                            when {
                                isCash && type == TransactionType.CREDIT -> "Cash received"
                                isCash -> "Cash spent"
                                type == TransactionType.CREDIT -> "Received"
                                else -> "Expense"
                            }
                        }
                        onAddManual(manualPaise, cleanMerchant, type, category, source)
                    }
                },
                enabled = if (mode == 1) notifText.isNotBlank() else (manualPaise ?: 0L) > 0L
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditExpenseDialog(
    expense: Expense,
    onDismiss: () -> Unit,
    onUpdateCategory: (ExpenseCategory, Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var selectedCat by remember(expense.id) { mutableStateOf(expense.category) }
    var rememberRule by remember(expense.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(expense.merchant, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${MoneyUtils.formatInr(expense.amountPaise)} · ${expense.source} · ${formatDate(expense.timestampMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                if (expense.type == TransactionType.DEBIT && selectedCat != expense.category) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Always use for \"${expense.merchant}\"",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = rememberRule, onCheckedChange = { rememberRule = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onUpdateCategory(selectedCat, rememberRule) }) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun openAppInfoSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open app settings", Toast.LENGTH_SHORT).show()
    }
}

private fun openLatestRelease(context: Context) {
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://github.com/jawadchatgpt007-beep/gpay-auto-tracker/releases/latest")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
    }
}

private suspend fun shareCsvExport(context: Context, db: ExpenseDatabase) {
    try {
        val csv = db.exportCsvAsync()
        val uri = withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "expense_export.csv")
            file.writeText(csv)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Expense Export")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export expenses CSV"))
    } catch (e: Exception) {
        Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
