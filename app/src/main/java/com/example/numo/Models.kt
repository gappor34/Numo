package com.example.numo

import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

val EXPENSE_CATEGORIES = listOf("Hrana", "Prevoz", "Položnice", "Zabava", "Zdravje", "Nakupi", "Drugo")
val INCOME_CATEGORIES = listOf("Plača", "Honorar", "Povračilo", "Darilo", "Drugo")
const val INCOME_CATEGORY = "Prihodek" // star zapis (nazaj združljivost)

enum class Gender(val label: String) { MALE("Moški"), FEMALE("Ženska") }

data class Transaction(
    val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val isIncome: Boolean,
    val category: String,
    val note: String,
    val date: LocalDate,
    val createdAt: Long = System.currentTimeMillis() // čas vnosa (za razvrščanje, ni viden)
)

/** Sprememba zneska naročnine: [amount] velja za plačila od datuma [from] naprej. */
data class AmountChange(val from: LocalDate, val amount: Double)

/** Prekinitev naročnine: plačila od [from] (vključno) do [to] (izključno) se ne štejejo. [to] = null pomeni, da še traja. */
data class Pause(val from: LocalDate, val to: LocalDate? = null)

enum class Period(val label: String) { MONTHLY("Mesečno"), YEARLY("Letno") }

data class Subscription(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val amount: Double,          // začetni znesek (ob prvem plačilu)
    val period: Period,
    val firstPayment: LocalDate, // plačila se štejejo od tega datuma naprej
    val changes: List<AmountChange> = emptyList(), // spremembe zneska; pretekla plačila ostanejo po starem
    val pauses: List<Pause> = emptyList()          // obdobja, ko je bila naročnina prekinjena
) {
    val isPaused: Boolean get() = pauses.any { it.to == null }

    /** Od kdaj je naročnina prekinjena (null, če je aktivna). */
    fun pausedSince(): LocalDate? = pauses.lastOrNull { it.to == null }?.from

    private fun isPausedOn(d: LocalDate): Boolean =
        pauses.any { !d.isBefore(it.from) && (it.to == null || d.isBefore(it.to)) }

    /** Znesek plačila na dan [date] (upošteva samo spremembe, ki so takrat že veljale). */
    fun amountOn(date: LocalDate): Double =
        changes.filter { !it.from.isAfter(date) }.maxByOrNull { it.from }?.amount ?: amount

    /** Znesek naslednjega plačila. */
    fun currentAmount(today: LocalDate = LocalDate.now()): Double = amountOn(nextDue(today))

    /**
     * Nov znesek velja od meseca [month] naprej, prejšnji meseci ostanejo po starem.
     * Če je [month] mesec prvega plačila ali prej, se popravi začetni znesek.
     */
    fun withAmountFrom(newAmount: Double, month: YearMonth): Subscription {
        val firstMonth = YearMonth.from(firstPayment)
        return if (month <= firstMonth) {
            copy(amount = newAmount, changes = changes.filter { YearMonth.from(it.from) > firstMonth })
        } else {
            val from = month.atDay(1)
            copy(changes = (changes.filter { it.from != from } + AmountChange(from, newAmount)).sortedBy { it.from })
        }
    }

    /** Prekine naročnino: plačila od [from] naprej se ne štejejo. */
    fun paused(from: LocalDate): Subscription = if (isPaused) this else copy(pauses = pauses + Pause(from))

    /** Obnovi naročnino: meseci prekinitve se ne štejejo, plačila se štejejo spet od [on] naprej. */
    fun resumed(on: LocalDate): Subscription {
        val open = pauses.lastOrNull { it.to == null } ?: return this
        val rest = pauses.filter { it != open }
        return copy(pauses = if (!on.isAfter(open.from)) rest else rest + open.copy(to = on))
    }

    /** Datum plačila v danem mesecu (null, če v tem mesecu ni plačila ali je bila naročnina prekinjena). */
    fun paymentIn(month: YearMonth): LocalDate? {
        if (YearMonth.from(firstPayment) > month) return null
        val day = minOf(firstPayment.dayOfMonth, month.lengthOfMonth())
        val d: LocalDate = when (period) {
            Period.MONTHLY -> month.atDay(day)
            Period.YEARLY -> if (firstPayment.monthValue == month.monthValue) month.atDay(day) else return null
        }
        return if (isPausedOn(d)) null else d
    }

    /** Naslednje plačilo po današnjem dnevu (plačilo, ki zapade danes, velja že za plačano). */
    fun nextDue(today: LocalDate = LocalDate.now()): LocalDate {
        var n = 0L
        var d = firstPayment
        while (!d.isAfter(today)) {
            n++
            d = if (period == Period.MONTHLY) firstPayment.plusMonths(n) else firstPayment.plusYears(n)
        }
        return d
    }
}