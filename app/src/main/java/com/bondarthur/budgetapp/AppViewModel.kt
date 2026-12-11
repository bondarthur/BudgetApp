package com.bondarthur.budgetapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bondarthur.budgetapp.data.Category
import com.bondarthur.budgetapp.data.Deposit
import com.bondarthur.budgetapp.data.Expense
import com.bondarthur.budgetapp.data.Pot
import com.bondarthur.budgetapp.data.Recurring
import com.bondarthur.budgetapp.data.RecurringEngine
import com.bondarthur.budgetapp.data.Repo
import com.bondarthur.budgetapp.export.Export
import com.bondarthur.budgetapp.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

data class ReviewInfo(
    val prevMonth: YearMonth,
    val prevTotal: Double,
    val topCatName: String?,
    val topChangePct: Double?
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("budget", Application.MODE_PRIVATE)

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses

    private val _recentCats = MutableStateFlow<List<Category>>(emptyList())
    val recentCats: StateFlow<List<Category>> = _recentCats

    private val _monthSpentByCat = MutableStateFlow<Map<Long, Double>>(emptyMap())
    val monthSpentByCat: StateFlow<Map<Long, Double>> = _monthSpentByCat

    private val _pots = MutableStateFlow<List<Pot>>(emptyList())
    val pots: StateFlow<List<Pot>> = _pots

    private val _depositsMonth = MutableStateFlow<List<Deposit>>(emptyList())
    val depositsMonth: StateFlow<List<Deposit>> = _depositsMonth

    private val _monthDepositsByPot = MutableStateFlow<Map<Long, Double>>(emptyMap())
    val monthDepositsByPot: StateFlow<Map<Long, Double>> = _monthDepositsByPot

    private val _recentPots = MutableStateFlow<List<Pot>>(emptyList())
    val recentPots: StateFlow<List<Pot>> = _recentPots

    private val _potTotals = MutableStateFlow<Map<Long, Double>>(emptyMap())
    val potTotals: StateFlow<Map<Long, Double>> = _potTotals

    private val _recurring = MutableStateFlow<List<Recurring>>(emptyList())
    val recurring: StateFlow<List<Recurring>> = _recurring

    private val _review = MutableStateFlow<ReviewInfo?>(null)
    val review: StateFlow<ReviewInfo?> = _review

    init {
        viewModelScope.launch(Dispatchers.IO) {
            RecurringEngine.run()
            reload()
        }
    }

    fun reload() {
        viewModelScope.launch(Dispatchers.IO) { loadData() }
    }

    private suspend fun loadData() = withContext(Dispatchers.IO) {
        val ym = _month.value
        val (from, to) = Repo.monthBounds(ym.year, ym.monthValue)
        val exps = Repo.expensesBetween(from, to)
        _expenses.value = exps
        val cats = Repo.categories()
        _categories.value = cats
        val spent = mutableMapOf<Long, Double>()
        exps.forEach { spent[it.categoryId] = (spent[it.categoryId] ?: 0.0) + it.amount }
        _monthSpentByCat.value = spent
        val recentIds = Repo.recentCategoryIds(60, 3)
        _recentCats.value = recentIds.mapNotNull { id -> cats.find { it.id == id } }

        _pots.value = Repo.pots()
        val allDeps = Repo.depositsAll()
        _potTotals.value = allDeps.groupBy { it.potId }
            .mapValues { (_, v) -> v.sumOf { it.amount } }
        val monthDeps = allDeps.filter { it.ts >= from && it.ts < to }
        _depositsMonth.value = monthDeps
        val savedByPot = mutableMapOf<Long, Double>()
        monthDeps.forEach { savedByPot[it.potId] = (savedByPot[it.potId] ?: 0.0) + it.amount }
        _monthDepositsByPot.value = savedByPot
        val recentPotIds = Repo.recentPotIds(60, 3)
        _recentPots.value = recentPotIds.mapNotNull { id -> _pots.value.find { it.id == id } }

        _recurring.value = Repo.recurring()

        val prev = ym.minusMonths(1)
        val prev2 = ym.minusMonths(2)
        val (pf, pt) = Repo.monthBounds(prev.year, prev.monthValue)
        val (p2f, p2t) = Repo.monthBounds(prev2.year, prev2.monthValue)
        val prevExps = Repo.expensesBetween(pf, pt)
        val prev2Exps = Repo.expensesBetween(p2f, p2t)
        val prevTotal = prevExps.sumOf { it.amount }
        val prevByCat = prevExps.groupBy { it.categoryId }.mapValues { (_, v) -> v.sumOf { it.amount } }
        val prev2ByCat = prev2Exps.groupBy { it.categoryId }.mapValues { (_, v) -> v.sumOf { it.amount } }
        var topName: String? = null
        var topPct: Double? = null
        prevByCat.forEach { (catId, v) ->
            val before = prev2ByCat[catId] ?: 0.0
            if (before > 0) {
                val pct = (v - before) / before * 100.0
                if ((topPct == null || pct > (topPct ?: 0.0)) && pct > 5.0) {
                    topPct = pct
                    topName = cats.find { it.id == catId }?.name
                }
            }
        }
        val dismissed = prefs.getString("review_dismissed", "")
        val show = LocalDate.now().dayOfMonth <= 3 && dismissed != ym.minusMonths(1).toString() &&
            (prevTotal > 0 || topName != null)
        _review.value = if (show) ReviewInfo(prev, prevTotal, topName, topPct) else null

        WidgetUpdater.update(getApplication(), com.bondarthur.budgetapp.ui.moneyShort(spent.values.sum()))
    }

    fun setMonth(ym: YearMonth) {
        _month.value = ym
        reload()
    }

    fun monthTotal(): Double = _monthSpentByCat.value.values.sum()

    // ----- mutations -----

    fun addExpense(catId: Long, amount: Double, ts: Long, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.addExpense(catId, amount, ts, note)
            loadData()
        }
    }

    fun updateExpense(exp: Expense) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.updateExpense(exp)
            loadData()
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.deleteExpense(id)
            loadData()
        }
    }

    fun addCategory(name: String, colorIndex: Int, budget: Double?, onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.addCategory(name, colorIndex, budget)
            loadData()
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun setBudget(catId: Long, budget: Double?) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.setBudget(catId, budget)
            loadData()
        }
    }

    fun addPot(name: String, colorIndex: Int, goal: Double?, onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.addPot(name, colorIndex, goal)
            loadData()
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun setGoal(potId: Long, goal: Double?) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.setGoal(potId, goal)
            loadData()
        }
    }

    fun deleteCategory(catId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.deleteCategory(catId)
            loadData()
        }
    }

    fun deletePot(potId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.deletePot(potId)
            loadData()
        }
    }

    fun expenseCountForCategory(catId: Long): Int = Repo.expenseCountForCategory(catId)

    fun depositCountForPot(potId: Long): Int = Repo.depositCountForPot(potId)

    fun addDeposit(potId: Long, amount: Double, ts: Long, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.addDeposit(potId, amount, ts, note)
            loadData()
        }
    }

    fun updateDeposit(dep: Deposit) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.updateDeposit(dep)
            loadData()
        }
    }

    fun deleteDeposit(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.deleteDeposit(id)
            loadData()
        }
    }

    fun addRecurring(kind: String, refId: Long, amount: Double, day: Int, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.addRecurring(kind, refId, amount, day, note)
            loadData()
        }
    }

    fun deleteRecurring(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            Repo.deactivateRecurring(id)
            loadData()
        }
    }

    fun dismissReview() {
        prefs.edit().putString("review_dismissed", _review.value?.prevMonth?.toString()).apply()
        _review.value = null
    }

    fun lastExportTs(): Long = prefs.getLong("last_export", 0)

    suspend fun export(): File = withContext(Dispatchers.IO) {
        val sheets = Export.build(
            Repo.categories(),
            Repo.expensesAll(),
            Repo.recurring(),
            Repo.depositsAll(),
            Repo.pots()
        )
        val dir = File(getApplication<Application>().cacheDir, "exports").apply { mkdirs() }
        val name = "BudgetApp_" + LocalDate.now().toString() + ".xlsx"
        val f = File(dir, name)
        f.writeBytes(com.bondarthur.budgetapp.export.Xlsx.build(sheets))
        prefs.edit().putLong("last_export", System.currentTimeMillis()).apply()
        f
    }
}
