package com.example.numo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

object NumoColors {
    val Bg = Color(0xFFF4F7F2)
    val Dark = Color(0xFF123D2B)
    val Green = Color(0xFF1B6B45)
    val Mint = Color(0xFFE1EEE3)
    val Red = Color(0xFFA3243B)
    val RedBg = Color(0xFFF7E4E4)
    val Ink = Color(0xFF123D2B)
    val Muted = Color(0xFF4A5A50)
    val Line = Color(0xFFE6ECE6)
    val Soft = Color(0xFFEAF0E8)

    // velike kartice
    val Lime = Color(0xFFC8F29B)       // številke na temno zeleni
    val CardGreen = Color(0xFF2B6C4C)  // kartica prihodkov
    val Burgundy = Color(0xFF7B2D3F)   // kartica odhodkov
    val Rose = Color(0xFFFAD0D6)       // številke na bordo
    val BurgundyDark = Color(0xFF5A1D2C) // negativno stanje (temnejše od odhodkov)
}

/** Pisava Inter (datoteke inter_*.ttf v res/font). */
val NumoFont = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_black, FontWeight.Black)
)

private fun Typography.withFont(f: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f), headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f), bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f)
)

@Composable
fun NumoTheme(content: @Composable () -> Unit) {
    val c = NumoColors
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = c.Dark, onPrimary = Color.White,
            primaryContainer = c.Mint, onPrimaryContainer = c.Dark,
            background = c.Bg, onBackground = c.Ink,
            surface = Color.White, onSurface = c.Ink,
            error = c.Red, errorContainer = c.RedBg, onErrorContainer = c.Red
        ),
        typography = Typography().withFont(NumoFont)
    ) {
        ProvideTextStyle(TextStyle(fontFamily = NumoFont)) { content() }
    }
}

// ---------- Osnovni gradniki ----------

@Composable
fun NumoCard(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    border: Boolean = true,
    waves: Boolean = false, // dekorativne valovite črte (velike barvne kartice)
    waveSeed: Int = color.hashCode(), // vsaka kartica ima malo drugačen vzorec
    radius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier, shape = RoundedCornerShape(radius), color = color,
        border = if (border) BorderStroke(1.dp, NumoColors.Line) else null
    ) { Column(Modifier.then(if (waves) Modifier.waves(waveSeed) else Modifier), content = content) }
}

@Composable
fun PillButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    container: Color = Color.White, contentColor: Color = NumoColors.Green, fontSize: Int = 14
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier.clip(shape).clickable(onClick = onClick), shape = shape, color = container,
        border = BorderStroke(1.dp, NumoColors.Line)
    ) {
        Text(
            text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            color = contentColor, fontSize = fontSize.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, modifier = modifier.fillMaxWidth().height(52.dp), enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NumoColors.Dark, contentColor = Color.White,
            disabledContainerColor = NumoColors.Dark.copy(alpha = 0.35f), disabledContentColor = Color.White
        )
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun FieldLabel(text: String) =
    Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NumoColors.Ink)

@Composable
fun NumoField(
    value: String, onChange: (String) -> Unit, placeholder: String,
    modifier: Modifier = Modifier, keyboard: KeyboardType = KeyboardType.Text, supporting: String? = null
) {
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text(placeholder, color = NumoColors.Muted) },
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        supportingText = if (supporting != null) { { Text(supporting) } } else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            unfocusedBorderColor = NumoColors.Line, focusedBorderColor = NumoColors.Green
        )
    )
}

@Composable
fun PickerField(text: String?, placeholder: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick), shape = shape,
        color = Color.White, border = BorderStroke(1.dp, NumoColors.Line)
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text ?: placeholder, Modifier.weight(1f), fontSize = 16.sp,
                color = if (text == null) NumoColors.Muted else NumoColors.Ink
            )
            Icon(Icons.Filled.KeyboardArrowRight, null, tint = NumoColors.Muted)
        }
    }
}

