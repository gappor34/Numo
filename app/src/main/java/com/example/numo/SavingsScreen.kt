package com.example.numo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong

@Composable
fun SavingsScreen(vm: MainViewModel, onSettings: () -> Unit) {
    val month = vm.selectedMonth
    var cents by remember(month) { mutableStateOf((vm.savingFor(month) * 100).roundToLong()) }
    val current = vm.currentSavings()
    val history = vm.savingsHistory()
    val presets = listOf(0L, 50L, 100L, 150L, 200L)

    // prihranki po mesecih, razdeljeni po letih
    val years = history.map { it.month.year }.distinct() // najnovejše leto je prvo
    var pickedYear by remember { mutableStateOf<Int?>(null) }
    val year = pickedYear?.takeIf { it in years } ?: years.firstOrNull()
    var yearMenu by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    val yearRows = history.filter { it.month.year == year }

    fun update(c: Long) {
        cents = c
        vm.setSavingFor(month, c / 100.0)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Malo danes, več jutri", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Green)
                Text("Varčevanje", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            }
            PillButton("Nastavitve", onSettings)
        }

        // 1. Trenutni prihranki
        NumoCard(Modifier.fillMaxWidth(), color = NumoColors.Dark, border = false, waves = true, waveSeed = 11) {
            Column(Modifier.padding(22.dp)) {
                Text("Trenutni prihranki", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f))
                MoneyText(money(current), NumoColors.Lime, 52.sp, 28.sp)
                Text("Privarčevano do danes", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
            }
        }

        // 2. Nastavi mesečni znesek
        NumoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Nastavi mesečni znesek", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
                Text("Koliko želiš dati na stran v izbranem mesecu?", fontSize = 14.sp, color = NumoColors.Muted)

                val arrows = IconButtonDefaults.iconButtonColors(containerColor = NumoColors.Mint, contentColor = NumoColors.Dark)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ vm.selectedMonth = month.minusMonths(1) }, colors = arrows) {
                        Icon(Icons.Filled.KeyboardArrowLeft, "Prejšnji mesec")
                    }
                    Text(
                        "${month.title()} ▾", Modifier.weight(1f).clickable { showPicker = true }, textAlign = TextAlign.Center,
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NumoColors.Ink
                    )
                    IconButton({ vm.selectedMonth = month.plusMonths(1) }, colors = arrows) {
                        Icon(Icons.Filled.KeyboardArrowRight, "Naslednji mesec")
                    }
                }

                AmountBox(
                    cents, { update(it) }, tint = NumoColors.CardGreen,
                    label = "Znesek", suffix = "€", valueColor = NumoColors.Lime,
                    labelColor = Color.White.copy(alpha = 0.9f), suffixColor = Color.White.copy(alpha = 0.75f),
                    waves = true, dimWhenEmpty = false
                )
                // 0 € izbriše znesek za ta mesec
                ChoiceRow(
                    presets.map { "$it €" },
                    presets.indexOfFirst { it * 100 == cents }, { update(presets[it] * 100) }, vPad = 10
                )
                val prev = vm.savingFor(month.minusMonths(1))
                Button(
                    onClick = { vm.copyPreviousSaving(month); cents = (vm.savingFor(month) * 100).roundToLong() },
                    enabled = prev > 0, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NumoColors.Mint, contentColor = NumoColors.Dark,
                        disabledContainerColor = NumoColors.Soft, disabledContentColor = NumoColors.Muted
                    )
                ) {
                    Text(
                        if (prev > 0) "Kopiraj iz prejšnjega meseca" else "Prejšnji mesec nima cilja",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 3. Možnosti
        NumoCard(Modifier.fillMaxWidth()) {
            SwitchRow(
                "Odštej varčevanje od stanja",
                if (vm.deductSaving)
                    "Stanje na Domov je zmanjšano za varčevanje. Če je stanje v minusu, se za toliko zmanjšajo tudi prihranki."
                else "Varčevanje ne vpliva na stanje na Domov.",
                vm.deductSaving
            ) { vm.updateDeductSaving(it) }
        }

        // 4. Prihranki po mesecih (po letih)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Prihranki po mesecih", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            if (year != null) {
                Box {
                    if (years.size > 1) {
                        PillButton("$year ▾", { yearMenu = true }, container = NumoColors.Mint, contentColor = NumoColors.Dark)
                        DropdownMenu(expanded = yearMenu, onDismissRequest = { yearMenu = false }) {
                            years.forEach { y ->
                                DropdownMenuItem(
                                    text = { Text("$y", fontWeight = if (y == year) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = { pickedYear = y; yearMenu = false }
                                )
                            }
                        }
                    } else {
                        Text("$year", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NumoColors.Muted)
                    }
                }
            }
        }
        NumoCard(Modifier.fillMaxWidth()) {
            if (history.isEmpty()) {
                Text(
                    "Ko nastaviš mesečni znesek, se tukaj prikaže, koliko si vsak mesec dejansko privarčeval.",
                    Modifier.padding(14.dp), fontSize = 14.sp, color = NumoColors.Muted
                )
            }
            yearRows.forEachIndexed { i, h ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(h.month.title(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NumoColors.Ink)
                        if (h.saved < h.planned) {
                            Text("Načrtovano ${money(h.planned)}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = NumoColors.Muted)
                        }
                    }
                    Text(
                        "+" + money(h.saved), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = if (h.saved > 0) NumoColors.Green else NumoColors.Muted
                    )
                }
            }
            if (yearRows.isNotEmpty()) {
                // vrstica "Skupaj" z zelenim ozadjem do roba kartice
                Row(
                    Modifier.fillMaxWidth().background(NumoColors.Mint).padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Skupaj $year", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Dark)
                    Text("+" + money(yearRows.sumOf { it.saved }), fontSize = 17.sp, fontWeight = FontWeight.Black, color = NumoColors.Green)
                }
            }
        }
    }

    if (showPicker) {
        MonthPickerDialog(month, { vm.selectedMonth = it; showPicker = false }, { showPicker = false })
    }
}

@Composable
private fun SwitchRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NumoColors.Ink)
            Text(desc, fontSize = 13.sp, color = NumoColors.Muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NumoColors.Green)
        )
    }
}