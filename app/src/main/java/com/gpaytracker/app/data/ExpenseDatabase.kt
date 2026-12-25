package com.gpaytracker.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.gpaytracker.app.parser.DuplicateMatcher
import com.gpaytracker.app.parser.ExpenseParser
import com.gpaytracker.app.widget.ExpenseWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ExpenseDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val appContext = context.applicationContext

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _rules = MutableStateFlow<List<CategoryRule>>(emptyList())
    val rules: StateFlow<List<CategoryRule>> = _rules.asStateFlow()

    private val lock = Any()

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_EXPENSES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount_paise INTEGER NOT NULL,
                merchant TEXT NOT NULL,
                category TEXT NOT NULL,
                type TEXT NOT NULL,
                source TEXT NOT NULL,
                raw_text TEXT NOT NULL,
                timestamp_millis INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_RULES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                keyword TEXT NOT NULL UNIQUE,
                category TEXT NOT NULL
            )
            """.trimIndent()
        )
        createBudgetsTable(db)
        seedDefaultRules(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            migrateV1ToV2(db)
        }
    }

    /**
     * Migrates v1 schema (`amount REAL`) to v2 schema:
     * - Replaces `amount REAL` with exact integer `amount_paise INTEGER` (ROUND(amount * 100)).
     * - Adds `note TEXT NOT NULL DEFAULT ''`.
     * - Creates `budgets` table for future monthly budgets.
     * - Ensures new default rules (like Dress) are seeded without removing user rules.
     */
    private fun migrateV1ToV2(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            db.execSQL(
                """
                CREATE TABLE ${TABLE_EXPENSES}_v2 (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    amount_paise INTEGER NOT NULL,
                    merchant TEXT NOT NULL,
                    category TEXT NOT NULL,
                    type TEXT NOT NULL,
                    source TEXT NOT NULL,
                    raw_text TEXT NOT NULL,
                    timestamp_millis INTEGER NOT NULL,
                    note TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO ${TABLE_EXPENSES}_v2 (
                    id, amount_paise, merchant, category, type, source, raw_text, timestamp_millis, note
                )
                SELECT
                    id,
                    CAST(ROUND(amount * 100.0) AS INTEGER),
                    merchant,
                    category,
                    type,
                    source,
                    raw_text,
                    timestamp_millis,
                    ''
                FROM $TABLE_EXPENSES
                """.trimIndent()
            )
            db.execSQL("DROP TABLE $TABLE_EXPENSES")
            db.execSQL("ALTER TABLE ${TABLE_EXPENSES}_v2 RENAME TO $TABLE_EXPENSES")
            createBudgetsTable(db)
            seedDefaultRules(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun createBudgetsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_BUDGETS (
                month_key TEXT PRIMARY KEY,
                limit_paise INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun seedDefaultRules(db: SQLiteDatabase) {
        for ((keyword, category) in DefaultRules.items) {
            val values = ContentValues().apply {
                put("keyword", keyword.lowercase(Locale.ROOT))
                put("category", category.name)
            }
            db.insertWithOnConflict(TABLE_RULES, null, values, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    // --- Coroutine (off main thread) API ---

    suspend fun refreshAllAsync() = withContext(Dispatchers.IO) {
        refreshAll()
    }

    suspend fun addExpenseAsync(expense: Expense, deduplicate: Boolean = true): Long =
        withContext(Dispatchers.IO) {
            addExpense(expense, deduplicate)
        }

    suspend fun updateExpenseCategoryAsync(id: Long, newCategory: ExpenseCategory) =
        withContext(Dispatchers.IO) {
            updateExpenseCategory(id, newCategory)
        }

    suspend fun deleteExpenseAsync(id: Long) = withContext(Dispatchers.IO) {
        deleteExpense(id)
    }

    suspend fun addRuleAndRetagAsync(keyword: String, category: ExpenseCategory): Int =
        withContext(Dispatchers.IO) {
            addRuleAndRetag(keyword, category)
        }

    suspend fun deleteRuleAsync(id: Long) = withContext(Dispatchers.IO) {
        deleteRule(id)
    }

    suspend fun parseAndSaveAsync(
        rawText: String,
        source: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): Expense? = withContext(Dispatchers.IO) {
        parseAndSave(rawText, source, timestampMillis)
    }

    suspend fun exportCsvAsync(): String = withContext(Dispatchers.IO) {
        exportCsv()
    }

    suspend fun importCsvAsync(csvContent: String): Int = withContext(Dispatchers.IO) {
        importCsv(csvContent)
    }

    suspend fun clearAllExpensesAsync() = withContext(Dispatchers.IO) {
        clearAllExpenses()
    }

    // --- Synchronous DB operations (call from background threads) ---

    fun refreshAll() {
        synchronized(lock) {
            _rules.value = loadRulesLocked()
            _expenses.value = loadExpensesLocked()
        }
    }

    private fun loadExpensesLocked(): List<Expense> {
        val list = mutableListOf<Expense>()
        readableDatabase.query(
            TABLE_EXPENSES,
            null,
            null,
            null,
            null,
            null,
            "timestamp_millis DESC, id DESC"
        ).use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow("id")
            val amountCol = cursor.getColumnIndexOrThrow("amount_paise")
            val merchantCol = cursor.getColumnIndexOrThrow("merchant")
            val catCol = cursor.getColumnIndexOrThrow("category")
            val typeCol = cursor.getColumnIndexOrThrow("type")
            val sourceCol = cursor.getColumnIndexOrThrow("source")
            val rawCol = cursor.getColumnIndexOrThrow("raw_text")
            val timeCol = cursor.getColumnIndexOrThrow("timestamp_millis")
            val noteCol = cursor.getColumnIndexOrThrow("note")

            while (cursor.moveToNext()) {
                list.add(
                    Expense(
                        id = cursor.getLong(idCol),
                        amountPaise = cursor.getLong(amountCol),
                        merchant = cursor.getString(merchantCol),
                        category = ExpenseCategory.fromName(cursor.getString(catCol)),
                        type = if (cursor.getString(typeCol) == TransactionType.CREDIT.name) {
                            TransactionType.CREDIT
                        } else {
                            TransactionType.DEBIT
                        },
                        source = cursor.getString(sourceCol),
                        rawText = cursor.getString(rawCol),
                        timestampMillis = cursor.getLong(timeCol),
                        note = cursor.getString(noteCol) ?: ""
                    )
                )
            }
        }
        return list
    }

    private fun loadRulesLocked(): List<CategoryRule> {
        val list = mutableListOf<CategoryRule>()
        readableDatabase.query(
            TABLE_RULES,
            null,
            null,
            null,
            null,
            null,
            "id DESC"
        ).use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow("id")
            val kwCol = cursor.getColumnIndexOrThrow("keyword")
            val catCol = cursor.getColumnIndexOrThrow("category")
            while (cursor.moveToNext()) {
                list.add(
                    CategoryRule(
                        id = cursor.getLong(idCol),
                        keyword = cursor.getString(kwCol),
                        category = ExpenseCategory.fromName(cursor.getString(catCol))
                    )
                )
            }
        }
        return list
    }

    fun getRulesSnapshot(): List<CategoryRule> = synchronized(lock) {
        loadRulesLocked()
    }

    fun getExpenseById(id: Long): Expense? = synchronized(lock) {
        readableDatabase.query(
            TABLE_EXPENSES,
            null,
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            Expense(
                id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                amountPaise = cursor.getLong(cursor.getColumnIndexOrThrow("amount_paise")),
                merchant = cursor.getString(cursor.getColumnIndexOrThrow("merchant")),
                category = ExpenseCategory.fromName(cursor.getString(cursor.getColumnIndexOrThrow("category"))),
                type = if (cursor.getString(cursor.getColumnIndexOrThrow("type")) == TransactionType.CREDIT.name) {
                    TransactionType.CREDIT
                } else {
                    TransactionType.DEBIT
                },
                source = cursor.getString(cursor.getColumnIndexOrThrow("source")),
                rawText = cursor.getString(cursor.getColumnIndexOrThrow("raw_text")),
                timestampMillis = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp_millis")),
                note = cursor.getString(cursor.getColumnIndexOrThrow("note")) ?: ""
            )
        }
    }

    fun addExpense(expense: Expense, deduplicate: Boolean = true): Long {
        val rowId = synchronized(lock) {
            if (deduplicate) {
                val windowStart = expense.timestampMillis - DuplicateMatcher.CROSS_SOURCE_WINDOW_MS
                val windowEnd = expense.timestampMillis + DuplicateMatcher.CROSS_SOURCE_WINDOW_MS
                val incoming = DuplicateMatcher.Candidate(
                    amountPaise = expense.amountPaise,
                    type = expense.type,
                    source = expense.source,
                    rawText = expense.rawText,
                    timestampMillis = expense.timestampMillis
                )
                val isDup = readableDatabase.query(
                    TABLE_EXPENSES,
                    arrayOf("amount_paise", "type", "source", "raw_text", "timestamp_millis"),
                    "type = ? AND timestamp_millis BETWEEN ? AND ?",
                    arrayOf(expense.type.name, windowStart.toString(), windowEnd.toString()),
                    null,
                    null,
                    null
                ).use { cursor ->
                    var found = false
                    while (cursor.moveToNext()) {
                        val existing = DuplicateMatcher.Candidate(
                            amountPaise = cursor.getLong(0),
                            type = if (cursor.getString(1) == TransactionType.CREDIT.name) {
                                TransactionType.CREDIT
                            } else {
                                TransactionType.DEBIT
                            },
                            source = cursor.getString(2),
                            rawText = cursor.getString(3),
                            timestampMillis = cursor.getLong(4)
                        )
                        if (DuplicateMatcher.isDuplicate(incoming, existing)) {
                            found = true
                            break
                        }
                    }
                    found
                }
                if (isDup) return -1L
            }

            val values = ContentValues().apply {
                put("amount_paise", expense.amountPaise)
                put("merchant", expense.merchant)
                put("category", expense.category.name)
                put("type", expense.type.name)
                put("source", expense.source)
                put("raw_text", expense.rawText)
                put("timestamp_millis", expense.timestampMillis)
                put("note", expense.note)
            }
            val id = writableDatabase.insert(TABLE_EXPENSES, null, values)
            _expenses.value = loadExpensesLocked()
            id
        }

        if (rowId > 0L) {
            ExpenseWidgetProvider.refreshAll(appContext)
        }
        return rowId
    }

    fun updateExpenseCategory(id: Long, newCategory: ExpenseCategory) {
        synchronized(lock) {
            val values = ContentValues().apply {
                put("category", newCategory.name)
            }
            writableDatabase.update(TABLE_EXPENSES, values, "id = ?", arrayOf(id.toString()))
            _expenses.value = loadExpensesLocked()
        }
        ExpenseWidgetProvider.refreshAll(appContext)
    }

    fun deleteExpense(id: Long) {
        synchronized(lock) {
            writableDatabase.delete(TABLE_EXPENSES, "id = ?", arrayOf(id.toString()))
            _expenses.value = loadExpensesLocked()
        }
        ExpenseWidgetProvider.refreshAll(appContext)
    }

    fun addRuleAndRetag(keyword: String, category: ExpenseCategory): Int {
        val clean = keyword.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return 0

        return synchronized(lock) {
            val values = ContentValues().apply {
                put("keyword", clean)
                put("category", category.name)
            }
            writableDatabase.insertWithOnConflict(TABLE_RULES, null, values, SQLiteDatabase.CONFLICT_REPLACE)

            val updatedRules = loadRulesLocked()
            val allExpenses = loadExpensesLocked()
            var updatedCount = 0

            writableDatabase.beginTransaction()
            try {
                for (exp in allExpenses) {
                    if (exp.type == TransactionType.DEBIT) {
                        val hay = "${exp.merchant} ${exp.rawText}".lowercase(Locale.ROOT)
                        if (hay.contains(clean) && exp.category != category) {
                            val cv = ContentValues().apply { put("category", category.name) }
                            writableDatabase.update(TABLE_EXPENSES, cv, "id = ?", arrayOf(exp.id.toString()))
                            updatedCount++
                        }
                    }
                }
                writableDatabase.setTransactionSuccessful()
            } finally {
                writableDatabase.endTransaction()
            }

            _rules.value = updatedRules
            _expenses.value = loadExpensesLocked()
            updatedCount
        }
    }

    fun deleteRule(id: Long) {
        synchronized(lock) {
            writableDatabase.delete(TABLE_RULES, "id = ?", arrayOf(id.toString()))
            _rules.value = loadRulesLocked()
        }
    }

    fun parseAndSave(rawText: String, source: String, timestampMillis: Long = System.currentTimeMillis()): Expense? {
        val currentRules = getRulesSnapshot()
        val parsed = ExpenseParser.parse(rawText, currentRules, source) ?: return null
        val expense = Expense(
            amountPaise = parsed.amountPaise,
            merchant = parsed.merchant,
            category = parsed.category,
            type = parsed.type,
            source = source,
            rawText = rawText.trim(),
            timestampMillis = timestampMillis
        )
        val rowId = addExpense(expense, deduplicate = true)
        return if (rowId > 0L) expense.copy(id = rowId) else null
    }

    /** Returns (todaySpentPaise, currentMonthSpentPaise) for debit transactions. */
    fun getWidgetTotalsPaise(): Pair<Long, Long> {
        val list = synchronized(lock) { loadExpensesLocked() }
        val now = Calendar.getInstance()
        val curYear = now.get(Calendar.YEAR)
        val curMonth = now.get(Calendar.MONTH)
        val curDay = now.get(Calendar.DAY_OF_YEAR)

        var today = 0L
        var month = 0L
        val cal = Calendar.getInstance()
        for (e in list) {
            if (e.type != TransactionType.DEBIT) continue
            cal.timeInMillis = e.timestampMillis
            if (cal.get(Calendar.YEAR) == curYear && cal.get(Calendar.MONTH) == curMonth) {
                month += e.amountPaise
                if (cal.get(Calendar.DAY_OF_YEAR) == curDay) {
                    today += e.amountPaise
                }
            }
        }
        return today to month
    }

    fun exportCsv(): String {
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine(CsvUtils.HEADER)
        val snapshot = synchronized(lock) { loadExpensesLocked() }
        for (e in snapshot) {
            val date = df.format(Date(e.timestampMillis))
            val noteText = e.note.ifBlank { e.rawText.replace('\n', ' ') }
            val fields = listOf(
                date,
                e.merchant,
                e.type.name,
                MoneyUtils.toPlainDecimal(e.amountPaise),
                e.category.displayName,
                e.source,
                noteText
            )
            sb.appendLine(fields.joinToString(",") { CsvUtils.escapeField(it) })
        }
        return sb.toString()
    }

    /**
     * Restores expenses from a CSV backup while skipping exact duplicates already stored.
     * Returns the number of newly inserted rows.
     */
    fun importCsv(csvContent: String): Int {
        val parsed = CsvUtils.parseExpenses(csvContent)
        if (parsed.isEmpty()) return 0

        val inserted = synchronized(lock) {
            val existingKeys = loadExpensesLocked().mapTo(HashSet()) {
                "${it.timestampMillis}|${it.amountPaise}|${it.type.name}|${it.merchant}"
            }
            var count = 0
            writableDatabase.beginTransaction()
            try {
                for (exp in parsed) {
                    val key = "${exp.timestampMillis}|${exp.amountPaise}|${exp.type.name}|${exp.merchant}"
                    if (!existingKeys.add(key)) continue
                    val values = ContentValues().apply {
                        put("amount_paise", exp.amountPaise)
                        put("merchant", exp.merchant)
                        put("category", exp.category.name)
                        put("type", exp.type.name)
                        put("source", exp.source)
                        put("raw_text", exp.rawText)
                        put("timestamp_millis", exp.timestampMillis)
                        put("note", exp.note)
                    }
                    if (writableDatabase.insert(TABLE_EXPENSES, null, values) > 0L) {
                        count++
                    }
                }
                writableDatabase.setTransactionSuccessful()
            } finally {
                writableDatabase.endTransaction()
            }
            _expenses.value = loadExpensesLocked()
            count
        }
        if (inserted > 0) {
            ExpenseWidgetProvider.refreshAll(appContext)
        }
        return inserted
    }

    fun clearAllExpenses() {
        synchronized(lock) {
            writableDatabase.delete(TABLE_EXPENSES, null, null)
            _expenses.value = emptyList()
        }
        ExpenseWidgetProvider.refreshAll(appContext)
    }

    companion object {
        private const val DB_NAME = "gpay_auto_tracker.db"
        private const val DB_VERSION = 2
        private const val TABLE_EXPENSES = "expenses"
        private const val TABLE_RULES = "category_rules"
        private const val TABLE_BUDGETS = "budgets"

        @Volatile
        private var INSTANCE: ExpenseDatabase? = null

        fun getInstance(context: Context): ExpenseDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: ExpenseDatabase(context.applicationContext).also { INSTANCE = it }
            }
    }
}
