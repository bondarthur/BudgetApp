package com.bondarthur.budgetapp.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Calendar

object Repo {

    private lateinit var db: Db
    private val ctx = MutableStateFlow(0)

    fun init(context: Context) {
        if (!this::db.isInitialized) db = Db(context.applicationContext)
    }

    fun bump() {
        ctx.value = ctx.value + 1
    }

    private fun cur(): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    // ---------- Categories ----------

    fun categories(): List<Category> {
        val out = mutableListOf<Category>()
        db.readableDatabase.rawQuery(
            "SELECT id, name, color_index, budget, sort FROM categories WHERE archived=0 ORDER BY sort, id", null
        ).use { c -> while (c.moveToNext()) out.add(catFrom(c)) }
        return out
    }

    private fun catFrom(c: Cursor) = Category(
        id = c.getLong(0), name = c.getString(1), colorIndex = c.getInt(2),
        budget = if (c.isNull(3)) null else c.getDouble(3), sort = c.getInt(4)
    )

    fun category(id: Long): Category? =
        db.readableDatabase.rawQuery(
            "SELECT id, name, color_index, budget, sort FROM categories WHERE id=?", arrayOf(id.toString())
        ).use { c -> if (c.moveToFirst()) catFrom(c) else null }

    fun addCategory(name: String, colorIndex: Int, budget: Double?): Long {
        val cv = ContentValues().apply {
            put("name", name)
            put("color_index", colorIndex)
            put("sort", System.nanoTime() % 100000)
            if (budget != null) put("budget", budget)
        }
        val id = db.writableDatabase.insert("categories", null, cv)
        bump()
        return id
    }

    fun setBudget(catId: Long, budget: Double?) {
        val cv = ContentValues()
        if (budget == null) cv.putNull("budget") else cv.put("budget", budget)
        db.writableDatabase.update("categories", cv, "id=?", arrayOf(catId.toString()))
        bump()
    }

