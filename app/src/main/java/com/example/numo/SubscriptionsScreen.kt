package com.example.numo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

@Composable
fun SubscriptionsScreen(vm: MainViewModel, onSettings: () -> Unit, onEdit: (Subscription) -> Unit) {
    val today = LocalDate.now()
    val items = vm.subscriptions.filter { !it.isPaused }.sortedBy { it.nextDue(today) } // aktivne
    val paused = vm.subscriptions.filter { it.isPaused }
    val thisMonth = vm.selectedMonth // mesec, izbran na Domov
    // mesečne naročnine štejejo vsak mesec, letne v celoti v mesecu plačila; prekinjenih mesecev ni
    val monthlyTotal = vm.subscriptions.sumOf { s -> s.paymentIn(thisMonth)?.let { d -> s.amountOn(d) } ?: 0.0 }
    val yearlyTotal = items.sumOf { if (it.period == Period.MONTHLY) it.currentAmount(today) * 12 else it.currentAmount(today) }
    var toDelete by remember { mutableStateOf<Subscription?>(null) }
    var nextOpen by remember { mutableStateOf(false) }
    var pausedOpen by remember { mutableStateOf(false) }
    // naročnine, ki zapadejo na najbližji dan (lahko jih je več)
    val nextDate = items.firstOrNull()?.nextDue(today)
    val nextList = items.filter { it.nextDue(today) == nextDate }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Pregled rednih plačil", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Green)
                Text("Naročnine", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            }
            PillButton("Nastavitve", onSettings)
        }

        NumoCard(Modifier.fillMaxWidth(), color = NumoColors.Burgundy, border = false, waves = true) {
            Column(Modifier.padding(22.dp)) {
                Text("Skupni mesečni strošek", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.9f))
                Text(thisMonth.title(), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = NumoColors.Rose.copy(alpha = 0.8f))
                MoneyText(signed(monthlyTotal, false), NumoColors.Rose, 48.sp, 26.sp)
                Text(
                    activeSubsText(items.size) + " · " + money(yearlyTotal) + " na leto",
                    fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f)
                )
            }
        }

        // Naslednja plačila: zaprto kaže samo datum in skupni znesek, odprto tudi kaj je za plačati
        if (nextDate != null && nextList.isNotEmpty()) {
            NumoCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().clickable { nextOpen = !nextOpen }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (nextList.size == 1) "Naslednje plačilo" else "Naslednja plačila",
                            fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink
                        )
                        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(NumoColors.RedBg).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(nextDate.long(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NumoColors.Red)
                        }
                    }
                    Text(
                        signed(nextList.sumOf { it.amountOn(nextDate) }, false),
                        fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Red
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (nextOpen) "▴" else "▾", fontSize = 16.sp, color = NumoColors.Muted)
                }
                if (nextOpen) {
                    HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
                    nextList.forEach { n ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(n.name, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Ink)
                            Text(signed(n.amountOn(nextDate), false), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NumoColors.Red)
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Aktivne naročnine", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            Text("PO DATUMU PLAČILA", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NumoColors.Muted)
        }

        NumoCard(Modifier.fillMaxWidth()) {
            if (items.isEmpty()) Text("Ni aktivnih naročnin.", Modifier.padding(14.dp), color = NumoColors.Muted, fontSize = 15.sp)
            items.forEachIndexed { i, s ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
                val next = s.nextDue(today)
                SwipeToDelete({ toDelete = s }) {
                    HoldRow({ onEdit(s) }) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NumoColors.Ink)
                            Text("${next.short()} ${next.year}", fontSize = 13.sp, color = NumoColors.Muted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(signed(s.currentAmount(today), false), color = NumoColors.Red, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(if (s.period == Period.MONTHLY) "na mesec" else "na leto", fontSize = 12.sp, color = NumoColors.Muted)
                        }
                    }
                }
            }
        }

        if (items.isNotEmpty() || paused.isNotEmpty()) {
            Text("Drži naročnino za urejanje, podrsaj jo v levo za izbris.", fontSize = 13.sp, color = NumoColors.Muted)
        }

        // Prekinjene naročnine
        if (paused.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().clickable { pausedOpen = !pausedOpen },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Prekinjene naročnine (${paused.size})", Modifier.weight(1f),
                    fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink
                )
                Text(if (pausedOpen) "▴" else "▾", fontSize = 16.sp, color = NumoColors.Muted)
            }
            if (pausedOpen) {
                NumoCard(Modifier.fillMaxWidth()) {
                    paused.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
                        val since = s.pausedSince()
                        SwipeToDelete({ toDelete = s }) {
                            HoldRow({ onEdit(s) }) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NumoColors.Muted)
                                    if (since != null) {
                                        Text("Prekinjena od ${since.short()} ${since.year}", fontSize = 13.sp, color = NumoColors.Muted)
                                    }
                                }
                                PillButton(
                                    "Obnovi", { vm.resumeSubscription(s.id) },
                                    container = NumoColors.Mint, contentColor = NumoColors.Dark, fontSize = 13
                                )
                            }
                        }
                    }
                }
                Text("Meseci, ko je naročnina prekinjena, se ne štejejo.", fontSize = 13.sp, color = NumoColors.Muted)
            }
        }
    }

    toDelete?.let { s ->
        ConfirmDialog(
            "Izbrišem naročnino „${s.name}“?",
            onConfirm = { vm.deleteSubscription(s); toDelete = null },
            onDismiss = { toDelete = null }
        )
    }
}

