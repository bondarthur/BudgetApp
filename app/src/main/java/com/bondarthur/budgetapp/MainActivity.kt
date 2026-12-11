package com.bondarthur.budgetapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bondarthur.budgetapp.data.Repo
import com.bondarthur.budgetapp.ui.AddSavingScreen
import com.bondarthur.budgetapp.ui.AddScreen
import com.bondarthur.budgetapp.ui.BudgetTheme
import com.bondarthur.budgetapp.ui.HistoryScreen
import com.bondarthur.budgetapp.ui.HomeScreen
import com.bondarthur.budgetapp.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(this)
        setContent {
            BudgetTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    var screen by remember { mutableStateOf("add") }
    val stack = remember { mutableStateListOf<String>() }

    fun push(s: String) {
        stack.add(screen)
        screen = s
    }
    fun pop() {
        screen = if (stack.isNotEmpty()) stack.removeAt(stack.size - 1) else "home"
    }

    BackHandler(enabled = screen != "add") { pop() }

    when (screen) {
        "add" -> AddScreen(vm = vm, onDone = { screen = "home" })
        "addSaving" -> AddSavingScreen(vm = vm, onDone = { screen = "home" })
        "home" -> HomeScreen(
            vm = vm,
            onAddSpending = { push("add") },
            onAddSaving = { push("addSaving") },
            onHistory = { tab -> push(if (tab == 1) "historySaving" else "history") },
            onSettings = { push("settings") }
        )
        "history" -> HistoryScreen(vm = vm, onBack = { pop() })
        "historySaving" -> HistoryScreen(vm = vm, onBack = { pop() }, mode = "savings")
        "settings" -> SettingsScreen(vm = vm, onBack = { pop() })
    }
}
