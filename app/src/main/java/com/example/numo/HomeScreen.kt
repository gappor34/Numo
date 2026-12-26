package com.example.numo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun HomeScreen(vm: MainViewModel, onSettings: () -> Unit, onAllTx: () -> Unit, onEdit: (Transaction) -> Unit) {
    val month = vm.selectedMonth
    val list = vm.transactionsWithSubs(month)
    val income = list.filter { it.isIncome }.sumOf { it.amount }
    val expenses = list.filter { !it.isIncome }.sumOf { it.amount }
    val saving = vm.savingFor(month)
    val available = income - expenses - (if (vm.deductSaving) saving else 0.0)
    var pickMonth by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Transaction?>(null) }
    val today = LocalDate.now()
    val upcoming = vm.dueSoon(3).sortedBy { it.nextDue(today) } // samo tiste, ki zapadejo v 3 dneh; najbližja je zgoraj
    val negative = available < 0

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(vm.greeting(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Green)
                Text("Domov", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("${month.shortTitle()} ▾", { pickMonth = true })
                PillButton("Nastavitve", onSettings)
            }
        }

        // Stanje
        NumoCard(
            Modifier.fillMaxWidth(),
            color = if (negative) NumoColors.BurgundyDark else NumoColors.Dark,
            border = false, waves = true
        ) {
            Column(Modifier.padding(22.dp)) {
                Text("Stanje", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f))
                MoneyText(money(available), if (negative) NumoColors.Rose else NumoColors.Lime, 56.sp, 30.sp)
            }
        }

        // Prihodki, odhodki, varčevanje
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumoCard(Modifier.weight(1f), color = NumoColors.CardGreen, border = false, waves = true) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
                        Text("Prihodki", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.9f))
                        MoneyText(signed(income, true), NumoColors.Lime, 22.sp, 13.sp, FontWeight.ExtraBold)
                    }
                }
                NumoCard(Modifier.weight(1f), color = NumoColors.Burgundy, border = false, waves = true) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
                        Text("Odhodki", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.9f))
                        MoneyText(signed(expenses, false), NumoColors.Rose, 22.sp, 13.sp, FontWeight.ExtraBold)
                    }
                }
            }
            NumoCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (vm.deductSaving) "Varčevanje (odšteto)" else "Varčevanje (ni odšteto)",
                        Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Ink
                    )
                    Text(money(saving), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NumoColors.Green)
                }
            }
        }

        // Zadnje transakcije
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Zadnje transakcije", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            PillButton("Poglej vse", onAllTx, container = NumoColors.Mint, contentColor = NumoColors.Dark, fontSize = 12)
        }
        TxCard(list.take(3), "V tem mesecu še ni vnosov.", onDelete = { toDelete = it }, onEdit = onEdit)

        // Prihajajoče naročnine
        if (upcoming.isNotEmpty()) {
            Text("Prihajajoče naročnine", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            NumoCard(Modifier.fillMaxWidth()) {
                upcoming.forEachIndexed { i, s ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NumoColors.Ink)
                            Text("${s.nextDue(today).short()} · Naročnina", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = NumoColors.Muted)
                        }
                        Text(signed(s.amountOn(s.nextDue(today)), false), color = NumoColors.Red, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }

    toDelete?.let { t ->
        ConfirmDialog(
            deleteText(t),
            onConfirm = { vm.deleteTransaction(t); toDelete = null },
            onDismiss = { toDelete = null }
        )
    }

    if (pickMonth) {
        MonthPickerDialog(month, { vm.selectedMonth = it; pickMonth = false }, { pickMonth = false })
    }
}