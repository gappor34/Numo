package com.example.numo

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, onEditProfile: () -> Unit, onCategories: (Boolean) -> Unit, onPrivacy: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    var confirmReset by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current
    val toast = { m: String -> Toast.makeText(ctx, m, Toast.LENGTH_LONG).show() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(vm.exportJson().toByteArray()) }
                    ?: throw IllegalStateException("ni izhoda")
                toast("Podatki so izvoženi.")
            } catch (e: Exception) {
                toast("Izvoz ni uspel.")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null && vm.isValidBackup(text)) pendingImport = text
                else toast("Datoteka ni veljavna kopija aplikacije Numo.")
            } catch (e: Exception) {
                toast("Datoteke ni mogoče prebrati.")
            }
        }
    }
    FormScreen("Nastavitve", "Uredi račun, kategorije in prikaz aplikacije.", onBack) {
        Surface(Modifier.fillMaxWidth().clip(shape).clickable(onClick = onEditProfile), shape = shape, color = NumoColors.Dark) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(vm.userName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Uredi profil", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                }
                Icon(Icons.Filled.KeyboardArrowRight, null, tint = Color.White)
            }
        }
        FieldLabel("Kategorije")
        NumoCard(Modifier.fillMaxWidth()) {
            InfoRow("Kategorije prihodkov", "${vm.incomeCats.size}", labelColor = NumoColors.Green) { onCategories(true) }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
            InfoRow("Kategorije odhodkov", "${vm.expenseCats.size}", labelColor = NumoColors.Red) { onCategories(false) }
        }
        FieldLabel("Podatki")
        NumoCard(Modifier.fillMaxWidth()) {
            ActionRow("Zasebnost", "Kako Numo ravna s tvojimi podatki.", NumoColors.Ink) { onPrivacy() }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
            ActionRow("Izvozi podatke", "Shrani varnostno kopijo v datoteko.", NumoColors.Ink) {
                exportLauncher.launch("numo-podatki-${LocalDate.now()}.json")
            }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
            ActionRow("Uvozi podatke", "Naloži kopijo iz datoteke. Obstoječi podatki bodo zamenjani.", NumoColors.Ink) {
                importLauncher.launch(arrayOf("*/*"))
            }
            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
            ActionRow("Izbriši vse podatke", "Izbriše transakcije, naročnine, varčevanje in profil.", NumoColors.Red) {
                confirmReset = true
            }
        }
    }

    pendingImport?.let { text ->
        ConfirmDialog(
            "Obstoječi podatki bodo zamenjani s podatki iz datoteke. Tega ni mogoče razveljaviti.",
            onConfirm = {
                pendingImport = null
                toast(if (vm.importJson(text)) "Podatki so uvoženi." else "Uvoz ni uspel.")
            },
            onDismiss = { pendingImport = null },
            title = "Uvozim podatke?", confirmLabel = "Uvozi"
        )
    }

    if (confirmReset) {
        ConfirmDialog(
            "Vsi tvoji podatki bodo trajno izbrisani in aplikacija se vrne na začetek. Tega ni mogoče razveljaviti.",
            onConfirm = { confirmReset = false; vm.resetAll() },
            onDismiss = { confirmReset = false },
            title = "Izbrišem vse podatke?", confirmLabel = "Izbriši vse"
        )
    }
}

@Composable
private fun ActionRow(title: String, desc: String, titleColor: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(desc, fontSize = 13.sp, color = NumoColors.Muted)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = titleColor)
    }
}

@Composable
private fun InfoRow(label: String, value: String, labelColor: Color = NumoColors.Ink, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = labelColor)
        Text(value, fontSize = 14.sp, color = NumoColors.Muted)
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = NumoColors.Muted)
    }
}

@Composable
fun EditProfileScreen(vm: MainViewModel, onBack: () -> Unit) {
    var name by remember { mutableStateOf(vm.userName) }
    var gender by remember { mutableStateOf<Gender?>(vm.gender) }
    FormScreen(
        "Uredi profil", null, onBack,
        bottom = {
            PrimaryButton("Shrani", { vm.saveProfile(name, gender!!); onBack() }, enabled = isValidName(name) && gender != null)
        }
    ) {
        ProfileFields(name, { name = it }, gender, { gender = it })
    }
}

