package com.example.numo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        setContent { NumoTheme { NumoRoot(vm) } }
    }
}

sealed interface Overlay {
    object Settings : Overlay
    object EditProfile : Overlay
    object AllTx : Overlay
    object Privacy : Overlay
    data class EditSub(val id: String) : Overlay
    data class EditTx(val id: String) : Overlay
    object AddSub : Overlay
    data class AddTx(val income: Boolean) : Overlay
    data class Categories(val income: Boolean) : Overlay
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NumoRoot(vm: MainViewModel) {
    var splash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) { if (splash) { delay(1200); splash = false } }

    Box(Modifier.fillMaxSize().background(NumoColors.Bg)) {
        // mehek prehod: začetni zaslon se razblinja, vsebina se pojavlja
        Crossfade(targetState = splash, animationSpec = tween(600), label = "splash") { isSplash ->
            if (isSplash) {
                SplashScreen()
            } else {
                Box(
                    Modifier.fillMaxSize().background(NumoColors.Bg)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                ) {
                    if (!vm.onboarded) OnboardingFlow(vm) else NumoApp(vm)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumoApp(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val stack = remember { mutableStateListOf<Overlay>() }
    var showChoice by remember { mutableStateOf(false) }

    fun push(o: Overlay) { stack.add(o) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    // dolg pritisk na transakcijo; plačilo naročnine odpre urejanje naročnine
    fun editTransaction(t: Transaction) {
        if (t.id.startsWith("sub:")) push(Overlay.EditSub(t.id.split(":")[1])) else push(Overlay.EditTx(t.id))
    }
    BackHandler(enabled = stack.isNotEmpty()) { pop() }

    when (val top = stack.lastOrNull()) {
        null -> Column(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> HomeScreen(
                        vm, onSettings = { push(Overlay.Settings) }, onAllTx = { push(Overlay.AllTx) },
                        onEdit = { editTransaction(it) }
                    )
                    1 -> SubscriptionsScreen(
                        vm, onSettings = { push(Overlay.Settings) },
                        onEdit = { push(Overlay.EditSub(it.id)) }
                    )
                    else -> SavingsScreen(vm) { push(Overlay.Settings) }
                }
            }
            if (tab < 2) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    PrimaryButton(
                        if (tab == 0) "Dodaj transakcijo" else "Dodaj naročnino",
                        { if (tab == 0) showChoice = true else push(Overlay.AddSub) }
                    )
                }
            }
            BottomTabs(tab) { tab = it }
        }
        Overlay.Settings -> SettingsScreen(
            vm, onBack = { pop() }, onEditProfile = { push(Overlay.EditProfile) },
            onCategories = { push(Overlay.Categories(it)) }, onPrivacy = { push(Overlay.Privacy) }
        )
        Overlay.EditProfile -> EditProfileScreen(vm) { pop() }
        Overlay.AllTx -> AllTransactionsScreen(vm, onEdit = { editTransaction(it) }) { pop() }
        Overlay.Privacy -> PrivacyScreen { pop() }
        is Overlay.EditTx -> {
            val tx = vm.transactions.firstOrNull { it.id == top.id }
            if (tx != null) AddTransactionScreen(vm, tx.isIncome, tx) { pop() }
        }
        is Overlay.EditSub -> {
            val sub = vm.subscriptions.firstOrNull { it.id == top.id }
            if (sub != null) AddSubscriptionScreen(vm, sub) { pop() }
        }
        Overlay.AddSub -> AddSubscriptionScreen(vm) { pop() }
        is Overlay.AddTx -> AddTransactionScreen(vm, top.income) { pop() }
        is Overlay.Categories -> CategoriesScreen(vm, top.income) { pop() }
    }

    if (showChoice) {
        ModalBottomSheet(onDismissRequest = { showChoice = false }, containerColor = Color.White) {
            Column(
                Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Dodaj transakcijo", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
                Text("Najprej izberi vrsto transakcije.", fontSize = 14.sp, color = NumoColors.Muted)
                TypeCard("Prihodek", "Denar, ki ga prejmeš", NumoColors.CardGreen, NumoColors.Lime, "+", NumoColors.Dark) { showChoice = false; push(Overlay.AddTx(true)) }
                TypeCard("Odhodek", "Denar, ki ga porabiš", NumoColors.Burgundy, NumoColors.Rose, "−", NumoColors.Burgundy) { showChoice = false; push(Overlay.AddTx(false)) }
            }
        }
    }
}

@Composable
private fun TypeCard(
    title: String, subtitle: String, color: Color,
    tileColor: Color, tileText: String, tileTextColor: Color, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxWidth().clip(shape).background(color).clickable(onClick = onClick)) {
        Row(Modifier.waves().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tileColor),
                contentAlignment = Alignment.Center
            ) { Text(tileText, color = tileTextColor, fontSize = 24.sp, fontWeight = FontWeight.Black) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text(subtitle, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.85f))
            }
            Icon(Icons.Filled.KeyboardArrowRight, null, tint = Color.White)
        }
    }
}

@Composable
private fun BottomTabs(tab: Int, onTab: (Int) -> Unit) {
    Surface(
        color = Color.White, shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Domov", "Naročnine", "Varčevanje").forEachIndexed { i, label ->
                val sel = i == tab
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (sel) NumoColors.Mint else Color.Transparent)
                        .clickable { onTab(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label, fontSize = 15.sp,
                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (sel) NumoColors.Dark else NumoColors.Muted
                    )
                }
            }
        }
    }
}