package com.example.numo

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Prihranek v enem mesecu: dejansko privarčevano in načrtovano. */
data class SavingMonth(val month: YearMonth, val saved: Double, val planned: Double)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val storage = Storage(app)

    val transactions = mutableStateListOf<Transaction>().apply { addAll(storage.loadTransactions()) }
    val subscriptions = mutableStateListOf<Subscription>().apply { addAll(storage.loadSubscriptions()) }
    /** Kategorije, ki jih uporabnik lahko ureja (tudi privzete). */
    val expenseCats = mutableStateListOf<String>().apply { addAll(storage.loadExpenseCats()) }
    val incomeCats = mutableStateListOf<String>().apply { addAll(storage.loadIncomeCats()) }

    /** Varčevanje po mesecih. Ponavljajoče: znesek velja od tega meseca naprej, dokler ga ne spremeniš. */
    val savings = mutableStateMapOf<YearMonth, Double>().apply { putAll(storage.loadSavings()) }

    var selectedMonth by mutableStateOf(YearMonth.now())

    init {
        // prenos starega enotnega zneska varčevanja
        if (savings.isEmpty()) {
            val legacy = storage.loadSaving()
            if (legacy > 0) {
                val first = transactions.minOfOrNull { YearMonth.from(it.date) } ?: YearMonth.now()
                savings[first] = legacy
                storage.saveSavings(savings)
            }
        }
        // enkratno: stare "ponavljajoče" zneske razširi na posamezne mesece, da se nič ne spremeni
        if (!storage.loadSavingsExpanded()) {
            if (storage.loadRecurringSaving() && savings.isNotEmpty()) {
                val keys = savings.keys.sorted()
                val now = YearMonth.now()
                keys.forEachIndexed { i, k ->
                    val end = keys.getOrNull(i + 1)?.minusMonths(1) ?: now
                    var m = k.plusMonths(1)
                    while (!m.isAfter(end)) { savings[m] = savings[k] ?: 0.0; m = m.plusMonths(1) }
                }
                storage.saveSavings(savings)
            }
            storage.saveSavingsExpanded()
        }
    }

    /** Ali se mesečno varčevanje odšteje od stanja na Domov. */
    var deductSaving by mutableStateOf(storage.loadDeductSaving())
        private set

    fun updateDeductSaving(v: Boolean) { deductSaving = v; storage.saveDeductSaving(v) }

    /** Načrtovano varčevanje za dani mesec (vsak mesec ima svoj znesek). */
    fun savingFor(m: YearMonth): Double = savings[m] ?: 0.0

    /** Nastavi varčevanje za dani mesec (drugi meseci ostanejo nespremenjeni). */
    fun setSavingFor(m: YearMonth, v: Double) {
        savings[m] = v; storage.saveSavings(savings)
    }

    /** Kopira znesek prejšnjega meseca v dani mesec. */
    fun copyPreviousSaving(m: YearMonth) = setSavingFor(m, savingFor(m.minusMonths(1)))

    var userName by mutableStateOf(storage.loadName())
        private set
    var gender by mutableStateOf(storage.loadGender())
        private set
    var onboarded by mutableStateOf(storage.loadOnboarded())
        private set

    fun exportJson(): String = storage.exportAll()

    fun isValidBackup(json: String): Boolean = storage.isValidBackup(json)

    /** Uvozi podatke iz kopije in osveži prikaz. Vrne true, če je uspelo. */
    fun importJson(json: String): Boolean {
        if (!storage.importAll(json)) return false
        transactions.clear(); transactions.addAll(storage.loadTransactions())
        subscriptions.clear(); subscriptions.addAll(storage.loadSubscriptions())
        expenseCats.clear(); expenseCats.addAll(storage.loadExpenseCats())
        incomeCats.clear(); incomeCats.addAll(storage.loadIncomeCats())
        savings.clear(); savings.putAll(storage.loadSavings())
        deductSaving = storage.loadDeductSaving()
        userName = storage.loadName(); gender = storage.loadGender()
        selectedMonth = YearMonth.now()
        return true
    }

    /** Izbriše vse podatke (shrambo in predpomnilnik) in vrne aplikacijo na začetni zaslon. */
    fun resetAll() {
        storage.clearAll()
        getApplication<Application>().cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        transactions.clear(); subscriptions.clear()
        expenseCats.clear(); expenseCats.addAll(EXPENSE_CATEGORIES)
        incomeCats.clear(); incomeCats.addAll(INCOME_CATEGORIES)
        savings.clear()
        selectedMonth = YearMonth.now()
        deductSaving = true
        userName = ""; gender = Gender.MALE
        onboarded = false
    }

    fun greeting(): String = greetingFor(userName, gender)

    fun completeOnboarding(name: String, g: Gender) {
        saveProfile(name, g)
        onboarded = true; storage.saveOnboarded()
    }

    fun saveProfile(name: String, g: Gender) {
        userName = cleanName(name); gender = g
        storage.saveProfile(userName, g)
    }

    fun expenseCategories(): List<String> = expenseCats.toList()
    fun incomeCategories(): List<String> = incomeCats.toList()

    fun addCategory(name: String) {
        if (name !in expenseCats) { expenseCats.add(name); storage.saveExpenseCats(expenseCats) }
    }

    fun addIncomeCategory(name: String) {
        if (name !in incomeCats) { incomeCats.add(name); storage.saveIncomeCats(incomeCats) }
    }

    /** Izbriše kategorijo (vsaj ena mora ostati). Obstoječe transakcije se ne spremenijo. */
    fun deleteCategory(name: String, income: Boolean) {
        val list = if (income) incomeCats else expenseCats
        if (list.size > 1 && list.remove(name)) {
            if (income) storage.saveIncomeCats(list) else storage.saveExpenseCats(list)
        }
    }

    fun transactionsFor(month: YearMonth): List<Transaction> =
        transactions.filter { YearMonth.from(it.date) == month }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })

    /** Že zapadle (plačane) naročnine v izbranem mesecu, prikazane kot odhodki. */
    fun paidSubscriptionsFor(month: YearMonth): List<Transaction> {
        val today = LocalDate.now()
        return subscriptions.mapNotNull { s ->
            val d = s.paymentIn(month) ?: return@mapNotNull null
            if (d.isAfter(today)) null
            else Transaction(
                id = "sub:${s.id}:$d", amount = s.amountOn(d), isIncome = false,
                category = "Naročnina", note = s.name, date = d,
                createdAt = 0L // plačilo naročnine je pri istem datumu vedno pod ročnimi vnosi
            )
        }
    }

    /** Transakcije + plačane naročnine, za prikaz v seznamih. */
    fun transactionsWithSubs(month: YearMonth): List<Transaction> =
        (transactionsFor(month) + paidSubscriptionsFor(month))
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })

    fun addTransaction(t: Transaction) {
        transactions.add(t); storage.saveTransactions(transactions)
    }

    /** Posodobi obstoječo transakcijo (id in čas vnosa ostaneta enaka). */
    fun updateTransaction(t: Transaction) {
        val i = transactions.indexOfFirst { it.id == t.id }
        if (i >= 0) { transactions[i] = t; storage.saveTransactions(transactions) }
    }

    fun deleteTransaction(t: Transaction) {
        if (t.id.startsWith("sub:")) {
            val subId = t.id.split(":")[1]
            subscriptions.firstOrNull { it.id == subId }?.let { deleteSubscription(it) }
        } else {
            transactions.remove(t); storage.saveTransactions(transactions)
        }
    }

    fun addSubscription(s: Subscription) {
        subscriptions.add(s); storage.saveSubscriptions(subscriptions)
    }

    /** Posodobi obstoječo naročnino (id ostane enak). */
    fun updateSubscription(s: Subscription) {
        val i = subscriptions.indexOfFirst { it.id == s.id }
        if (i >= 0) { subscriptions[i] = s; storage.saveSubscriptions(subscriptions) }
    }

    /** Prekine naročnino od jutri naprej (pretekla plačila ostanejo). */
    fun pauseSubscription(id: String) {
        subscriptions.firstOrNull { it.id == id }?.let { updateSubscription(it.paused(LocalDate.now().plusDays(1))) }
    }

    /** Obnovi prekinjeno naročnino; meseci prekinitve se ne štejejo. */
    fun resumeSubscription(id: String) {
        subscriptions.firstOrNull { it.id == id }?.let { updateSubscription(it.resumed(LocalDate.now())) }
    }

    fun deleteSubscription(s: Subscription) {
        subscriptions.remove(s); storage.saveSubscriptions(subscriptions)
    }

    /** Koliko je bilo v danem mesecu dejansko privarčevano. */
    private fun savedIn(m: YearMonth): Double {
        val plan = savingFor(m)
        if (plan <= 0) return 0.0
        if (!deductSaving) return plan
        val list = transactionsWithSubs(m)
        if (list.isEmpty()) return plan
        val left = list.filter { it.isIncome }.sumOf { it.amount } - list.filter { !it.isIncome }.sumOf { it.amount }
        // če je stanje v minusu, se prihranek zmanjša za primanjkljaj (najmanj 0, največ načrtovani znesek)
        return left.coerceIn(0.0, plan)
    }

    /** Prihranki po mesecih od prve nastavitve do danes, najnovejši mesec je prvi. */
    fun savingsHistory(): List<SavingMonth> {
        val first = savings.keys.minOrNull() ?: return emptyList()
        val now = YearMonth.now()
        val out = mutableListOf<SavingMonth>()
        var m = first
        while (!m.isAfter(now)) {
            val planned = savingFor(m)
            if (planned > 0) out.add(SavingMonth(m, savedIn(m), planned))
            m = m.plusMonths(1)
        }
        return out.reversed()
    }

    /** Dosedanji prihranki: vsota dejanskih prihrankov po mesecih. */
    fun currentSavings(): Double = savingsHistory().sumOf { it.saved }

    /** Naročnine, ki zapadejo v naslednjih [days] dneh (opomnik). */
    fun dueSoon(days: Long = 3): List<Subscription> {
        val today = LocalDate.now()
        return subscriptions.filter { !it.isPaused && ChronoUnit.DAYS.between(today, it.nextDue(today)) in 0..days }
    }
}