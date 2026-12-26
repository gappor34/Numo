package com.example.numo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SplashScreen() {
    Box(
        Modifier.fillMaxSize().background(NumoColors.Dark),
        contentAlignment = Alignment.Center
    ) {
        Text("NUMO", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
    }
}

/** Naslov z eno ležečo (serifno) besedo, npr. "Tvoj *denar*." */
private fun titleWithItalic(before: String, word: String, after: String): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(color = NumoColors.Ink)) { append(before) }
    withStyle(
        SpanStyle(
            color = NumoColors.Dark, fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic, fontWeight = FontWeight.Normal
        )
    ) { append(word) }
    withStyle(SpanStyle(color = NumoColors.Ink)) { append(after) }
}

@Composable
fun OnboardingFlow(vm: MainViewModel) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var gender by remember { mutableStateOf<Gender?>(null) }
    BackHandler(enabled = step == 1) { step = 0 }

    if (step == 0) {
        Column(Modifier.fillMaxSize()) {
            NumoCard(
                Modifier.fillMaxWidth().fillMaxHeight(0.40f).padding(16.dp),
                color = NumoColors.Dark, border = false, waves = true, waveSeed = 5, radius = 24.dp
            ) {
                Box(Modifier.fillMaxSize().padding(22.dp)) {
                    Text("NUMO", color = NumoColors.Lime, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("DOBRODOŠLI", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = NumoColors.Green, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    titleWithItalic("Tvoj ", "denar", ".\nJasen pregled."),
                    fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 42.sp
                )
                Spacer(Modifier.height(8.dp))
                Text("Spremljaj prihodke, odhodke in prihranke na enem mestu.", fontSize = 15.sp, color = NumoColors.Muted)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                PrimaryButton("Nadaljuj", { step = 1 })
            }
        }
    } else {
        FormScreen(
            "Začnimo s tabo!", null, onBack = { step = 0 },
            bottom = {
                PrimaryButton(
                    "Nadaljuj", { vm.completeOnboarding(name, gender!!) },
                    enabled = isValidName(name) && gender != null
                )
            },
            titleText = titleWithItalic("Začnimo s ", "tabo", "!")
        ) {
            ProfileFields(name, { name = it }, gender, { gender = it })
        }
    }
}

/** Ime + spol (uporabljeno pri uvodu in pri urejanju profila). */
@Composable
fun ProfileFields(name: String, onName: (String) -> Unit, gender: Gender?, onGender: (Gender) -> Unit) {
    FieldLabel("Ime")
    NumoField(
        name, { onName(sanitizeName(it)) }, "Vnesi svoje ime",
        supporting = "Samo črke, 2–$NAME_MAX znakov (${name.length}/$NAME_MAX)"
    )
    FieldLabel("Spol")
    ChoiceRow(
        Gender.values().map { it.label }, gender?.ordinal ?: -1,
        { onGender(Gender.values()[it]) }, vPad = 14
    )
}