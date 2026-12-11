package com.bondarthur.budgetapp.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bondarthur.budgetapp.AppViewModel
import com.bondarthur.budgetapp.data.Category
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddScreen(vm: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val categories by vm.categories.collectAsState()
    val recent by vm.recentCats.collectAsState()

    var amount by remember { mutableStateOf("") }
    var catId by remember { mutableStateOf<Long?>(null) }
    var note by remember { mutableStateOf("") }
    var when_ by remember { mutableStateOf(LocalDateTime.now()) }
    var makeRecurring by remember { mutableStateOf(false) }
    var recDay by remember { mutableStateOf("1") }
    var newCatOpen by remember { mutableStateOf(false) }
    var confirmCat by remember { mutableStateOf<Category?>(null) }
    var confirmSpent by remember { mutableStateOf(0.0) }
    var confirmBudget by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(confirmCat?.id, confirmSpent) {
        if (confirmCat != null) {
            delay(2200)
            onDone()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("New spending", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDone) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Ink)
                }
            }
            Spacer(Modifier.height(8.dp))

            Text(
                if (amount.isEmpty()) "$0" else "$amount",
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            AmountKeypad { amount = onKeypadKey(amount, it) }
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    DatePickerDialog(
                        context,
                        { _, y, m, d -> when_ = LocalDateTime.of(LocalDate.of(y, m + 1, d), when_.toLocalTime()) },
                        when_.year, when_.monthValue - 1, when_.dayOfMonth
                    ).show()
                }) {
                    Text(when_.format(DateTimeFormatter.ofPattern("EEE, MMM d")), color = Ink)
                }
                TextButton(onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m -> when_ = LocalDateTime.of(when_.toLocalDate(), LocalTime.of(h, m)) },
                        when_.hour, when_.minute, true
                    ).show()
                }) {
                    Text(when_.format(DateTimeFormatter.ofPattern("HH:mm")), color = Ink)
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            RecurringToggle(
                on = makeRecurring,
                day = recDay,
                onToggle = { makeRecurring = it },
                onDayChange = { recDay = it }
            )

            Spacer(Modifier.height(14.dp))

            if (recent.isNotEmpty()) {
                Text("Recent", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    recent.forEach { c ->
                        CategoryChip(c, selected = catId == c.id, big = true) { catId = c.id }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Text("Categories", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categories.forEach { c ->
                    CategoryChip(c, selected = catId == c.id, big = false) { catId = c.id }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { newCatOpen = true }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text("+ New category", color = Ink, fontSize = 15.sp)
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val cat = categories.find { it.id == catId }
                    if (amt > 0.0 && cat != null) {
                        val spentBefore = vm.monthSpentByCat.value[cat.id] ?: 0.0
                        vm.addExpense(cat.id, amt, when_.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), note)
                        if (makeRecurring) {
                            val day = (recDay.toIntOrNull() ?: 1).coerceIn(1, 31)
                            vm.addRecurring("expense", cat.id, amt, day, note)
                        }
                        confirmCat = cat
                        confirmSpent = spentBefore + amt
                        confirmBudget = cat.budget
                        amount = ""
                        note = ""
                        catId = null
                        makeRecurring = false
                        recDay = "1"
                    }
                },
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0 && catId != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White)
            ) {
                Text("Save spending", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel — back to overview", color = Muted)
            }
            Spacer(Modifier.height(16.dp))
        }

        confirmCat?.let { cat ->
            val base = catColor(cat.colorIndex)
            val b = confirmBudget
            val bar = statusColor(base, b, confirmSpent)
            val ratio = if (b != null && b > 0) (confirmSpent / b).toFloat() else 0f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { onDone() },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Column(Modifier.padding(24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(base))
                            Spacer(Modifier.width(10.dp))
                            Text(cat.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Spacer(Modifier.height(16.dp))
                        if (b != null && b > 0) {
                            BudgetBar(ratio, bar)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                money(confirmSpent) + " of " + money(b) +
                                    "  (" + (ratio * 100).toInt() + "%)",
                                fontSize = 15.sp, color = Muted
                            )
                        } else {
                            Text(money(confirmSpent) + " tracked this month", fontSize = 15.sp, color = Muted)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("tap to continue", fontSize = 11.sp, color = Muted)
                    }
                }
            }
        }
    }

    if (newCatOpen) {
        NewCategoryDialog(
            onDismiss = { newCatOpen = false },
            onCreate = { name, colorIdx, budget ->
                vm.addCategory(name, colorIdx, budget) { newCatOpen = false }
            }
        )
    }
}

@Composable
fun CategoryChip(c: Category, selected: Boolean, big: Boolean, onClick: () -> Unit) {
    Chip(c.name, c.colorIndex, selected, big, onClick)
}

