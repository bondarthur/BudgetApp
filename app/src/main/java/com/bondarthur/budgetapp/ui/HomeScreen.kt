package com.bondarthur.budgetapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import com.bondarthur.budgetapp.AppViewModel
import com.bondarthur.budgetapp.data.Category
import com.bondarthur.budgetapp.data.Pot
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(vm: AppViewModel, onAdd: () -> Unit, onHistory: () -> Unit, onSettings: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var budgetCat by remember { mutableStateOf<Category?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (tab == 0) {
                ExtendedFloatingActionButton(
                    onClick = onAdd,
                    containerColor = Accent,
                    contentColor = Color.White
                ) { Text("+  Add spending", fontWeight = FontWeight.SemiBold) }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Spend") },
                    icon = { Box(Modifier.size(10.dp).clip(CircleShape).background(if (tab == 0) Accent else Muted.copy(alpha = 0.4f))) }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Savings") },
                    icon = { Box(Modifier.size(10.dp).clip(CircleShape).background(if (tab == 1) Accent else Muted.copy(alpha = 0.4f))) }
                )
            }
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            MonthHeader(vm = vm, trailing = {
                TextButton(onClick = onHistory) { Text("History", color = Ink) }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Ink)
                }
            })

            if (tab == 0) {
                SpendContent(vm, onEditBudget = { budgetCat = it })
            } else {
                SavingsContent(vm)
            }
            Spacer(Modifier.height(84.dp))
        }
    }

    budgetCat?.let { cat ->
        val spent = vm.monthSpentByCat.value[cat.id] ?: 0.0
        BudgetDialog(
            cat = cat,
            spent = spent,
            onDismiss = { budgetCat = null },
            onSave = { b ->
                vm.setBudget(cat.id, b)
                budgetCat = null
            }
        )
    }
}

@Composable
fun MonthHeader(vm: AppViewModel, trailing: @Composable () -> Unit = {}) {
    val month by vm.month.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { vm.setMonth(month.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = Ink)
        }
        Text(
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { vm.setMonth(month.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = Ink)
        }
        trailing()
    }
}

@Composable
fun SpendContent(vm: AppViewModel, onEditBudget: (Category) -> Unit) {
    val categories by vm.categories.collectAsState()
    val spent by vm.monthSpentByCat.collectAsState()
    val review by vm.review.collectAsState()

    review?.let { r ->
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    r.prevMonth.format(DateTimeFormatter.ofPattern("MMMM")) + " recap",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Last month: " + moneyShort(r.prevTotal) +
                        (r.topCatName?.let { " · $it up " + (r.topChangePct ?: 0.0).toInt() + "%" } ?: ""),
                    fontSize = 13.sp, color = Muted
                )
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { vm.dismissReview() }) { Text("Dismiss", color = Muted) }
                }
            }
        }
    }

    val slices = categories.mapNotNull { c ->
        val s = spent[c.id] ?: 0.0
        if (s > 0) Slice(catColor(c.colorIndex), s) else null
    }
    val total = spent.values.sum()

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DonutChart(slices, total, modifier = Modifier.padding(vertical = 10.dp))
    }

    Text("Categories", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(2.dp))
    categories.forEach { c ->
        CategoryRow(
            name = c.name,
            colorIndex = c.colorIndex,
            spent = spent[c.id] ?: 0.0,
            budget = c.budget,
            onClick = { onEditBudget(c) }
        )
    }
    if (categories.isEmpty()) {
        Text("No categories yet — add a spending to start.", color = Muted, fontSize = 14.sp)
    }
}

