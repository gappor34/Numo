package com.example.numo

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import kotlin.math.roundToLong
import java.time.YearMonth

@Composable
fun AllTransactionsScreen(vm: MainViewModel, onEdit: (Transaction) -> Unit, onBack: () -> Unit) {
    var filter by remember { mutableIntStateOf(0) } // 0 vse, 1 prihodki, 2 odhodki
    var toDelete by remember { mutableStateOf<Transaction?>(null) }
    val month = vm.selectedMonth
    val list = vm.transactionsWithSubs(month).filter {
        when (filter) { 1 -> it.isIncome; 2 -> !it.isIncome; else -> true }
    }

    FormScreen("Vse transakcije", month.title(), onBack) {
        ChoiceRow(listOf("Vse", "Prihodki", "Odhodki"), filter, { filter = it }, dark = true, vPad = 10)
        TxCard(list, "Ni vnosov.", onDelete = { toDelete = it }, onEdit = onEdit)
        if (list.isNotEmpty()) Text("Podrsaj vnos v levo za izbris, drži ga za urejanje.", fontSize = 13.sp, color = NumoColors.Muted)
    }

    toDelete?.let { t ->
        ConfirmDialog(
            deleteText(t),
            onConfirm = { vm.deleteTransaction(t); toDelete = null },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
fun AddTransactionScreen(vm: MainViewModel, income: Boolean, editing: Transaction? = null, onBack: () -> Unit) {
    var cents by remember { mutableStateOf(editing?.let { (it.amount * 100).roundToLong() } ?: 0L) }
    var date by remember {
        mutableStateOf(
            editing?.date
                ?: if (vm.selectedMonth == YearMonth.now()) LocalDate.now() else vm.selectedMonth.atDay(1)
        )
    }
    var category by remember { mutableStateOf<String?>(editing?.category) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var showDate by remember { mutableStateOf(false) }
    var showCats by remember { mutableStateOf(false) }
    var showNewCat by remember { mutableStateOf(false) }
    val value = cents / 100.0

    FormScreen(
        when {
            editing != null -> if (income) "Uredi prihodek" else "Uredi odhodek"
            income -> "Dodaj prihodek"
            else -> "Dodaj odhodek"
        },
        if (income) "Zabeleži, koliko si prejel in od kod." else "Zabeleži, koliko si porabil in za kaj.",
        onBack,
        bottom = {
            PrimaryButton(
                when {
                    editing != null -> "Shrani spremembe"
                    income -> "Shrani prihodek"
                    else -> "Shrani odhodek"
                },
                {
                    if (editing != null) {
                        vm.updateTransaction(editing.copy(amount = value, category = category!!, note = note.trim(), date = date))
                    } else {
                        vm.addTransaction(
                            Transaction(amount = value, isIncome = income, category = category!!, note = note.trim(), date = date)
                        )
                    }
                    onBack()
                },
                enabled = cents > 0 && category != null
            )
        }
    ) {
        AmountBox(
            cents, { cents = it },
            tint = if (income) NumoColors.CardGreen else NumoColors.Burgundy,
            valueColor = if (income) NumoColors.Lime else NumoColors.Rose,
            labelColor = Color.White.copy(alpha = 0.9f), suffixColor = Color.White.copy(alpha = 0.75f),
            waves = true
        )
        FieldLabel("Datum")
        PickerField(date.format(dateFormatter), "Izberi datum") { showDate = true }
        FieldLabel("Kategorija")
        PickerField(category, "Izberi kategorijo") { showCats = true }
        Text(
            "Nova kategorija", Modifier.clickable { showNewCat = true },
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Green
        )
        FieldLabel("Opomba (neobvezno)")
        NumoField(note, { note = it }, if (income) "Npr. plača za december" else "Npr. tedenski nakup")
    }

    if (showDate) NumoDatePicker(date, { date = it }, { showDate = false })
    if (showCats) CategoryDialog(
        if (income) vm.incomeCategories() else vm.expenseCategories(),
        { category = it; showCats = false }, { showCats = false }
    )
    if (showNewCat) NewCategoryDialog(
        existing = if (income) vm.incomeCategories() else vm.expenseCategories(),
        onAdd = { if (income) vm.addIncomeCategory(it) else vm.addCategory(it); category = it; showNewCat = false },
        onDismiss = { showNewCat = false }
    )
}

@Composable
private fun CategoryDialog(options: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color.White,
        title = { Text("Izberi kategorijo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { c ->
                    Text(c, Modifier.fillMaxWidth().clickable { onPick(c) }.padding(vertical = 12.dp), fontSize = 17.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onDismiss) { Text("Prekliči") } }
    )
}

@Composable
fun NewCategoryDialog(existing: List<String>, onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val clean = text.trim()
    val duplicate = existing.any { it.equals(clean, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color.White,
        title = { Text("Nova kategorija") },
        text = {
            NumoField(
                text, { text = it.take(20) }, "Ime kategorije",
                supporting = if (duplicate) "Ta kategorija že obstaja." else null
            )
        },
        confirmButton = {
            TextButton({ onAdd(clean.replaceFirstChar { it.uppercase() }) }, enabled = clean.isNotEmpty() && !duplicate) { Text("Dodaj") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Prekliči") } }
    )
}