/** Vrstica izbirnih gumbov (Mesečna/Letna, Vse/Prihodki/Odhodki, Moški/Ženska ...). */
@Composable
fun ChoiceRow(
    options: List<String>, selected: Int, onSelect: (Int) -> Unit,
    dark: Boolean = false, vPad: Int = 10
) {
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            val bg = if (sel) (if (dark) NumoColors.Dark else NumoColors.Mint) else Color.White
            val fg = if (sel) (if (dark) Color.White else NumoColors.Dark) else NumoColors.Ink
            val line = if (sel && !dark) NumoColors.Green else NumoColors.Line
            Surface(
                Modifier.weight(1f).clip(shape).clickable { onSelect(i) },
                shape = shape, color = bg, border = BorderStroke(1.dp, line)
            ) {
                Box(Modifier.padding(vertical = vPad.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    }
}

/** Vnos zneska kot v spletni banki: vpisuješ samo števke, zadnji dve sta centa (302 → 3,02; 0057 → 0,57). */
@Composable
fun MoneyInput(
    cents: Long, onChange: (Long) -> Unit, textStyle: TextStyle, modifier: Modifier = Modifier,
    dimWhenEmpty: Boolean = true // false: prazno polje (0,00) ima isto barvo kot vnesen znesek
) {
    val text = if (cents == 0L) "" else centsText(cents)
    BasicTextField(
        value = TextFieldValue(text, TextRange(text.length)),
        onValueChange = { tv ->
            val digits = tv.text.filter { it.isDigit() }.trimStart('0')
            if (digits.length <= 9) onChange(digits.toLongOrNull() ?: 0L)
        },
        modifier = modifier, singleLine = true, textStyle = textStyle.copy(fontFamily = NumoFont),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        cursorBrush = SolidColor(textStyle.color),
        decorationBox = { inner ->
            Box {
                if (cents == 0L) Text("0,00", style = if (dimWhenEmpty) textStyle.copy(color = textStyle.color.copy(alpha = 0.45f)) else textStyle)
                inner()
            }
        }
    )
}

/** Polje z velikim zneskom (prihodek/odhodek/varčevanje); lahko je barvna kartica z valovi. */
@Composable
fun AmountBox(
    cents: Long, onChange: (Long) -> Unit, tint: Color,
    label: String? = "Znesek", suffix: String = "€", valueColor: Color = NumoColors.Ink,
    labelColor: Color = NumoColors.Ink, suffixColor: Color = NumoColors.Muted, waves: Boolean = false,
    dimWhenEmpty: Boolean = true
) {
    NumoCard(Modifier.fillMaxWidth(), color = tint, border = false, waves = waves) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            if (label != null) Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = labelColor)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoneyInput(
                    cents, onChange,
                    TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = valueColor),
                    Modifier.weight(1f), dimWhenEmpty = dimWhenEmpty
                )
                Text(suffix, color = suffixColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Belo polje za znesek (npr. pri naročnini). */
@Composable
fun MoneyField(cents: Long, onChange: (Long) -> Unit) {
    Surface(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = Color.White,
        border = BorderStroke(1.dp, NumoColors.Line)
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            MoneyInput(cents, onChange, TextStyle(fontSize = 17.sp, color = NumoColors.Ink), Modifier.weight(1f))
            Text("€", color = NumoColors.Muted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Zaslon z gumbom Nazaj, naslovom, vsebino in (neobvezno) spodnjim gumbom. */
@Composable
fun FormScreen(
    title: String, subtitle: String?, onBack: () -> Unit,
    bottom: (@Composable () -> Unit)? = null,
    titleText: AnnotatedString? = null, // naslov z oblikovano besedo (npr. ležeča beseda)
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PillButton("Nazaj", onBack)
            Column {
                if (titleText != null) Text(titleText, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
                else Text(title, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Ink)
                if (subtitle != null) Text(subtitle, fontSize = 15.sp, color = NumoColors.Muted)
            }
            content()
            if (bottom == null) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
        // zeleni gumb na dnu je brez ozadja (brez belega kvadratka)
        if (bottom != null) Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) { bottom() }
    }
}

// ---------- Transakcije ----------

/** Podrsaj v levo za izbris; dejanski izbris sprožiš šele v potrditvenem oknu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDelete(onRequestDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            if (v == SwipeToDismissBoxValue.EndToStart) onRequestDelete()
            false // vrstica se vedno vrne nazaj; izbris potrdi uporabnik v oknu
        }
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(NumoColors.Red).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) { Icon(Icons.Filled.Delete, "Izbriši", tint = Color.White) }
        },
        content = { Box(Modifier.fillMaxWidth().background(Color.White)) { content() } }
    )
}

/**
 * Vrstica, ki se odzove samo na držanje: tap ne naredi ničesar. Ko vrstico držiš, se iz točke dotika
 * začne razlivati rahla barva (ripple); ko se razlije čez vrstico in kratko počaka, se sproži [onHold].
 */
@Composable
fun HoldRow(onHold: (() -> Unit)?, content: @Composable RowScope.() -> Unit) {
    val scope = rememberCoroutineScope()
    val hold by rememberUpdatedState(onHold)
    var origin by remember { mutableStateOf(Offset.Zero) }
    val radius = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val gesture = if (onHold != null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = { offset ->
                    origin = offset
                    val job = scope.launch {
                        delay(120) // navaden tap ne sproži ripple
                        alpha.snapTo(1f); radius.snapTo(0f)
                        radius.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
                        delay(250) // kratek premor, ko se vrstica zapolni
                        hold?.invoke()
                    }
                    tryAwaitRelease()
                    job.cancel()
                    scope.launch { alpha.animateTo(0f, tween(220)) }
                }
            )
        }
    } else Modifier
    Box(
        Modifier.fillMaxWidth()
            .drawBehind {
                if (alpha.value > 0f) {
                    clipRect {
                        val far = hypot(max(origin.x, size.width - origin.x), max(origin.y, size.height - origin.y))
                        drawCircle(
                            NumoColors.Ink.copy(alpha = 0.09f * alpha.value),
                            radius = far * radius.value, center = origin
                        )
                    }
                }
            }
            .then(gesture)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun TxRow(t: Transaction, onLongClick: (() -> Unit)? = null) {
    HoldRow(onLongClick) {
        Column(Modifier.weight(1f)) {
            Text(t.note.ifBlank { t.category }, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NumoColors.Ink)
            Text("${t.date.short()} · ${t.category}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = NumoColors.Muted)
        }
        Text(
            signed(t.amount, t.isIncome),
            color = if (t.isIncome) NumoColors.Green else NumoColors.Red,
            fontWeight = FontWeight.Bold, fontSize = 15.sp
        )
    }
}

@Composable
fun TxCard(
    list: List<Transaction>, empty: String,
    onDelete: ((Transaction) -> Unit)? = null, onEdit: ((Transaction) -> Unit)? = null // urejanje: dolg pritisk
) {
    NumoCard(Modifier.fillMaxWidth()) {
        if (list.isEmpty()) Text(empty, Modifier.padding(14.dp), color = NumoColors.Muted, fontSize = 15.sp)
        list.forEachIndexed { i, t ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = NumoColors.Line)
            val edit: (() -> Unit)? = onEdit?.let { cb -> { cb(t) } }
            if (onDelete != null) SwipeToDelete({ onDelete(t) }) { TxRow(t, edit) } else TxRow(t, edit)
        }
    }
}

/** Besedilo potrditvenega okna; naročnine (id "sub:...") se brišejo kot celota. */
fun deleteText(t: Transaction): String =
    if (t.id.startsWith("sub:"))
        "Izbrišem naročnino „${t.note}“? Izbrisana bo tudi z zavihka Naročnine in ne bo več všteta med odhodke."
    else "Izbrišem vnos „${t.note.ifBlank { t.category }}“ (${money(t.amount)})?"

// ---------- Dialogi ----------

@Composable
fun ConfirmDialog(
    text: String, onConfirm: () -> Unit, onDismiss: () -> Unit,
    title: String = "Izbrišem?", confirmLabel: String = "Izbriši"
) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color.White,
        title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton(onConfirm) { Text(confirmLabel, color = NumoColors.Red) } },
        dismissButton = { TextButton(onDismiss) { Text("Prekliči") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumoDatePicker(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({
                state.selectedDateMillis?.let {
                    onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text("Potrdi") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Prekliči") } }
    ) { DatePicker(state) }
}

/** Izbirnik meseca: vsi meseci so vidni, puščici spreminjata leto, "Tekoči mesec" skoči na današnji mesec. */
@Composable
fun MonthPickerDialog(selected: YearMonth, onPick: (YearMonth) -> Unit, onDismiss: () -> Unit) {
    var year by remember { mutableIntStateOf(selected.year) }
    val shape = RoundedCornerShape(12.dp)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ year-- }) { Icon(Icons.Filled.KeyboardArrowLeft, "Prejšnje leto") }
                Text("$year", Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                IconButton({ year++ }) { Icon(Icons.Filled.KeyboardArrowRight, "Naslednje leto") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until 4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0 until 3) {
                            val m = r * 3 + c + 1
                            val sel = year == selected.year && m == selected.monthValue
                            Box(
                                Modifier.weight(1f).clip(shape)
                                    .background(if (sel) NumoColors.Dark else NumoColors.Mint)
                                    .clickable { onPick(YearMonth.of(year, m)) }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    MONTH_ABBR[m - 1], fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                    color = if (sel) Color.White else NumoColors.Dark
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Zapri") } },
        dismissButton = { TextButton({ onPick(YearMonth.now()) }) { Text("Tekoči mesec") } }
    )
}

// ---------- Slog: valovite črte, številke, ploščice kategorij ----------

/**
 * Fine valovite črte. Vsak [seed] da malo drugačen vzorec, na levi se črte zlijejo v ozadje.
 * [from] je delež širine, kjer se valovi začnejo (0 = čez celo širino).
 */
fun Modifier.waves(
    seed: Int = 0, from: Float = 0.35f, lines: Int = 9,
    color: Color = Color.White.copy(alpha = 0.17f)
): Modifier = drawBehind {
    clipRect {
        val rnd = Random(seed)
        val w = size.width
        val h = size.height
        val x0 = w * from
        val span = w - x0
        val stroke = Stroke(width = 1.dp.toPx())
        val brush = Brush.horizontalGradient(
            0f to Color.Transparent, 0.7f to color, 1f to color,
            startX = x0, endX = w
        )
        // skupna oblika valov za kartico
        val amp = 0.30f + rnd.nextFloat() * 0.30f
        val c1 = 0.22f + rnd.nextFloat() * 0.18f
        val c2 = 0.55f + rnd.nextFloat() * 0.20f
        val tilt = (rnd.nextFloat() - 0.5f) * 0.5f
        for (i in 0 until lines) {
            // vsaka črta ima rahlo drugačen položaj, ukrivljenost in razmik
            val y = h * (0.20f + i * (0.75f / lines) + (rnd.nextFloat() - 0.5f) * 0.05f)
            val j1 = (rnd.nextFloat() - 0.5f) * 0.18f
            val j2 = (rnd.nextFloat() - 0.5f) * 0.18f
            val p = Path().apply {
                moveTo(x0, y + h * (0.30f + (rnd.nextFloat() - 0.5f) * 0.10f))
                cubicTo(
                    x0 + span * (c1 + (rnd.nextFloat() - 0.5f) * 0.08f), y - h * (amp + j1),
                    x0 + span * (c2 + (rnd.nextFloat() - 0.5f) * 0.08f), y + h * (amp + j2),
                    w, y + h * (tilt + (rnd.nextFloat() - 0.5f) * 0.12f)
                )
            }
            drawPath(p, brush, style = stroke)
        }
    }
}

/** Znesek z veliko celoto in manjšimi decimalkami: 710 + ,00 €. */
@Composable
fun MoneyText(text: String, color: Color, big: TextUnit, small: TextUnit, weight: FontWeight = FontWeight.Black) {
    val i = text.lastIndexOf(',')
    val whole = if (i >= 0) text.substring(0, i) else text
    val rest = if (i >= 0) text.substring(i) else ""
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontSize = big)) { append(whole) }
            withStyle(SpanStyle(fontSize = small)) { append(rest) }
        },
        color = color, fontWeight = weight
    )
}