@Composable
fun RecurringToggle(
    on: Boolean,
    day: String,
    onToggle: (Boolean) -> Unit,
    onDayChange: (String) -> Unit
) {
    Spacer(Modifier.height(4.dp))
    TextButton(onClick = { onToggle(!on) }) {
        Text(
            if (on) "\u23f3 Recurring \u2014 every month" else "\u23f3 Make recurring",
            color = if (on) Accent else Muted,
            fontSize = 14.sp,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal
        )
    }
    if (on) {
        OutlinedTextField(
            value = day,
            onValueChange = { onDayChange(it.filter { ch -> ch.isDigit() }.take(2)) },
            label = { Text("Day of month (1-31)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Saved now, then added automatically on this day each month.",
            fontSize = 12.sp, color = Muted
        )
    }
}

@Composable
fun PotChip(p: com.bondarthur.budgetapp.data.Pot, selected: Boolean, big: Boolean, onClick: () -> Unit) {
    Chip(p.name, p.colorIndex, selected, big, onClick)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSavingScreen(vm: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val pots by vm.pots.collectAsState()
    val recent by vm.recentPots.collectAsState()

    var amount by remember { mutableStateOf("") }
    var potId by remember { mutableStateOf<Long?>(null) }
    var note by remember { mutableStateOf("") }
    var when_ by remember { mutableStateOf(LocalDateTime.now()) }
    var makeRecurring by remember { mutableStateOf(false) }
    var recDay by remember { mutableStateOf("1") }
    var newPotOpen by remember { mutableStateOf(false) }
    var confirmPot by remember { mutableStateOf<com.bondarthur.budgetapp.data.Pot?>(null) }
    var confirmSaved by remember { mutableStateOf(0.0) }
    var confirmGoal by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(confirmPot?.id, confirmSaved) {
        if (confirmPot != null) {
            delay(2200)
            onDone()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("New saving", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDone) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Ink)
                }
            }
            Spacer(Modifier.height(8.dp))

            Text(
                if (amount.isEmpty()) "$0" else "$amount",
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            AmountKeypad { amount = onKeypadKey(amount, it) }
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    DatePickerDialog(
                        context,
                        { _, y, m, d -> when_ = LocalDateTime.of(LocalDate.of(y, m + 1, d), when_.toLocalTime()) },
                        when_.year, when_.monthValue - 1, when_.dayOfMonth
                    ).show()
                }) {
                    Text(when_.format(DateTimeFormatter.ofPattern("EEE, MMM d")), color = Ink)
                }
                TextButton(onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m -> when_ = LocalDateTime.of(when_.toLocalDate(), LocalTime.of(h, m)) },
                        when_.hour, when_.minute, true
                    ).show()
                }) {
                    Text(when_.format(DateTimeFormatter.ofPattern("HH:mm")), color = Ink)
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            RecurringToggle(
                on = makeRecurring,
                day = recDay,
                onToggle = { makeRecurring = it },
                onDayChange = { recDay = it }
            )

            Spacer(Modifier.height(14.dp))

            if (recent.isNotEmpty()) {
                Text("Recent", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    recent.forEach { p ->
                        PotChip(p, selected = potId == p.id, big = true) { potId = p.id }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Text("Pots", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pots.forEach { p ->
                    PotChip(p, selected = potId == p.id, big = false) { potId = p.id }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { newPotOpen = true }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text("+ New pot", color = Ink, fontSize = 15.sp)
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val pot = pots.find { it.id == potId }
                    if (amt > 0.0 && pot != null) {
                        val savedBefore = vm.monthDepositsByPot.value[pot.id] ?: 0.0
                        vm.addDeposit(
                            pot.id, amt,
                            when_.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            note
                        )
                        if (makeRecurring) {
                            val day = (recDay.toIntOrNull() ?: 1).coerceIn(1, 31)
                            vm.addRecurring("saving", pot.id, amt, day, pot.name)
                        }
                        confirmPot = pot
                        confirmSaved = savedBefore + amt
                        confirmGoal = pot.goal
                        amount = ""
                        note = ""
                        potId = null
                        makeRecurring = false
                        recDay = "1"
                    }
                },
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0 && potId != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White)
            ) {
                Text("Save saving", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel \u2014 back to overview", color = Muted)
            }
            Spacer(Modifier.height(16.dp))
        }

        confirmPot?.let { pot ->
            val base = catColor(pot.colorIndex)
            val g = confirmGoal
            val bar = statusColor(base, g, confirmSaved)
            val ratio = if (g != null && g > 0) (confirmSaved / g).toFloat() else 0f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { onDone() },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Column(Modifier.padding(24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(base))
                            Spacer(Modifier.width(10.dp))
                            Text(pot.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Spacer(Modifier.height(16.dp))
                        if (g != null && g > 0) {
                            BudgetBar(ratio, bar)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                money(confirmSaved) + " of " + money(g) +
                                    "  (" + (ratio * 100).toInt() + "%)",
                                fontSize = 15.sp, color = Muted
                            )
                        } else {
                            Text(money(confirmSaved) + " saved this month", fontSize = 15.sp, color = Muted)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("tap to continue", fontSize = 11.sp, color = Muted)
                    }
                }
            }
        }
    }

    if (newPotOpen) {
        NewPotDialog(
            onDismiss = { newPotOpen = false },
            onCreate = { name, colorIdx, goal ->
                vm.addPot(name, colorIdx, goal) { newPotOpen = false }
            }
        )
    }
}

@Composable
fun NewCategoryDialog(onDismiss: () -> Unit, onCreate: (String, Int, Double?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var colorIdx by remember { mutableStateOf(-1) }
    var hasBudget by remember { mutableStateOf(false) }
    var budgetText by remember { mutableStateOf("300") }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New category") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text("Color", fontSize = 13.sp, color = Muted)
                ColorSwatchRow(selected = colorIdx, onSelect = { colorIdx = it })
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasBudget, onCheckedChange = { hasBudget = it })
                    Text("Monthly budget")
                }
                if (hasBudget) {
                    QuickAmountChips(selected = budgetText, onSelect = { budgetText = it.toString() })
                    Spacer(Modifier.height(10.dp))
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
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(
                            name.trim(),
                            if (colorIdx < 0) 0 else colorIdx,
                            if (hasBudget) budgetText.toDoubleOrNull() else null
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Create", color = Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
