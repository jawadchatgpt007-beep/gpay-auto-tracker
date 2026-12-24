package com.gpaytracker.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.gpaytracker.app.parser.DuplicateMatcher
import com.gpaytracker.app.parser.ExpenseParser
import com.gpaytracker.app.widget.ExpenseWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    init {
        refreshAll()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_EXPENSES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount REAL NOT NULL,
                merchant TEXT NOT NULL,
                category TEXT NOT NULL,
                type TEXT NOT NULL,
                source TEXT NOT NULL,
                raw_text TEXT NOT NULL,
                timestamp_millis INTEGER NOT NULL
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
        seedDefaultRules(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future migrations go here
    }

    private fun seedDefaultRules(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            for ((keyword, category) in DefaultRules.items) {
                val values = ContentValues().apply {
                    put("keyword", keyword.lowercase(Locale.ROOT))
                    put("category", category.name)
                }
                db.insertWithOnConflict(TABLE_RULES, null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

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
            val amountCol = cursor.getColumnIndexOrThrow("amount")
            val merchantCol = cursor.getColumnIndexOrThrow("merchant")
            val catCol = cursor.getColumnIndexOrThrow("category")
            val typeCol = cursor.getColumnIndexOrThrow("type")
            val sourceCol = cursor.getColumnIndexOrThrow("source")
            val rawCol = cursor.getColumnIndexOrThrow("raw_text")
            val timeCol = cursor.getColumnIndexOrThrow("timestamp_millis")

            while (cursor.moveToNext()) {
                list.add(
                    Expense(
                        id = cursor.getLong(idCol),
                        amount = cursor.getDouble(amountCol),
                        merchant = cursor.getString(merchantCol),
                        category = ExpenseCategory.fromName(cursor.getString(catCol)),
                        type = if (cursor.getString(typeCol) == TransactionType.CREDIT.name) {
                            TransactionType.CREDIT
                        } else {
                            TransactionType.DEBIT
                        },
                        source = cursor.getString(sourceCol),
                        rawText = cursor.getString(rawCol),
                        timestampMillis = cursor.getLong(timeCol)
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

    /**
     * Inserts a new expense. Uses [DuplicateMatcher] to avoid merging back-to-back
     * identical payments from the same app while still filtering cross-source duplicates
     * (e.g., GPay + bank SMS arriving within 90s).
     */
    fun addExpense(expense: Expense, deduplicate: Boolean = true): Long {
        val rowId = synchronized(lock) {
            if (deduplicate) {
                val windowStart = expense.timestampMillis - DuplicateMatcher.CROSS_SOURCE_WINDOW_MS
                val windowEnd = expense.timestampMillis + DuplicateMatcher.CROSS_SOURCE_WINDOW_MS
                val incoming = DuplicateMatcher.Candidate(
                    amount = expense.amount,
                    type = expense.type,
                    source = expense.source,
                    rawText = expense.rawText,
                    timestampMillis = expense.timestampMillis
                )
                val isDup = readableDatabase.query(
                    TABLE_EXPENSES,
                    arrayOf("amount", "type", "source", "raw_text", "timestamp_millis"),
                    "type = ? AND timestamp_millis BETWEEN ? AND ?",
                    arrayOf(expense.type.name, windowStart.toString(), windowEnd.toString()),
                    null,
                    null,
                    null
                ).use { cursor ->
                    var found = false
                    while (cursor.moveToNext()) {
                        val existing = DuplicateMatcher.Candidate(
                            amount = cursor.getDouble(0),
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
                put("amount", expense.amount)
                put("merchant", expense.merchant)
                put("category", expense.category.name)
                put("type", expense.type.name)
                put("source", expense.source)
                put("raw_text", expense.rawText)
                put("timestamp_millis", expense.timestampMillis)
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

        val count = synchronized(lock) {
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
        return count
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
            amount = parsed.amount,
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

    /** Returns (todaySpent, currentMonthSpent) for debit transactions. */
    fun getWidgetTotals(): Pair<Double, Double> {
        val list = synchronized(lock) { loadExpensesLocked() }
        val now = Calendar.getInstance()
        val curYear = now.get(Calendar.YEAR)
        val curMonth = now.get(Calendar.MONTH)
        val curDay = now.get(Calendar.DAY_OF_YEAR)

        var today = 0.0
        var month = 0.0
        val cal = Calendar.getInstance()
        for (e in list) {
            if (e.type != TransactionType.DEBIT) continue
            cal.timeInMillis = e.timestampMillis
            if (cal.get(Calendar.YEAR) == curYear && cal.get(Calendar.MONTH) == curMonth) {
                month += e.amount
                if (cal.get(Calendar.DAY_OF_YEAR) == curDay) {
                    today += e.amount
                }
            }
        }
        return today to month
    }

    fun exportCsv(): String {
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Date,Merchant,Type,Amount,Category,Source,Note")
        val snapshot = _expenses.value
        for (e in snapshot) {
            val date = df.format(Date(e.timestampMillis))
            val fields = listOf(
                date,
                e.merchant,
                e.type.name,
                String.format(Locale.US, "%.2f", e.amount),
                e.category.displayName,
                e.source,
                e.rawText.replace('\n', ' ')
            )
            sb.appendLine(fields.joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" })
        }
        return sb.toString()
    }

    companion object {
        private const val DB_NAME = "gpay_auto_tracker.db"
        private const val DB_VERSION = 1
        private const val TABLE_EXPENSES = "expenses"
        private const val TABLE_RULES = "category_rules"

        @Volatile
        private var INSTANCE: ExpenseDatabase? = null

        fun getInstance(context: Context): ExpenseDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: ExpenseDatabase(context.applicationContext).also { INSTANCE = it }
            }
    }
}
