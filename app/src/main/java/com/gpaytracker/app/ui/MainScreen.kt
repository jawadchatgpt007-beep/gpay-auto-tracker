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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.max

private fun formatTime(millis: Long): String =
    SimpleDateFormat("hh:mm a", Locale("en", "IN")).format(Date(millis))

private fun formatDateAndTime(millis: Long): String =
    SimpleDateFormat("dd MMM, hh:mm a", Locale("en", "IN")).format(Date(millis))

private fun formatMonthYear(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale("en", "IN")).format(cal.time)
}

private fun formatDayHeader(millis: Long): String {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return when {
        now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR) -> "Today"
        now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - cal.get(Calendar.DAY_OF_YEAR) == 1 -> "Yesterday"
        else -> SimpleDateFormat("dd MMM yyyy", Locale("en", "IN")).format(cal.time)
    }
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

private fun daysRemainingInMonth(): Int {
    val now = Calendar.getInstance()
    val maxDay = now.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = now.get(Calendar.DAY_OF_MONTH)
    return max(1, maxDay - today + 1)
}

@Composable
private fun positiveAccent(): Color {
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    return if (isDark) AppPalette.PositiveDark else AppPalette.PositiveLight
}

@Composable
private fun warningAccent(): Color {
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    return if (isDark) AppPalette.WarningDark else AppPalette.WarningLight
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

    val todayCal = remember { Calendar.getInstance() }
    val currentYear = todayCal.get(Calendar.YEAR)
    val currentMonth = todayCal.get(Calendar.MONTH)
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }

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

    LaunchedEffect(pendingExpenseId, expenses) {
        if (pendingExpenseId != null) {
            val target = expenses.firstOrNull { it.id == pendingExpenseId }
            if (target != null) {
                editingExpense = target
                onPendingExpenseHandled()
            }
        }
    }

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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (selectedTab) {
                                0 -> "Expense"
                                1 -> "Activity"
                                2 -> "Rules"
                                else -> "Settings"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (selectedTab == 0 && notifEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(positiveAccent())
                            )
                        }
                    }
                },
                actions = {
                    if (selectedTab == 0 || selectedTab == 1) {
                        IconButton(onClick = {
                            onLeavingForSystemUi()
                            scope.launch { shareCsvExport(context, db) }
                        }) {
                            Icon(
                                Icons.Outlined.FileDownload,
                                contentDescription = "Export CSV",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.75.dp)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    val itemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Outlined.Home, contentDescription = "Home") },
                        label = { Text("Home", style = MaterialTheme.typography.labelMedium) },
                        colors = itemColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Outlined.History, contentDescription = "Activity") },
                        label = { Text("Activity", style = MaterialTheme.typography.labelMedium) },
                        colors = itemColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.AutoMirrored.Outlined.Rule, contentDescription = "Rules") },
                        label = { Text("Rules", style = MaterialTheme.typography.labelMedium) },
                        colors = itemColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
                        label = { Text("Settings", style = MaterialTheme.typography.labelMedium) },
                        colors = itemColors
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 1) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 4.dp
                    )
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add transaction")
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
                1 -> ActivityTab(
                    expenses = expenses,
                    onExpenseClick = { editingExpense = it }
                )
                2 -> RulesTab(
                    rules = rules,
                    onAddRule = { kw, cat ->
                        scope.launch {
                            val updated = db.addRuleAndRetagAsync(kw, cat)
                            val msg = if (updated > 0) {
                                "Saved · Re-tagged $updated item(s)"
                            } else {
                                "Rule saved"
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
                            if (paise > 0L) "Budget set to ${MoneyUtils.formatInr(paise)}" else "Budget cleared",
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
                        Toast.makeText(context, "Quick Add default: ${cat.displayName}", Toast.LENGTH_SHORT).show()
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
                        Toast.makeText(context, "Widget refreshed", Toast.LENGTH_SHORT).show()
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
                            "$prefix ${MoneyUtils.formatInr(amountPaise)} · ${category.displayName}",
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
                            "Saved ${MoneyUtils.formatInr(saved.amountPaise)} · ${saved.category.displayName}",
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
                        Toast.makeText(context, "Moved to ${newCat.displayName}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDelete = {
                editingExpense = null
                scope.launch {
                    db.deleteExpenseAsync(exp.id)
                    Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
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
    val positive = positiveAccent()
    val warning = warningAccent()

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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Gentle onboarding banner only when notification access is missing
        if (!notifEnabled) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Turn on auto-track",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "Logs UPI & bank alerts offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Surface(
                            onClick = onEnableAccess,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                "Allow",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Calm editorial hero spending block
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Month pill selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCurrentMonth) "SPENT THIS MONTH" else "TOTAL SPENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(onClick = onPrevMonth, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    Icons.Outlined.ChevronLeft,
                                    contentDescription = "Previous month",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatMonthYear(selectedYear, selectedMonth),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = onNextMonth,
                                enabled = !isCurrentMonth,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    contentDescription = "Next month",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isCurrentMonth) {
                                        MaterialTheme.colorScheme.outline
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                // Hero total figure
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = formatAmt(totalSpentPaise),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (monthlyBudgetPaise > 0L && isCurrentMonth) {
                        val ratio = (totalSpentPaise.toDouble() / monthlyBudgetPaise.toDouble()).toFloat()
                        val remainingPaise = monthlyBudgetPaise - totalSpentPaise
                        val barColor = when {
                            ratio >= 1f -> MaterialTheme.colorScheme.error
                            ratio >= 0.8f -> warning
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val dailySafe = if (remainingPaise > 0L) remainingPaise / daysRemainingInMonth() else 0L

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(barColor)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (remainingPaise >= 0L) {
                                        "${formatAmt(dailySafe)}/day left"
                                    } else {
                                        "${formatAmt(-remainingPaise)} over budget"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = barColor,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "of ${formatAmt(monthlyBudgetPaise)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Hairline 3-stat strip
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatCell(
                                label = "Received",
                                value = formatAmt(totalReceivedPaise),
                                valueColor = positive,
                                modifier = Modifier.weight(1f)
                            )
                            VerticalHairline()
                            if (isCurrentMonth) {
                                StatCell(
                                    label = "Today",
                                    value = formatAmt(todaySpentPaise),
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalHairline()
                            }
                            StatCell(
                                label = "Entries",
                                value = "${monthExpenses.size}",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (hasCash) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                thickness = 0.75.dp
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Cash In  ${formatAmt(cashInPaise)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = positive,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "Out  ${formatAmt(cashOutPaise)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Net  ${formatAmt(cashInPaise - cashOutPaise)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Donut ring breakdown card
        if (categoryTotals.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "BREAKDOWN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            CategoryDonutRing(
                                entries = categoryTotals.map { it.key to it.value },
                                totalPaise = totalSpentPaise,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(106.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                categoryTotals.take(4).forEach { (category, amountPaise) ->
                                    val pct = if (totalSpentPaise > 0L) {
                                        ((amountPaise * 100L) / totalSpentPaise).toInt()
                                    } else {
                                        0
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(CategoryVisuals.accent(category))
                                            )
                                            Text(
                                                text = category.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (privacyModeEnabled) "$pct%" else formatAmt(amountPaise),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCurrentMonth) "RECENT" else "TRANSACTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (expenses.isNotEmpty()) {
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSeeAll)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (monthExpenses.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            if (isCurrentMonth) "Nothing logged yet" else "No entries this month",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (isCurrentMonth) {
                                "Payments will appear automatically, or tap + to add cash."
                            } else {
                                "Switch months using the arrows above."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                val recent = monthExpenses.take(7)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        recent.forEachIndexed { idx, expense ->
                            MinimalExpenseRow(
                                expense = expense,
                                showDate = true,
                                privacyMasked = privacyModeEnabled,
                                onClick = { onExpenseClick(expense) }
                            )
                            if (idx < recent.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    thickness = 0.75.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VerticalHairline() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun CategoryDonutRing(
    entries: List<Pair<ExpenseCategory, Long>>,
    totalPaise: Long,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 10.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            if (totalPaise > 0L) {
                var startAngle = -90f
                val gap = if (entries.size > 1) 4f else 0f
                entries.forEach { (cat, value) ->
                    val sweep = (value.toFloat() / totalPaise.toFloat()) * 360f
                    val drawSweep = (sweep - gap).coerceAtLeast(1.5f)
                    drawArc(
                        color = CategoryVisuals.accent(cat),
                        startAngle = startAngle + gap / 2f,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${entries.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (entries.size == 1) "cat" else "cats",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ActivityTab(
    expenses: List<Expense>,
    onExpenseClick: (Expense) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var selectedSource by remember { mutableStateOf("All") }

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

    // Group chronologically by day header while keeping latest-first order
    val groupedByDay = remember(filtered) {
        val map = LinkedHashMap<String, MutableList<Expense>>()
        filtered.forEach { exp ->
            val label = formatDayHeader(exp.timestampMillis)
            map.getOrPut(label) { mutableListOf() }.add(exp)
        }
        map.entries.toList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Minimal search field
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            placeholder = {
                Text(
                    "Search merchant, cash, app...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        // Single calm source + category pill strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("All", "Cash", "UPI / Bank").forEach { src ->
                MinimalPill(
                    text = src,
                    selected = selectedSource == src,
                    onClick = { selectedSource = src }
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            MinimalPill(
                text = "All cats",
                selected = selectedCategory == null,
                onClick = { selectedCategory = null }
            )
            ExpenseCategory.entries.forEach { cat ->
                MinimalPill(
                    text = cat.displayName,
                    icon = CategoryVisuals.icon(cat),
                    accentColor = CategoryVisuals.accent(cat),
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                )
            }
        }

        if (groupedByDay.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No matching entries",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(groupedByDay, key = { _, entry -> entry.key }) { _, (dayLabel, items) ->
                    val daySpent = items.filter { it.type == TransactionType.DEBIT }.sumOf { it.amountPaise }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dayLabel.uppercase(Locale.ROOT),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (daySpent > 0L) {
                                Text(
                                    text = MoneyUtils.formatInr(daySpent),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column {
                                items.forEachIndexed { idx, expense ->
                                    MinimalExpenseRow(
                                        expense = expense,
                                        showDate = false,
                                        privacyMasked = false,
                                        onClick = { onExpenseClick(expense) }
                                    )
                                    if (idx < items.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            thickness = 0.75.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(84.dp)) }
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "NEW RULE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Keyword (e.g. chai, gym, dmart)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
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
                            leadingIcon = {
                                Icon(
                                    CategoryVisuals.icon(selectedCat),
                                    contentDescription = null,
                                    tint = CategoryVisuals.accent(selectedCat),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            CategoryVisuals.icon(cat),
                                            contentDescription = null,
                                            tint = CategoryVisuals.accent(cat),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save & Re-tag", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Text(
                text = "ACTIVE RULES (${rules.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    rules.forEachIndexed { idx, rule ->
                        val accent = CategoryVisuals.accent(rule.category)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        CategoryVisuals.icon(rule.category),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        rule.keyword,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        rule.category.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteRule(rule) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete rule",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (idx < rules.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                                thickness = 0.75.dp
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // APPEARANCE
        item {
            SettingsGroup(title = "APPEARANCE") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        MinimalPill(
                            text = mode.label,
                            selected = themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            modifier = Modifier.weight(1f),
                            centerText = true
                        )
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Outlined.Speed,
                    title = "Smooth 120Hz display",
                    subtitle = "Max refresh rate (off saves battery)",
                    checked = highRefreshRateEnabled,
                    onCheckedChange = onToggleHighRefreshRate
                )
            }
        }

        // BUDGET
        item {
            SettingsGroup(title = "BUDGET") {
                SettingsActionRow(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "Monthly limit",
                    subtitle = if (monthlyBudgetPaise > 0L) {
                        MoneyUtils.formatInr(monthlyBudgetPaise)
                    } else {
                        "Not set"
                    },
                    trailingText = if (monthlyBudgetPaise > 0L) "Edit" else "Set",
                    onClick = { showBudgetDialog = true }
                )
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(500_000L, 1_000_000L, 1_500_000L, 2_500_000L).forEach { preset ->
                        MinimalPill(
                            text = MoneyUtils.formatInr(preset),
                            selected = monthlyBudgetPaise == preset,
                            onClick = { onSaveMonthlyBudget(preset) }
                        )
                    }
                    if (monthlyBudgetPaise > 0L) {
                        MinimalPill(
                            text = "Off",
                            selected = false,
                            onClick = { onSaveMonthlyBudget(0L) }
                        )
                    }
                }
            }
        }

        // AUTO-TRACKING
        item {
            SettingsGroup(title = "AUTO-TRACKING") {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Sms,
                    title = "Bank & SMS alerts",
                    subtitle = "Chat apps like WhatsApp stay blocked",
                    checked = listenAllApps,
                    onCheckedChange = onToggleListenAll
                )
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "Instant category pop-up",
                    subtitle = "Pick Food, Grocery, Dress after paying",
                    checked = captureAlertsEnabled,
                    onCheckedChange = onToggleCaptureAlerts
                )
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Outlined.Add,
                    title = "Quick Add shortcut",
                    subtitle = "Lock screen & quick bar button",
                    checked = quickAddShortcutEnabled,
                    onCheckedChange = onToggleQuickAddShortcut
                )
                SettingsDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Default Quick Add category",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                            MinimalPill(
                                text = cat.displayName,
                                icon = CategoryVisuals.icon(cat),
                                accentColor = CategoryVisuals.accent(cat),
                                selected = defaultQuickAddCategory == cat,
                                onClick = { onChangeDefaultQuickAddCategory(cat) }
                            )
                        }
                    }
                }
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Notification access",
                    subtitle = if (notifEnabled) "Active" else "Permission needed",
                    onClick = onManageNotifAccess
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = "Background battery",
                    subtitle = "Set Unrestricted on Samsung One UI",
                    onClick = onOpenAppInfo
                )
            }
        }

        // PRIVACY & SECURITY
        item {
            SettingsGroup(title = "PRIVACY & SECURITY") {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Lock,
                    title = "App Lock",
                    subtitle = "Fingerprint, face, or screen lock",
                    checked = appLockEnabled,
                    onCheckedChange = onToggleAppLock
                )
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Outlined.VisibilityOff,
                    title = "Hide amounts",
                    subtitle = "Masks totals as ₹•••• on Home & widget",
                    checked = privacyModeEnabled,
                    onCheckedChange = onTogglePrivacyMode
                )
            }
        }

        // BACKUP & DATA
        item {
            SettingsGroup(title = "DATA & BACKUP") {
                SettingsActionRow(
                    icon = Icons.Outlined.FileDownload,
                    title = "Export CSV",
                    subtitle = "Save or share a spreadsheet backup",
                    onClick = onExportCsv
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.FileUpload,
                    title = "Import CSV",
                    subtitle = "Restore entries from a backup file",
                    onClick = onImportCsv
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.Widgets,
                    title = "Refresh home widget",
                    subtitle = "Long-press home screen → Widgets → Expense",
                    onClick = onRefreshWidget
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Clear all data",
                    subtitle = "Permanently deletes all entries",
                    titleColor = MaterialTheme.colorScheme.error,
                    iconTint = MaterialTheme.colorScheme.error,
                    onClick = { showClearConfirm = true }
                )
            }
        }

        // UPDATES
        item {
            SettingsGroup(title = "UPDATES") {
                SettingsActionRow(
                    icon = Icons.Outlined.SystemUpdate,
                    title = "Check for updates",
                    subtitle = "Expense v1.6.0 · Private & offline",
                    onClick = { openLatestRelease(context) }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showBudgetDialog) {
        var input by remember {
            mutableStateOf(if (monthlyBudgetPaise > 0L) (monthlyBudgetPaise / 100L).toString() else "")
        }
        val parsedPaise = MoneyUtils.parseToPaise(input)
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Monthly budget") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Limit (₹ per month)") },
                    placeholder = { Text("e.g. 15000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveMonthlyBudget(parsedPaise ?: 0L)
                        showBudgetDialog = false
                    },
                    enabled = input.isBlank() || (parsedPaise != null && parsedPaise > 0L),
                    shape = RoundedCornerShape(12.dp)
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
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Clear all expenses?") },
            text = {
                Text(
                    "This permanently deletes every saved transaction on this phone. Export a CSV backup first if you want to keep them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllExpenses()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Delete all")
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
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 54.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
        thickness = 0.75.dp
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = titleColor
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailingText != null) {
            Text(
                trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MinimalPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    centerText: Boolean = false
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor.copy(alpha = 0.14f) else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centerText) Arrangement.Center else Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MinimalExpenseRow(
    expense: Expense,
    showDate: Boolean,
    privacyMasked: Boolean,
    onClick: () -> Unit
) {
    val isCredit = expense.type == TransactionType.CREDIT
    val accent = CategoryVisuals.accent(expense.category)
    val positive = positiveAccent()
    val amountText = if (privacyMasked) {
        "••••"
    } else {
        (if (isCredit) "+" else "−") + MoneyUtils.formatInr(expense.amountPaise)
    }
    val amountColor = if (isCredit) positive else MaterialTheme.colorScheme.onSurface
    val timeLabel = if (showDate) formatDateAndTime(expense.timestampMillis) else formatTime(expense.timestampMillis)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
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
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryVisuals.icon(expense.category),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.merchant,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${expense.source} · $timeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = amountText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = amountColor
        )
    }
}

@Composable
private fun AddExpenseDialog(
    rules: List<CategoryRule>,
    onDismiss: () -> Unit,
    onAddManual: (Long, String, TransactionType, ExpenseCategory, String) -> Unit,
    onAddFromNotification: (String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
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
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add entry", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabRow(
                    selectedTabIndex = mode,
                    containerColor = Color.Transparent
                ) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MinimalPill(
                            text = "Cash",
                            selected = isCash,
                            onClick = { isCash = true }
                        )
                        MinimalPill(
                            text = "Bank / Other",
                            selected = !isCash,
                            onClick = { isCash = false }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MinimalPill(
                            text = if (isCash) "Cash Out" else "Expense",
                            selected = type == TransactionType.DEBIT,
                            onClick = {
                                type = TransactionType.DEBIT
                                if (category == ExpenseCategory.INCOME) category = ExpenseCategory.FOOD
                            }
                        )
                        MinimalPill(
                            text = if (isCash) "Cash In" else "Received",
                            accentColor = positiveAccent(),
                            selected = type == TransactionType.CREDIT,
                            onClick = {
                                type = TransactionType.CREDIT
                                category = ExpenseCategory.INCOME
                            }
                        )
                    }

                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (isCash) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("50", "100", "200", "500").forEach { quick ->
                                MinimalPill(
                                    text = "₹$quick",
                                    selected = amountStr == quick,
                                    onClick = { amountStr = quick }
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
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (type == TransactionType.DEBIT) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                                MinimalPill(
                                    text = cat.displayName,
                                    icon = CategoryVisuals.icon(cat),
                                    accentColor = CategoryVisuals.accent(cat),
                                    selected = category == cat,
                                    onClick = { category = cat }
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
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (preview != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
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
                            MinimalPill(
                                text = sample.take(18) + "…",
                                selected = false,
                                onClick = { notifText = sample }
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
                enabled = if (mode == 1) notifText.isNotBlank() else (manualPaise ?: 0L) > 0L,
                shape = RoundedCornerShape(12.dp)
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
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                expense.merchant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${MoneyUtils.formatInr(expense.amountPaise)} · ${expense.source} · ${formatDateAndTime(expense.timestampMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        MinimalPill(
                            text = cat.displayName,
                            icon = CategoryVisuals.icon(cat),
                            accentColor = CategoryVisuals.accent(cat),
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat }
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
            Button(
                onClick = { onUpdateCategory(selectedCat, rememberRule) },
                shape = RoundedCornerShape(12.dp)
            ) {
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