    fun expenseCountForCategory(catId: Long): Int {
        db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM expenses WHERE category_id=?", arrayOf(catId.toString())
        ).use { c -> if (c.moveToFirst()) return c.getInt(0) }
        return 0
    }

    fun deleteCategory(catId: Long) {
        val d = db.writableDatabase
        d.delete("expenses", "category_id=?", arrayOf(catId.toString()))
        d.delete("recurring", "kind='expense' AND ref_id=?", arrayOf(catId.toString()))
        d.delete("categories", "id=?", arrayOf(catId.toString()))
        bump()
    }

    // ---------- Expenses ----------

    fun expensesBetween(fromTs: Long, toTs: Long): List<Expense> {
        val out = mutableListOf<Expense>()
        db.readableDatabase.rawQuery(
            "SELECT id, category_id, amount, ts, note, recurring_id FROM expenses " +
                "WHERE ts>=? AND ts<? ORDER BY ts DESC",
            arrayOf(fromTs.toString(), toTs.toString())
        ).use { c -> while (c.moveToNext()) out.add(expFrom(c)) }
        return out
    }

    fun expensesAll(): List<Expense> {
        val out = mutableListOf<Expense>()
        db.readableDatabase.rawQuery(
            "SELECT id, category_id, amount, ts, note, recurring_id FROM expenses ORDER BY ts", null
        ).use { c -> while (c.moveToNext()) out.add(expFrom(c)) }
        return out
    }

    private fun expFrom(c: Cursor) = Expense(
        id = c.getLong(0), categoryId = c.getLong(1), amount = c.getDouble(2),
        ts = c.getLong(3), note = c.getString(4), recurringId = if (c.isNull(5)) null else c.getLong(5)
    )

    fun addExpense(catId: Long, amount: Double, ts: Long, note: String, recurringId: Long? = null): Long {
        val cv = ContentValues().apply {
            put("category_id", catId); put("amount", amount); put("ts", ts)
            put("note", note); if (recurringId != null) put("recurring_id", recurringId)
        }
        val id = db.writableDatabase.insert("expenses", null, cv)
        bump()
        return id
    }

    fun updateExpense(exp: Expense) {
        val cv = ContentValues().apply {
            put("category_id", exp.categoryId); put("amount", exp.amount)
            put("ts", exp.ts); put("note", exp.note)
        }
        db.writableDatabase.update("expenses", cv, "id=?", arrayOf(exp.id.toString()))
        bump()
    }

    fun deleteExpense(id: Long) {
        db.writableDatabase.delete("expenses", "id=?", arrayOf(id.toString()))
        bump()
    }

    fun recentCategoryIds(days: Int, limit: Int): List<Long> {
        val from = System.currentTimeMillis() - days.toLong() * 24L * 3600_000L
        val out = mutableListOf<Long>()
        db.readableDatabase.rawQuery(
            "SELECT category_id, COUNT(*) n FROM expenses WHERE ts>=? GROUP BY category_id ORDER BY n DESC LIMIT ?",
            arrayOf(from.toString(), limit.toString())
        ).use { c -> while (c.moveToNext()) out.add(c.getLong(0)) }
        return out
    }

    // ---------- Recurring ----------

    fun recurring(): List<Recurring> {
        val out = mutableListOf<Recurring>()
        db.readableDatabase.rawQuery(
            "SELECT id, kind, ref_id, amount, day, note, start_date, end_date, active, last_run FROM recurring ORDER BY id",
            null
        ).use { c -> while (c.moveToNext()) out.add(recFrom(c)) }
        return out
    }

    private fun recFrom(c: Cursor) = Recurring(
        id = c.getLong(0), kind = c.getString(1), refId = c.getLong(2), amount = c.getDouble(3),
        day = c.getInt(4), note = c.getString(5), startDate = c.getLong(6),
        endDate = if (c.isNull(7)) null else c.getLong(7), active = c.getInt(8) == 1, lastRun = c.getLong(9)
    )

    fun addRecurring(kind: String, refId: Long, amount: Double, day: Int, note: String): Long {
        val cv = ContentValues().apply {
            put("kind", kind); put("ref_id", refId); put("amount", amount)
            put("day", day); put("note", note); put("start_date", System.currentTimeMillis())
            put("last_run", System.currentTimeMillis())
        }
        val id = db.writableDatabase.insert("recurring", null, cv)
        bump()
        return id
    }

    fun deactivateRecurring(id: Long) {
        val cv = ContentValues().apply { put("active", 0) }
        db.writableDatabase.update("recurring", cv, "id=?", arrayOf(id.toString()))
        bump()
    }

    fun setRecurringProgress(id: Long, active: Boolean, lastRun: Long) {
        val cv = ContentValues().apply {
            put("active", if (active) 1 else 0); put("last_run", lastRun)
        }
        db.writableDatabase.update("recurring", cv, "id=?", arrayOf(id.toString()))
    }

    // ---------- Pots & deposits ----------

    fun pots(): List<Pot> {
        val out = mutableListOf<Pot>()
        db.readableDatabase.rawQuery(
            "SELECT id, name, color_index, goal, created FROM pots ORDER BY id", null
        ).use { c ->
            while (c.moveToNext()) out.add(
                Pot(
                    c.getLong(0), c.getString(1), c.getInt(2),
                    if (c.isNull(3)) null else c.getDouble(3), c.getLong(4)
                )
            )
        }
        return out
    }

    fun addPot(name: String, colorIndex: Int, goal: Double? = null): Long {
        val cv = ContentValues().apply {
            put("name", name); put("color_index", colorIndex)
            if (goal != null) put("goal", goal)
            put("created", System.currentTimeMillis())
        }
        val id = db.writableDatabase.insert("pots", null, cv)
        bump()
        return id
    }

    fun setGoal(potId: Long, goal: Double?) {
        val cv = ContentValues()
        if (goal == null) cv.putNull("goal") else cv.put("goal", goal)
        db.writableDatabase.update("pots", cv, "id=?", arrayOf(potId.toString()))
        bump()
    }

    fun depositCountForPot(potId: Long): Int {
        db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM deposits WHERE pot_id=?", arrayOf(potId.toString())
        ).use { c -> if (c.moveToFirst()) return c.getInt(0) }
        return 0
    }

    fun deletePot(potId: Long) {
        val d = db.writableDatabase
        d.delete("deposits", "pot_id=?", arrayOf(potId.toString()))
        d.delete("recurring", "kind='saving' AND ref_id=?", arrayOf(potId.toString()))
        d.delete("pots", "id=?", arrayOf(potId.toString()))
        bump()
    }

    fun recentPotIds(days: Int, limit: Int): List<Long> {
        val from = System.currentTimeMillis() - days.toLong() * 24L * 3600_000L
        val out = mutableListOf<Long>()
        db.readableDatabase.rawQuery(
            "SELECT pot_id, COUNT(*) n FROM deposits WHERE ts>=? GROUP BY pot_id ORDER BY n DESC LIMIT ?",
            arrayOf(from.toString(), limit.toString())
        ).use { c -> while (c.moveToNext()) out.add(c.getLong(0)) }
        return out
    }

    fun depositsBetween(fromTs: Long, toTs: Long): List<Deposit> {
        val out = mutableListOf<Deposit>()
        db.readableDatabase.rawQuery(
            "SELECT id, pot_id, amount, ts, note, recurring_id FROM deposits WHERE ts>=? AND ts<? ORDER BY ts DESC",
            arrayOf(fromTs.toString(), toTs.toString())
        ).use { c -> while (c.moveToNext()) out.add(depFrom(c)) }
        return out
    }

    fun depositsAll(): List<Deposit> {
        val out = mutableListOf<Deposit>()
        db.readableDatabase.rawQuery(
            "SELECT id, pot_id, amount, ts, note, recurring_id FROM deposits ORDER BY ts DESC", null
        ).use { c -> while (c.moveToNext()) out.add(depFrom(c)) }
        return out
    }

    private fun depFrom(c: Cursor) = Deposit(
        id = c.getLong(0), potId = c.getLong(1), amount = c.getDouble(2),
        ts = c.getLong(3), note = c.getString(4), recurringId = if (c.isNull(5)) null else c.getLong(5)
    )

    fun addDeposit(potId: Long, amount: Double, ts: Long, note: String = "", recurringId: Long? = null): Long {
        val cv = ContentValues().apply {
            put("pot_id", potId); put("amount", amount); put("ts", ts); put("note", note)
            if (recurringId != null) put("recurring_id", recurringId)
        }
        val id = db.writableDatabase.insert("deposits", null, cv)
        bump()
        return id
    }

    fun updateDeposit(dep: Deposit) {
        val cv = ContentValues().apply {
            put("pot_id", dep.potId); put("amount", dep.amount)
            put("ts", dep.ts); put("note", dep.note)
        }
        db.writableDatabase.update("deposits", cv, "id=?", arrayOf(dep.id.toString()))
        bump()
    }

    fun deleteDeposit(id: Long) {
        db.writableDatabase.delete("deposits", "id=?", arrayOf(id.toString()))
        bump()
    }

    fun monthBounds(year: Int, month1to12: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month1to12 - 1, 1, 0, 0, 0)
        val from = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return from to cal.timeInMillis
    }

    fun todayStart(): Long = cur()
}