@Composable
fun AddSubscriptionScreen(vm: MainViewModel, editing: Subscription? = null, onBack: () -> Unit) {
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var cents by remember { mutableStateOf(editing?.let { (it.currentAmount() * 100).roundToLong() } ?: 0L) }
    var periodIdx by remember { mutableIntStateOf(editing?.period?.ordinal ?: 0) }
    var date by remember { mutableStateOf<LocalDate?>(editing?.firstPayment) }
    var changeFrom by remember { mutableStateOf(editing?.let { YearMonth.from(it.nextDue()) } ?: YearMonth.now()) }
    var showDate by remember { mutableStateOf(false) }
    var showMonth by remember { mutableStateOf(false) }
    var confirmPause by remember { mutableStateOf(false) }
    val value = cents / 100.0
    val period = Period.values()[periodIdx]
    val amountChanged = editing != null && cents != (editing.currentAmount() * 100).roundToLong()

    FormScreen(
        if (editing == null) "Dodaj naročnino" else "Uredi naročnino",
        "Vnesi podatke o ponavljajočem se plačilu.", onBack,
        bottom = {
            PrimaryButton(
                if (editing == null) "Shrani naročnino" else "Shrani spremembe",
                {
                    if (editing == null) {
                        vm.addSubscription(Subscription(name = name.trim(), amount = value, period = period, firstPayment = date!!))
                    } else {
                        var updated = editing.copy(name = name.trim(), period = period, firstPayment = date!!)
                        // nov znesek velja od izbranega meseca naprej, prejšnji meseci ostanejo po starem
                        if (amountChanged) updated = updated.withAmountFrom(value, changeFrom)
                        vm.updateSubscription(updated)
                    }
                    onBack()
                },
                enabled = name.isNotBlank() && cents > 0 && date != null
            )
        }
    ) {
        AmountBox(
            cents, { cents = it }, tint = NumoColors.Burgundy,
            label = if (period == Period.MONTHLY) "Znesek na mesec" else "Znesek na leto",
            valueColor = NumoColors.Rose,
            labelColor = Color.White.copy(alpha = 0.9f), suffixColor = Color.White.copy(alpha = 0.75f),
            waves = true
        )
        if (amountChanged) {
            FieldLabel("Nov znesek velja od")
            PickerField(changeFrom.title(), "Izberi mesec") { showMonth = true }
            Text("Plačila pred tem mesecem ostanejo po starem znesku.", fontSize = 13.sp, color = NumoColors.Muted)
        }
        FieldLabel("Ime naročnine")
        NumoField(name, { name = it }, "Npr. Spotify")
        FieldLabel("Pogostost obračuna")
        ChoiceRow(listOf("Mesečna", "Letna"), periodIdx, { periodIdx = it })
        FieldLabel("Datum prvega plačila")
        PickerField(date?.format(dateFormatter), "Izberi datum") { showDate = true }
        Text(
            "Plačila se štejejo od tega meseca naprej, prejšnji meseci ostanejo nespremenjeni.",
            fontSize = 13.sp, color = NumoColors.Muted
        )

        if (editing != null) {
            Spacer(Modifier.height(4.dp))
            if (editing.isPaused) {
                PrimaryButton("Obnovi naročnino", { vm.resumeSubscription(editing.id); onBack() })
                Text(
                    "Meseci, ko je bila naročnina prekinjena, se ne štejejo.",
                    fontSize = 13.sp, color = NumoColors.Muted
                )
            } else {
                Button(
                    onClick = { confirmPause = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NumoColors.RedBg, contentColor = NumoColors.Red)
                ) { Text("Prekini naročnino", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showDate) NumoDatePicker(date ?: LocalDate.now(), { date = it }, { showDate = false })
    if (showMonth) MonthPickerDialog(changeFrom, { changeFrom = it; showMonth = false }, { showMonth = false })
    if (confirmPause && editing != null) {
        ConfirmDialog(
            "Od jutri naprej se naročnina ne bo več zaračunavala. Pretekla plačila ostanejo. " +
                    "Obnoviš jo lahko med prekinjenimi naročninami.",
            onConfirm = { confirmPause = false; vm.pauseSubscription(editing.id); onBack() },
            onDismiss = { confirmPause = false },
            title = "Prekinem naročnino?", confirmLabel = "Prekini"
        )
    }
}