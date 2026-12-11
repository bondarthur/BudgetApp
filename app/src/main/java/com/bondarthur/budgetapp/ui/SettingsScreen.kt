package com.bondarthur.budgetapp.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.bondarthur.budgetapp.AppViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val categories by vm.categories.collectAsState()
    val spent by vm.monthSpentByCat.collectAsState()
    val recurring by vm.recurring.collectAsState()
    val pots by vm.pots.collectAsState()
    var pendingDelete by remember { mutableStateOf<com.bondarthur.budgetapp.data.Recurring?>(null) }
    var budgetCat by remember { mutableStateOf<com.bondarthur.budgetapp.data.Category?>(null) }
    var newRecOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
            }
            Text("Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }

        SectionLabel("Budgets")
        Text("Tap a category to set its monthly budget.", fontSize = 12.sp, color = Muted)
        categories.forEach { c ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { budgetCat = c }
                    .padding(vertical = 10.dp)
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(catColor(c.colorIndex)))
                Spacer(Modifier.width(10.dp))
                Text(c.name, modifier = Modifier.weight(1f), fontSize = 15.sp)
                Text(
                    if (c.budget != null) moneyShort(spent[c.id] ?: 0.0) + " / " + moneyShort(c.budget)
                    else "no budget",
                    fontSize = 13.sp, color = Muted
                )
            }
        }

        SectionLabel("Recurring")
        val activeRec = recurring.filter { it.active }
        if (activeRec.isEmpty()) {
            Text(
                "None yet. Tap \u23f3 Make recurring while adding a spending or a saving, or create a monthly expense below.",
                fontSize = 13.sp, color = Muted
            )
        }
        activeRec.forEach { r ->
            val label = when (r.kind) {
                "expense" -> categories.find { it.id == r.refId }?.name ?: "Category"
                else -> pots.find { it.id == r.refId }?.name ?: "Pot"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { pendingDelete = r }
                    .padding(vertical = 8.dp)
            ) {
                Text("⟳", fontSize = 16.sp, color = Accent)
                Spacer(Modifier.width(10.dp))
                Text(
                    label + " — " + moneyShort(r.amount) + " on the " + r.day + ordinalSuffix(r.day),
                    modifier = Modifier.weight(1f),
                    fontSize = 14.sp
                )
                Text("remove", fontSize = 12.sp, color = OverRed)
            }
        }

        TextButton(onClick = { newRecOpen = true }) { Text("+ New recurring spending", color = Accent) }

        SectionLabel("Data")
        val last = vm.lastExportTs()
        Text(
            if (last == 0L) "Never exported"
            else "Last export: " + SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(last)),
            fontSize = 13.sp, color = Muted
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                scope.launch {
                    try {
                        val file = vm.export()
                        val uri = FileProvider.getUriForFile(
                            context, "com.bondarthur.budgetapp.files", file
                        )
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, "Export BudgetApp"))
                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                            Toast.makeText(context, "Workbook created", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                            Toast.makeText(context, "Export failed: " + e.message, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = androidx.compose.ui.graphics.Color.White)
        ) {
            Text("Export Excel (.xlsx)")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Multi-sheet workbook: a yearly summary with charts, one styled sheet per month, and savings. Color-coded like the app.",
            fontSize = 12.sp, color = Muted
        )

        SectionLabel("About")
        Text("BudgetApp v1 · all data stays on this phone", fontSize = 13.sp, color = Muted)
        Spacer(Modifier.height(40.dp))
    }

    pendingDelete?.let { r ->
        ConfirmDeleteDialog(
            title = "Remove recurring?",
            text = "Future entries stop. Past entries are kept.",
            onDismiss = { pendingDelete = null },
            onConfirm = { vm.deleteRecurring(r.id) }
        )
    }

    budgetCat?.let { cat ->
        BudgetDialog(
            cat = cat,
            spent = spent[cat.id] ?: 0.0,
            onDismiss = { budgetCat = null },
            onSave = { b ->
                vm.setBudget(cat.id, b)
                budgetCat = null
            }
        )
    }

    if (newRecOpen) {
        NewRecurringSpendingDialog(
            categories = categories,
            onDismiss = { newRecOpen = false },
            onCreate = { catId, amount, day ->
                vm.addRecurring("expense", catId, amount, day, "")
                newRecOpen = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewRecurringSpendingDialog(
    categories: List<com.bondarthur.budgetapp.data.Category>,
    onDismiss: () -> Unit,
    onCreate: (Long, Double, Int) -> Unit
) {
    var selectedCat by remember { mutableStateOf<Long?>(null) }
    var amountText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("1") }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val day = (dayText.toIntOrNull() ?: 0).coerceIn(0, 31)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New recurring spending") },
        text = {
            Column {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { c ->
                        CategoryChip(c, selected = selectedCat == c.id, big = false) { selectedCat = c.id }
                    }
                }
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(9) },
                    label = { Text("Amount ($)") }
                )
                androidx.compose.material3.OutlinedTextField(
                    value = dayText,
                    onValueChange = { dayText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Day of month (1-31)") }
                )
                Text("Added automatically each month, even if the phone was off.", fontSize = 12.sp, color = Muted)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(selectedCat!!, amount, day); onDismiss() },
                enabled = selectedCat != null && amount > 0 && day in 1..31
            ) { Text("Create", color = Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
