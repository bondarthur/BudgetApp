package com.bondarthur.budgetapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Category(
    val id: Long,
    val name: String,
    val colorIndex: Int,
    val budget: Double?,
    val sort: Int
)

data class Expense(
    val id: Long,
    val categoryId: Long,
    val amount: Double,
    val ts: Long,
    val note: String,
    val recurringId: Long?
)

data class Recurring(
    val id: Long,
    val kind: String,
    val refId: Long,
    val amount: Double,
    val day: Int,
    val note: String,
    val startDate: Long,
    val endDate: Long?,
    val active: Boolean,
    val lastRun: Long
)

data class Pot(
    val id: Long,
    val name: String,
    val colorIndex: Int,
    val goal: Double?,
    val createdAt: Long
)

data class Deposit(
    val id: Long,
    val potId: Long,
    val amount: Double,
    val ts: Long,
    val note: String,
    val recurringId: Long?
)

class Db(context: Context) : SQLiteOpenHelper(context, "budget.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE categories(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "color_index INTEGER NOT NULL, budget REAL, sort INTEGER NOT NULL DEFAULT 0, archived INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE expenses(id INTEGER PRIMARY KEY AUTOINCREMENT, category_id INTEGER NOT NULL, " +
                "amount REAL NOT NULL, ts INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '', recurring_id INTEGER)"
        )
        db.execSQL(
            "CREATE TABLE recurring(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, ref_id INTEGER NOT NULL, " +
                "amount REAL NOT NULL, day INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '', start_date INTEGER NOT NULL, " +
                "end_date INTEGER, active INTEGER NOT NULL DEFAULT 1, last_run INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE pots(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "color_index INTEGER NOT NULL, goal REAL, created INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE deposits(id INTEGER PRIMARY KEY AUTOINCREMENT, pot_id INTEGER NOT NULL, " +
                "amount REAL NOT NULL, ts INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '', recurring_id INTEGER)"
        )
        seed(db, "Food & Nightlife", 0)
        seed(db, "Bills", 5)
        seed(db, "House Improvement", 3)
    }

    private fun seed(db: SQLiteDatabase, name: String, color: Int) {
        val cv = ContentValues().apply {
            put("name", name)
            put("color_index", color)
            put("sort", System.nanoTime() % 100000)
        }
        db.insert("categories", null, cv)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE pots ADD COLUMN goal REAL")
            db.execSQL("ALTER TABLE deposits ADD COLUMN note TEXT NOT NULL DEFAULT ''")
        }
    }
}
