package com.gpaytracker.app.ui

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gpaytracker.app.data.AppSettings
import com.gpaytracker.app.data.Expense
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.ExpenseDatabase
import com.gpaytracker.app.data.MoneyUtils
import com.gpaytracker.app.data.TransactionType
import kotlinx.coroutines.launch

/**
 * Minimal, write-only overlay for adding an expense in 2 seconds from the
 * Quick Settings bar or Lock Screen (amount + category only).
 * Never reveals existing expenses or totals, so it is safe to open while locked.
 */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = ExpenseDatabase.getInstance(applicationContext)
        val settings = AppSettings.getInstance(applicationContext)

        // Allow launching directly over the lock screen for instant entry
        DisplayRefreshHelper.applyRefreshRate(this, settings.isHighRefreshRateEnabled())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        setContent {
            val themeMode by settings.themeMode.collectAsState()
            val defaultCategory by settings.defaultQuickAddCategory.collectAsState()
            TrackerTheme(themeMode = themeMode) {
                QuickAddSheet(
                    db = db,
                    initialCategory = defaultCategory,
                    onClose = { finish() }
                )
            }
        }
    }
}

@Composable
private fun QuickAddSheet(
    db: ExpenseDatabase,
    initialCategory: ExpenseCategory,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val context = androidx.compose.ui.platform.LocalContext.current

    var amountStr by remember { mutableStateOf("") }
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var isSaving by remember { mutableStateOf(false) }

    val amountPaise = remember(amountStr) { MoneyUtils.parseToPaise(amountStr) }
    val canSave = amountPaise != null && amountPaise > 0L && !isSaving

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150L)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
            // Ignore focus request timing edge cases
        }
    }

    fun submit() {
        val paise = amountPaise ?: return
        if (paise <= 0L || isSaving) return
        isSaving = true
        scope.launch {
            db.addExpenseAsync(
                Expense(
                    amountPaise = paise,
                    merchant = category.displayName,
                    category = category,
                    type = TransactionType.DEBIT,
                    source = "Quick Add",
                    rawText = "Quick Add (${category.displayName})",
                    timestampMillis = System.currentTimeMillis()
                ),
                deduplicate = false
            )
            Toast.makeText(
                context,
                "Saved ${MoneyUtils.formatInr(paise)} → ${category.displayName}",
                Toast.LENGTH_SHORT
            ).show()
            (context as? Activity)?.finish()
        }
    }

    BackHandler(enabled = isSaving) {
        // Wait for the in-flight DB insert to finish before closing.
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!isSaving) onClose() }
            )
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Add Expense",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = onClose, enabled = !isSaving) {
                        Text("Close")
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount (₹)") },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("20", "50", "100", "200", "500").forEach { quick ->
                        FilterChip(
                            selected = amountStr == quick,
                            onClick = { amountStr = quick },
                            label = { Text("₹$quick") }
                        )
                    }
                }

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = { submit() },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    val label = if (amountPaise != null && amountPaise > 0L) {
                        "Save ${MoneyUtils.formatInr(amountPaise)} → ${category.displayName}"
                    } else {
                        "Save Expense"
                    }
                    Text(label, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
