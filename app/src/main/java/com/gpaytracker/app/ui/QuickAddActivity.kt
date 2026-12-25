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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gpaytracker.app.data.AppSettings
import com.gpaytracker.app.data.Expense
import com.gpaytracker.app.data.ExpenseCategory
import com.gpaytracker.app.data.ExpenseDatabase
import com.gpaytracker.app.data.MoneyUtils
import com.gpaytracker.app.data.TransactionType
import kotlinx.coroutines.delay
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
    val context = LocalContext.current

    var amountStr by remember { mutableStateOf("") }
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var isSaving by remember { mutableStateOf(false) }

    val amountPaise = remember(amountStr) { MoneyUtils.parseToPaise(amountStr) }
    val canSave = amountPaise != null && amountPaise > 0L && !isSaving

    LaunchedEffect(Unit) {
        delay(150L)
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
                "Saved ${MoneyUtils.formatInr(paise)} · ${category.displayName}",
                Toast.LENGTH_SHORT
            ).show()
            (context as? Activity)?.finish()
        }
    }

    BackHandler(enabled = isSaving) {}

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!isSaving) onClose() }
            )
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Subtle sheet drag indicator
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUICK ADD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onClose,
                        enabled = !isSaving,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Minimal centered hero amount input
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = "₹",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Normal
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(contentAlignment = Alignment.Center) {
                        if (amountStr.isEmpty()) {
                            Text(
                                text = "0",
                                fontSize = 44.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        BasicTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 44.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                            modifier = Modifier
                                .width(180.dp)
                                .focusRequester(focusRequester)
                        )
                    }
                }

                // Quick amount pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("20", "50", "100", "200", "500").forEach { quick ->
                        val selected = amountStr == quick
                        Surface(
                            onClick = { amountStr = quick },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Text(
                                text = "₹$quick",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Icon + Label category pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.filter { it != ExpenseCategory.INCOME }.forEach { cat ->
                        val selected = category == cat
                        val accent = CategoryVisuals.accent(cat)
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = CategoryVisuals.icon(cat),
                                    contentDescription = null,
                                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { submit() },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(top = 2.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    val label = if (amountPaise != null && amountPaise > 0L) {
                        "Save ${MoneyUtils.formatInr(amountPaise)}"
                    } else {
                        "Save Expense"
                    }
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