@Composable
fun BudgetDialog(cat: Category, spent: Double, onDismiss: () -> Unit, onSave: (Double?) -> Unit) {
    var hasBudget by remember { mutableStateOf(cat.budget != null) }
    var budgetText by remember {
        mutableStateOf(
            (cat.budget ?: 300.0).let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(cat.name) },
        text = {
            Column {
                Text("Spent this month: " + money(spent), fontSize = 14.sp, color = Muted)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasBudget, onCheckedChange = { hasBudget = it })
                    Text("Monthly budget")
                }
                if (hasBudget) {
                    Row {
                        listOf(50, 100, 200, 300, 500).forEach { v ->
                            TextButton(onClick = { budgetText = v.toString() }) {
                                Text(
                                    "$" + v,
                                    color = if (budgetText == v.toString()) Accent else Muted
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter { ch -> ch.isDigit() }.take(7) },
                        label = { Text("Monthly budget ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(if (hasBudget) budgetText.toDoubleOrNull() else null) }) {
                Text("Save", color = Accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SavingsContent(vm: AppViewModel) {
    val pots by vm.pots.collectAsState()
    val potTotals by vm.potTotals.collectAsState()
    val deposits by vm.depositsMonth.collectAsState()
    val recurring by vm.recurring.collectAsState()
    var newPot by remember { mutableStateOf(false) }
    var depositPot by remember { mutableStateOf<Pot?>(null) }
    var recPot by remember { mutableStateOf<Pot?>(null) }
    var recAmount by remember { mutableStateOf("") }
    var recDay by remember { mutableStateOf("1") }

    Spacer(Modifier.height(6.dp))
    Text("Savings", fontSize = 22.sp, fontWeight = FontWeight.Bold)
    Text("Pots you feed deliberately.", fontSize = 13.sp, color = Muted)
    Spacer(Modifier.height(14.dp))

    if (pots.isEmpty()) {
        Text(
            "No pots yet. Create one — a trip, an emergency fund, a new bike.",
            color = Muted, fontSize = 14.sp
        )
    }
    pots.forEach { pot ->
        val monthSum = deposits.filter { it.potId == pot.id }.sumOf { it.amount }
        val total = potTotals[pot.id] ?: 0.0
        val rec = recurring.filter { it.kind == "saving" && it.refId == pot.id && it.active }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(catColor(pot.colorIndex)))
                    Spacer(Modifier.width(10.dp))
                    Text(pot.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text(moneyShort(total), fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(6.dp))
                Text("This month: " + moneyShort(monthSum), fontSize = 13.sp, color = Muted)
                rec.forEach { r ->
                    Text(
                        "⟳ " + moneyShort(r.amount) + " on the " + r.day + ordinalSuffix(r.day) + " of each month",
                        fontSize = 13.sp, color = Accent
                    )
                }
                Row {
                    TextButton(onClick = { depositPot = pot }) { Text("Deposit", color = Accent) }
                    TextButton(onClick = { recPot = pot; recAmount = ""; recDay = "1" }) {
                        Text("Recurring", color = Muted)
                    }
                }
            }
        }
    }

    TextButton(onClick = { newPot = true }) { Text("+ New pot", color = Accent) }

    if (newPot) {
        NewPotDialog(onDismiss = { newPot = false }, onCreate = { name, color ->
            vm.addPot(name, color) { newPot = false }
        })
    }
    depositPot?.let { pot ->
        AmountEntryDialog(
            title = "Deposit to " + pot.name,
            onDismiss = { depositPot = null },
            onSave = { amt -> vm.addDeposit(pot.id, amt, System.currentTimeMillis()) }
        )
    }
    recPot?.let { pot ->
        AlertDialog(
            onDismissRequest = { recPot = null },
            title = { Text("Recurring saving — " + pot.name) },
            text = {
                Column {
                    Text("Added automatically, no confirmation needed.", fontSize = 13.sp, color = Muted)
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = recAmount,
                        onValueChange = { recAmount = it },
                        label = { Text("Amount ($)") }
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = recDay,
                        onValueChange = { recDay = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Day of month (1-31)") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amt = recAmount.toDoubleOrNull() ?: 0.0
                        val day = (recDay.toIntOrNull() ?: 1).coerceIn(1, 31)
                        if (amt > 0) vm.addRecurring("saving", pot.id, amt, day, pot.name)
                        recPot = null
                    },
                    enabled = (recAmount.toDoubleOrNull() ?: 0.0) > 0
                ) { Text("Save", color = Accent) }
            },
            dismissButton = { TextButton(onClick = { recPot = null }) { Text("Cancel") } }
        )
    }
}

fun ordinalSuffix(day: Int): String {
    if (day in 11..13) return "th"
    return when (day % 10) {
        1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th"
    }
}

@Composable
fun NewPotDialog(onDismiss: () -> Unit, onCreate: (String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var colorIdx by remember { mutableStateOf(1) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New pot") },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text("Color", fontSize = 13.sp, color = Muted)
                ColorSwatchRow(selected = colorIdx, onSelect = { colorIdx = it })
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onCreate(name.trim(), colorIdx) },
                enabled = name.isNotBlank()
            ) { Text("Create", color = Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