/** Urejanje kategorij: dodajanje in brisanje (podrs v levo). */
@Composable
fun CategoriesScreen(vm: MainViewModel, income: Boolean, onBack: () -> Unit) {
    val list = if (income) vm.incomeCats else vm.expenseCats
    var toDelete by remember { mutableStateOf<String?>(null) }
    var showNew by remember { mutableStateOf(false) }

    FormScreen(
        if (income) "Kategorije prihodkov" else "Kategorije odhodkov",
        "Dodaj novo kategorijo ali podrsaj obstoječo v levo, če jo želiš izbrisati.",
        onBack,
        bottom = { PrimaryButton("Nova kategorija", { showNew = true }) }
    ) {
        NumoCard(Modifier.fillMaxWidth()) {
            list.forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
                if (list.size > 1) {
                    SwipeToDelete({ toDelete = c }) {
                        Text(c, Modifier.fillMaxWidth().padding(14.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Ink)
                    }
                } else {
                    Text(c, Modifier.fillMaxWidth().padding(14.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = NumoColors.Ink)
                }
            }
        }
        if (list.size <= 1) Text("Ostati mora vsaj ena kategorija.", fontSize = 13.sp, color = NumoColors.Muted)
    }

    toDelete?.let { c ->
        ConfirmDialog(
            "Izbrišem kategorijo „$c“? Obstoječe transakcije ostanejo nespremenjene, nove pa je ne bodo mogle več izbrati.",
            onConfirm = { vm.deleteCategory(c, income); toDelete = null },
            onDismiss = { toDelete = null }
        )
    }
    if (showNew) {
        NewCategoryDialog(
            existing = list.toList(),
            onAdd = { if (income) vm.addIncomeCategory(it) else vm.addCategory(it); showNew = false },
            onDismiss = { showNew = false }
        )
    }
}

/** Zaslon z informacijami o zasebnosti in pravicah uporabnika. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    FormScreen("Zasebnost", "Kako Numo ravna s tvojimi podatki.", onBack) {
        NumoCard(Modifier.fillMaxWidth(), color = NumoColors.Dark, border = false, waves = true) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Podatki ostanejo v telefonu", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Lime)
                Text(
                    "Vsi tvoji vnosi so shranjeni samo na tvoji napravi. Aplikacija ne zahteva računa ali interneta " +
                            "in podatkov ne pošilja na noben strežnik.",
                    fontSize = 14.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
        PrivacyCard(
            "Kaj shranjujemo",
            "Ime in spol (za pozdrav), transakcije (znesek, kategorija, datum in opomba), naročnine, " +
                    "mesečne cilje varčevanja in tvoje kategorije."
        )
        PrivacyCard(
            "Česa ne zbiramo",
            "Ne zbiramo lokacije, stikov, podatkov o napravi ali plačilnih podatkov. Aplikacija nima oglasov " +
                    "ali sledilnikov in podatkov ne deli s tretjimi osebami."
        )
        PrivacyCard(
            "Tvoje pravice",
            "Podatke lahko kadarkoli izvoziš v datoteko (pravica do prenosljivosti), posamezne vnose izbrišeš " +
                    "ali vse podatke trajno izbrišeš v Nastavitvah (pravica do izbrisa)."
        )
        PrivacyCard(
            "Varnost",
            "Podatki so v zasebni shrambi aplikacije in drugim aplikacijam niso dostopni. Ob odstranitvi aplikacije " +
                    "se izbrišejo. Če imaš v telefonu vklopljeno Googlovo varnostno kopiranje, lahko Android podatke " +
                    "aplikacije kopira v tvoj račun. Izvožena datoteka ni šifrirana, zato jo hrani na varnem mestu."
        )
    }
}

@Composable
private fun PrivacyCard(title: String, text: String) {
    NumoCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
            Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = NumoColors.Muted)
        }
    }
}