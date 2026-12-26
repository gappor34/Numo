package com.example.numo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

/** Preprosto shranjevanje v SharedPreferences (JSON). */
class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("numo", Context.MODE_PRIVATE)

    fun loadTransactions(): List<Transaction> = parseTransactions(JSONArray(prefs.getString("transactions", "[]")))

    private fun parseTransactions(arr: JSONArray): List<Transaction> {
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Transaction(
                o.getString("id"), o.getDouble("amount"), o.getBoolean("isIncome"),
                o.getString("category"), o.getString("note"), LocalDate.parse(o.getString("date")),
                o.optLong("createdAt", 0L)
            )
        }
    }

    fun saveTransactions(list: List<Transaction>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("amount", it.amount).put("isIncome", it.isIncome)
                    .put("category", it.category).put("note", it.note).put("date", it.date.toString()).put("createdAt", it.createdAt)
            )
        }
        prefs.edit().putString("transactions", arr.toString()).apply()
    }

    fun loadSubscriptions(): List<Subscription> = parseSubscriptions(JSONArray(prefs.getString("subscriptions", "[]")))

    private fun parseSubscriptions(arr: JSONArray): List<Subscription> {
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Subscription(
                o.getString("id"), o.getString("name"), o.getDouble("amount"),
                Period.valueOf(o.getString("period")), LocalDate.parse(o.getString("first")),
                parseChanges(o), parsePauses(o)
            )
        }
    }

    private fun parseChanges(o: JSONObject): List<AmountChange> {
        val a = o.optJSONArray("changes") ?: return emptyList()
        return (0 until a.length()).map {
            val c = a.getJSONObject(it)
            AmountChange(LocalDate.parse(c.getString("from")), c.getDouble("amount"))
        }
    }

    private fun parsePauses(o: JSONObject): List<Pause> {
        val a = o.optJSONArray("pauses") ?: return emptyList()
        return (0 until a.length()).map {
            val p = a.getJSONObject(it)
            Pause(
                LocalDate.parse(p.getString("from")),
                if (p.isNull("to")) null else LocalDate.parse(p.getString("to"))
            )
        }
    }

    private fun pausesToJson(list: List<Pause>): JSONArray {
        val a = JSONArray()
        list.forEach {
            val p = JSONObject().put("from", it.from.toString())
            if (it.to != null) p.put("to", it.to.toString())
            a.put(p)
        }
        return a
    }

    private fun changesToJson(list: List<AmountChange>): JSONArray {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("from", it.from.toString()).put("amount", it.amount)) }
        return a
    }

    fun saveSubscriptions(list: List<Subscription>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("name", it.name).put("amount", it.amount)
                    .put("period", it.period.name).put("first", it.firstPayment.toString())
                    .put("changes", changesToJson(it.changes))
                    .put("pauses", pausesToJson(it.pauses))
            )
        }
        prefs.edit().putString("subscriptions", arr.toString()).apply()
    }

    fun loadSaving(): Double = prefs.getString("saving", "0")?.toDoubleOrNull() ?: 0.0
    fun saveSaving(v: Double) = prefs.edit().putString("saving", v.toString()).apply()

    fun loadDeductSaving(): Boolean = prefs.getBoolean("deductSaving", true)
    fun saveDeductSaving(v: Boolean) = prefs.edit().putBoolean("deductSaving", v).apply()

    fun loadRecurringSaving(): Boolean = prefs.getBoolean("recurringSaving", true)
    fun saveRecurringSaving(v: Boolean) = prefs.edit().putBoolean("recurringSaving", v).apply()
    fun loadSavingsExpanded(): Boolean = prefs.getBoolean("savingsExpanded", false)
    fun saveSavingsExpanded() = prefs.edit().putBoolean("savingsExpanded", true).apply()
    /** Varčevanje po mesecih (ključ je "YYYY-MM"). */
    fun loadSavings(): Map<YearMonth, Double> {
        val o = JSONObject(prefs.getString("savings", "{}") ?: "{}")
        val out = mutableMapOf<YearMonth, Double>()
        o.keys().forEach { k -> runCatching { out[YearMonth.parse(k)] = o.getDouble(k) } }
        return out
    }
    fun saveSavings(map: Map<YearMonth, Double>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs.edit().putString("savings", o.toString()).apply()
    }

    /** Celoten seznam kategorij (privzete + lastne). Če še ni shranjen, se sestavi iz starih podatkov. */
    fun loadExpenseCats(): List<String> = readList("expenseCats") ?: (EXPENSE_CATEGORIES + loadCategories())
    fun saveExpenseCats(list: List<String>) = writeList("expenseCats", list)
    fun loadIncomeCats(): List<String> = readList("incomeCats") ?: (INCOME_CATEGORIES + loadIncomeCategories())
    fun saveIncomeCats(list: List<String>) = writeList("incomeCats", list)

    private fun readList(key: String): List<String>? {
        val raw = prefs.getString(key, null) ?: return null
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { arr.getString(it) }
    }
    private fun writeList(key: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    // ----- izvoz in uvoz (varnostna kopija) -----

    /** Vse podatke zapiše v eno besedilo JSON. */
    fun exportAll(): String {
        val o = JSONObject()
        o.put("app", "numo")
        o.put("version", 1)
        o.put("exportedAt", LocalDate.now().toString())
        o.put("name", loadName())
        o.put("gender", loadGender().name)
        o.put("deductSaving", loadDeductSaving())
        o.put("transactions", JSONArray(prefs.getString("transactions", "[]")))
        o.put("subscriptions", JSONArray(prefs.getString("subscriptions", "[]")))
        o.put("savings", JSONObject(prefs.getString("savings", "{}") ?: "{}"))
        o.put("expenseCats", JSONArray(loadExpenseCats()))
        o.put("incomeCats", JSONArray(loadIncomeCats()))
        return o.toString(2)
    }

    /** Preveri, da je besedilo veljavna kopija (ničesar ne zapiše). */
    private fun parseBackup(json: String): JSONObject? = try {
        val o = JSONObject(json)
        if (o.optString("app") != "numo") null
        else {
            parseTransactions(o.getJSONArray("transactions"))
            parseSubscriptions(o.getJSONArray("subscriptions"))
            val sav = o.getJSONObject("savings")
            sav.keys().forEach { k -> YearMonth.parse(k); sav.getDouble(k) }
            for (key in listOf("expenseCats", "incomeCats")) {
                val a = o.getJSONArray(key)
                if (a.length() == 0) throw IllegalArgumentException("prazen seznam")
                (0 until a.length()).forEach { a.getString(it) }
            }
            o
        }
    } catch (e: Exception) {
        null
    }

    fun isValidBackup(json: String): Boolean = parseBackup(json) != null

    /** Zamenja obstoječe podatke s podatki iz kopije. Vrne false, če kopija ni veljavna. */
    fun importAll(json: String): Boolean {
        val o = parseBackup(json) ?: return false
        val e = prefs.edit()
            .putString("transactions", o.getJSONArray("transactions").toString())
            .putString("subscriptions", o.getJSONArray("subscriptions").toString())
            .putString("savings", o.getJSONObject("savings").toString())
            .putString("expenseCats", o.getJSONArray("expenseCats").toString())
            .putString("incomeCats", o.getJSONArray("incomeCats").toString())
            .putBoolean("deductSaving", o.optBoolean("deductSaving", true))
            .putBoolean("savingsExpanded", true)
        val name = o.optString("name", "")
        if (isValidName(name)) {
            e.putString("name", name)
            e.putString("gender", o.optString("gender", Gender.MALE.name))
        }
        return e.commit()
    }

    /** Izbriše vse shranjene podatke aplikacije. */
    fun clearAll() { prefs.edit().clear().commit() }

    // ----- profil -----
    fun loadName(): String = prefs.getString("name", "") ?: ""
    fun loadGender(): Gender =
        runCatching { Gender.valueOf(prefs.getString("gender", "MALE")!!) }.getOrDefault(Gender.MALE)
    fun saveProfile(name: String, gender: Gender) =
        prefs.edit().putString("name", name).putString("gender", gender.name).apply()

    fun loadOnboarded(): Boolean = prefs.getBoolean("onboarded", false)
    fun saveOnboarded() = prefs.edit().putBoolean("onboarded", true).apply()

    // ----- lastne kategorije odhodkov -----
    fun loadCategories(): List<String> {
        val arr = JSONArray(prefs.getString("categories", "[]"))
        return (0 until arr.length()).map { arr.getString(it) }
    }
    fun saveCategories(list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString("categories", arr.toString()).apply()
    }

    fun loadIncomeCategories(): List<String> {
        val arr = JSONArray(prefs.getString("incomeCategories", "[]"))
        return (0 until arr.length()).map { arr.getString(it) }
    }
    fun saveIncomeCategories(list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString("incomeCategories", arr.toString()).apply()
    }
}