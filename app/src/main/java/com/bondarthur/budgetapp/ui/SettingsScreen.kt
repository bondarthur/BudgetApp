package com.bondarthur.budgetapp.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material3.Slider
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
        Text("Tap a category for fine-tuning; drag the slider to set its monthly budget.", fontSize = 12.sp, color = Muted)
        categories.forEach { c ->
            var local by remember(c.id, c.budget) { mutableStateOf((c.budget ?: 0.0).toFloat()) }
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { pendingDelete = null }) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(catColor(c.colorIndex)))
                    Spacer(Modifier.width(10.dp))
                    Text(c.name, modifier = Modifier.weight(1f), fontSize = 15.sp)
                    Text(
                        if (c.budget != null) moneyShort(spent[c.id] ?: 0.0) + " / " + moneyShort(c.budget)
                        else "no budget",
                        fontSize = 13.sp, color = Muted
                    )
                }
                Slider(
                    value = local,
                    onValueChange = { local = it },
                    onValueChangeFinished = { vm.setBudget(c.id, if (local < 1f) null else local.toDouble()) },
                    valueRange = 0f..1000f
                )
            }
        }

        SectionLabel("Recurring")
        val activeRec = recurring.filter { it.active }
        if (activeRec.isEmpty()) {
            Text("None yet. Set them on a category via spending habits or on a pot in Savings.", fontSize = 13.sp, color = Muted)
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
}
