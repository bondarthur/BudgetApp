package com.bondarthur.budgetapp.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bondarthur.budgetapp.AppViewModel
import com.bondarthur.budgetapp.data.Expense
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val month by vm.month.collectAsState()
    val expenses by vm.expenses.collectAsState()
    val categories by vm.categories.collectAsState()
    var search by remember { mutableStateOf("") }
    var menuExp by remember { mutableStateOf<Expense?>(null) }
    var editExp by remember { mutableStateOf<Expense?>(null) }
    var deleteExp by remember { mutableStateOf<Expense?>(null) }

    val filtered = expenses.filter { e ->
        val cat = categories.find { it.id == e.categoryId }
        val q = search.trim().lowercase()
        q.isEmpty() || (cat?.name?.lowercase()?.contains(q) == true) || e.note.lowercase().contains(q)
    }
    val grouped = filtered.groupBy { e ->
        Instant.ofEpochMilli(e.ts).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
            }
            Text("History", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.setMonth(month.minusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = Ink)
            }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.setMonth(month.plusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = Ink)
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search category or note") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Text("Nothing logged this month.", color = Muted, fontSize = 14.sp)
        }
        LazyColumn {
            grouped.entries.forEach { (day, exps) ->
                item(key = "day_" + day.toString()) {
                    Text(
                        day.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                        fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                    )
                }
                items(exps, key = { it.id }) { e ->
                    val cat = categories.find { it.id == e.categoryId }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { editExp = e },
                                onLongClick = { menuExp = e }
                            )
                            .padding(vertical = 8.dp)
                    ) {
                        Box(Modifier.size(11.dp).clip(CircleShape).background(catColor(cat?.colorIndex ?: 8)))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(cat?.name ?: "Unknown", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            if (e.note.isNotBlank()) {
                                Text(e.note, fontSize = 12.sp, color = Muted)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(money(e.amount), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (e.recurringId != null) "⟳ recurring" else
                                    Instant.ofEpochMilli(e.ts).atZone(ZoneId.systemDefault())
                                        .toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")),
                                fontSize = 11.sp, color = Muted
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }

    menuExp?.let { e ->
        AlertDialog(
            onDismissRequest = { menuExp = null },
            title = { Text("Spending entry") },
            text = { Text(money(e.amount) + " — " + (categories.find { it.id == e.categoryId }?.name ?: "")) },
            confirmButton = {
                TextButton(onClick = { editExp = e; menuExp = null }) { Text("Edit", color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { deleteExp = e; menuExp = null }) { Text("Delete", color = OverRed) }
            }
        )
    }

    deleteExp?.let { e ->
        ConfirmDeleteDialog(
            title = "Delete entry?",
            text = money(e.amount) + " will be removed.",
            onDismiss = { deleteExp = null },
            onConfirm = { vm.deleteExpense(e.id) }
        )
    }

    editExp?.let { e ->
        EditExpenseDialog(
            expense = e,
            categories = categories,
            onDismiss = { editExp = null },
            onSave = { updated ->
                vm.updateExpense(updated)
                editExp = null
            },
            onDelete = {
                vm.deleteExpense(e.id)
                editExp = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditExpenseDialog(
    expense: Expense,
    categories: List<com.bondarthur.budgetapp.data.Category>,
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var amount by remember { mutableStateOf(expense.amount.toString()) }
    var note by remember { mutableStateOf(expense.note) }
    var date by remember {
        mutableStateOf(Instant.ofEpochMilli(expense.ts).atZone(ZoneId.systemDefault()).toLocalDate())
    }
    var catId by remember { mutableStateOf(expense.categoryId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit entry") },
        text = {
            Column {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount ($)") }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") }
                )
                TextButton(onClick = {
                    DatePickerDialog(
                        context,
                        { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                        date.year, date.monthValue - 1, date.dayOfMonth
                    ).show()
                }) {
                    Text("Date: " + date.format(DateTimeFormatter.ofPattern("EEE, MMM d")), color = Ink)
                }
                Text("Category", fontSize = 12.sp, color = Muted)
                Column {
                    categories.forEach { c ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { catId = c.id },
                                    onLongClick = {}
                                )
                                .padding(vertical = 2.dp)
                        ) {
                            Box(Modifier.size(11.dp).clip(CircleShape).background(catColor(c.colorIndex)))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                c.name,
                                fontSize = 14.sp,
                                fontWeight = if (catId == c.id) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onSave(
                            expense.copy(
                                amount = amt,
                                note = note,
                                categoryId = catId,
                                ts = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            )
                        )
                    }
                },
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0
            ) { Text("Save", color = Accent) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = OverRed) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
