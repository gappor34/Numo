package com.example.numo

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val SLO: Locale = Locale("sl", "SI")
val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d.M.yyyy")

fun money(v: Double): String = String.format(SLO, "%,.2f €", v)
/** 302 centov → "3,02" */
fun centsText(c: Long): String = String.format(SLO, "%,.2f", c / 100.0)
fun signed(v: Double, income: Boolean): String = (if (income) "+" else "−") + money(v)

fun parseDate(text: String): LocalDate? =
    try { LocalDate.parse(text.trim(), dateFormatter) } catch (e: Exception) { null }

fun YearMonth.title(): String =
    month.getDisplayName(TextStyle.FULL_STANDALONE, SLO).replaceFirstChar { it.uppercase() } + " " + year

val MONTH_ABBR = listOf("Jan", "Feb", "Mar", "Apr", "Maj", "Jun", "Jul", "Avg", "Sep", "Okt", "Nov", "Dec")
private val DAY_ABBR = listOf("jan.", "feb.", "mar.", "apr.", "maj", "jun.", "jul.", "avg.", "sep.", "okt.", "nov.", "dec.")
private val MONTH_GEN = listOf(
    "januarja", "februarja", "marca", "aprila", "maja", "junija",
    "julija", "avgusta", "septembra", "oktobra", "novembra", "decembra"
)

/** "Dec 2026" */
fun YearMonth.shortTitle(): String = "${MONTH_ABBR[monthValue - 1]} $year"
/** "15. dec." */
fun LocalDate.short(): String = "$dayOfMonth. ${DAY_ABBR[monthValue - 1]}"
/** "18. decembra" */
fun LocalDate.long(): String = "$dayOfMonth. ${MONTH_GEN[monthValue - 1]}"

/** Slovenski dvojina/množina: 1 aktivna naročnina, 2 aktivni naročnini ... */
fun activeSubsText(n: Int): String = when (n % 100) {
    1 -> "$n aktivna naročnina"
    2 -> "$n aktivni naročnini"
    3, 4 -> "$n aktivne naročnine"
    else -> "$n aktivnih naročnin"
}

// ---------- Ime in pozdrav ----------
const val NAME_MAX = 20

/** Med tipkanjem: samo črke (tudi š, č, ž), presledek in vezaj; največ [NAME_MAX] znakov. */
fun sanitizeName(s: String): String =
    s.filter { it.isLetter() || it == ' ' || it == '-' }
        .replace(Regex(" {2,}"), " ")
        .trimStart()
        .take(NAME_MAX)

fun isValidName(s: String): Boolean = s.trim().length >= 2 && s.any { it.isLetter() }

/** Pred shranjevanjem: odstrani odvečne presledke, vsaka beseda z veliko začetnico. */
fun cleanName(s: String): String =
    s.trim().split(" ").filter { it.isNotEmpty() }
        .joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } }

fun greetingFor(name: String, gender: Gender): String =
    (if (gender == Gender.FEMALE) "Pozdravljena" else "Pozdravljen") + ", $name!"