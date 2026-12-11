package com.bondarthur.budgetapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

data class Slice(val color: Color, val value: Double)

@Composable
fun DonutChart(slices: List<Slice>, total: Double, modifier: Modifier = Modifier, label: String = "spent") {
    Box(modifier = modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 30.dp.toPx()
            val inset = stroke / 2 + 6
            val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
            val topLeft = Offset(inset, inset)
            if (total <= 0.0) {
                drawArc(
                    color = Muted.copy(alpha = 0.15f),
                    startAngle = -90f, sweepAngle = 360f, useCenter = false,
                    topLeft = topLeft, size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            } else {
                var start = -90f
                slices.forEach { s ->
                    val sweep = (s.value / total * 360.0).toFloat()
                    if (sweep > 0.05f) {
                        drawArc(
                            color = s.color,
                            startAngle = start,
                            sweepAngle = maxOf(sweep - 1.5f, 0.5f),
                            useCenter = false,
                            topLeft = topLeft, size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                    }
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(moneyShort(total), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 13.sp, color = Muted)
        }
    }
}

@Composable
fun BudgetBar(ratio: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Hairline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAmountChips(selected: String, onSelect: (Int) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(50, 100, 200, 300, 500).forEach { v ->
            val sel = selected == v.toString()
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sel) Accent else MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = 1.dp,
                        color = if (sel) Accent else Hairline,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(v) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    "$" + v,
                    color = if (sel) Color.White else Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun Chip(
    label: String,
    colorIndex: Int,
    selected: Boolean,
    big: Boolean,
    onClick: () -> Unit
) {
    val base = catColor(colorIndex)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) base else base.copy(alpha = 0.22f))
            .clickable(onClick = onClick)
            .padding(horizontal = if (big) 22.dp else 16.dp, vertical = if (big) 14.dp else 10.dp)
    ) {
        Text(
            label,
            color = if (selected) Color.White else Ink,
            fontSize = if (big) 16.sp else 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun PotRow(
    name: String,
    colorIndex: Int,
    saved: Double,
    goal: Double?,
    total: Double,
    recurringNote: String?,
    onClick: () -> Unit
) {
    val base = catColor(colorIndex)
    val bar = statusColor(base, goal, saved)
    val ratio = if (goal != null && goal > 0) (saved / goal).toFloat() else 0f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(base))
            Spacer(Modifier.width(10.dp))
            Text(name, modifier = Modifier.weight(1f), fontSize = 16.sp)
            Text(
                if (goal != null && goal > 0) moneyShort(saved) + " / " + moneyShort(goal)
                else moneyShort(saved),
                fontSize = 14.sp, color = Muted
            )
        }
        Spacer(Modifier.height(7.dp))
        BudgetBar(ratio, bar)
        if (total > 0.0 || recurringNote != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                listOfNotNull(
                    if (total > 0.0) "Total " + moneyShort(total) else null,
                    recurringNote
                ).joinToString("  \u00b7  "),
                fontSize = 12.sp, color = Muted
            )
        }
    }
}

@Composable
fun CategoryRow(name: String, colorIndex: Int, spent: Double, budget: Double?, onClick: () -> Unit) {
    val base = catColor(colorIndex)
    val bar = statusColor(base, budget, spent)
    val ratio = if (budget != null && budget > 0) (spent / budget).toFloat() else 0f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(base))
            Spacer(Modifier.width(10.dp))
            Text(name, modifier = Modifier.weight(1f), fontSize = 16.sp)
            Text(
                if (budget != null && budget > 0) moneyShort(spent) + " / " + moneyShort(budget)
                else moneyShort(spent),
                fontSize = 14.sp, color = Muted
            )
        }
        Spacer(Modifier.height(7.dp))
        BudgetBar(ratio, bar)
    }
}

@Composable
fun AmountKeypad(onKey: (String) -> Unit) {
    val keys = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "⌫")
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        keys.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { k ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .clickable { onKey(k) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(k, fontSize = 26.sp, color = Ink)
                    }
                }
            }
        }
    }
}

fun onKeypadKey(current: String, key: String): String = when (key) {
    "⌫" -> current.dropLast(1)
    "." -> if (current.contains('.')) current else if (current.isEmpty()) "0." else current + "."
    else -> if (current == "0") key else if (current.length >= 9) current else current + key
}

@Composable
fun ColorSwatchRow(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp)
    ) {
        Palette.indices.forEach { i ->
            val c = catColor(i)
            Box(
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (selected == i) 3.dp else 0.dp,
                        color = if (selected == i) Ink else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable { onSelect(i) }
            )
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 12.sp,
        color = Muted,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 22.dp, bottom = 6.dp)
    )
}

@Composable
fun AmountEntryDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(12.dp))
                Text(
                    if (amount.isEmpty()) "$0" else "$amount",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                AmountKeypad { amount = onKeypadKey(amount, it) }
                Spacer(Modifier.height(12.dp))
                Row {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    TextButton(
                        onClick = { onSave(amount.toDoubleOrNull() ?: 0.0); onDismiss() },
                        enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0
                    ) { Text("Save", color = Accent) }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(title: String, text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text("Delete", color = OverRed)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep") } }
    )
}
