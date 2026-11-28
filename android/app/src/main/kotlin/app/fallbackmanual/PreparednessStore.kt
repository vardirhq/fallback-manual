package app.fallbackmanual

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fallbackmanual.core.Country
import app.fallbackmanual.core.EmergencyPlan
import app.fallbackmanual.core.EntryKind
import app.fallbackmanual.core.PlanEntry
import app.fallbackmanual.core.Household
import app.fallbackmanual.core.Supply
import app.fallbackmanual.core.SupplyCategory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

/** Everything the preparedness module stores. Null household: the module has not been set up. */
data class PrepData(
    val household: Household? = null,
    val supplies: List<Supply> = emptyList(),
    /** Ticked checklist lines, by id. */
    val ticked: Set<String> = emptySet(),
    val plan: EmergencyPlan = EmergencyPlan(),
)

/**
 * The household's preparedness data, kept in one file in the app's private storage, which is
 * excluded from backups (the app also sets allowBackup="false"). Nothing is sent anywhere.
 * [clear] deletes all of it.
 */
class PreparednessStore(private val file: File) {
    constructor(context: Context) : this(File(context.noBackupFilesDir, "preparedness.json"))

    var data: PrepData by mutableStateOf(load())
        private set

    private fun load(): PrepData =
        if (!file.exists()) PrepData() else runCatching { decode(file.readText()) }.getOrElse {
            // Keep a file this version can't read (damaged, or from a newer app) instead of overwriting it.
            file.copyTo(File(file.path + ".unreadable"), overwrite = true)
            PrepData()
        }

    private fun save(new: PrepData) {
        data = new
        val tmp = File(file.path + ".tmp")
        tmp.writeText(encode(new))
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    fun setHousehold(h: Household) = save(data.copy(household = h))

    fun toggle(itemId: String) =
        save(data.copy(ticked = if (itemId in data.ticked) data.ticked - itemId else data.ticked + itemId))

    /** Adds [s], or replaces the supply with the same id. */
    fun putSupply(s: Supply) {
        val rest = data.supplies.filter { it.id != s.id }
        val index = data.supplies.indexOfFirst { it.id == s.id }
        save(data.copy(supplies = if (index < 0) rest + s else rest.toMutableList().apply { add(index, s) }))
    }

    fun removeSupply(id: String) = save(data.copy(supplies = data.supplies.filter { it.id != id }))

    /** Sets plan fields; a blank value removes the field. */
    fun setPlanValues(values: Map<String, String>) {
        val merged = (data.plan.values + values.mapValues { it.value.trim() }).filterValues { it.isNotBlank() }
        save(data.copy(plan = data.plan.copy(values = merged)))
    }

    /** Adds [e], or replaces the plan entry with the same id. */
    fun putEntry(e: PlanEntry) {
        val list = data.plan.entries
        val index = list.indexOfFirst { it.id == e.id }
        val clean = e.copy(values = e.values.mapValues { it.value.trim() }.filterValues { it.isNotBlank() })
        val new = if (index < 0) list + clean else list.toMutableList().apply { set(index, clean) }
        save(data.copy(plan = data.plan.copy(entries = new)))
    }

    fun removeEntry(id: String) = save(data.copy(plan = data.plan.copy(entries = data.plan.entries.filter { it.id != id })))

    fun setPracticed(date: LocalDate?) = save(data.copy(plan = data.plan.copy(practiced = date)))

    /** Deletes everything the module stored. */
    fun clear() {
        file.delete()
        data = PrepData()
    }

    /** Replaces everything with an exported file's contents. Throws if [json] is not one. */
    fun import(json: String) = save(decode(json))

    fun export(): String = encode(data)

    companion object {
        const val FORMAT = "fallback-manual/preparedness"
        /** 2 added the emergency plan. Older apps refuse version 2 files rather than drop the plan. */
        const val VERSION = 2

        fun newId(): String = UUID.randomUUID().toString()

        fun encode(d: PrepData): String = JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            d.household?.let { h ->
                put("household", JSONObject().apply {
                    put("country", h.country.name)
                    put("adults", h.adults); put("children", h.children); put("pets", h.pets)
                    put("regularMedicines", h.regularMedicines); put("infant", h.infant)
                    put("extraWaterNeeds", h.extraWaterNeeds); put("hotClimate", h.hotClimate)
                    put("woodStove", h.woodStove); put("indoorHeater", h.indoorHeater)
                    put("powerlessCooking", h.powerlessCooking); put("backupPower", h.backupPower)
                    put("dietNotes", h.dietNotes); put("medicalNotes", h.medicalNotes)
                })
            }
            put("supplies", JSONArray().apply {
                d.supplies.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("name", s.name); put("category", s.category.name)
                        s.amount?.let { put("amount", it) }
                        s.expires?.let { put("expires", it.toString()) }
                        put("location", s.location)
                    })
                }
            })
            put("ticked", JSONArray(d.ticked.sorted()))
            put("plan", JSONObject().apply {
                put("values", JSONObject(d.plan.values.toSortedMap() as Map<*, *>))
                put("entries", JSONArray().apply {
                    d.plan.entries.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id); put("kind", e.kind.name)
                            put("values", JSONObject(e.values.toSortedMap() as Map<*, *>))
                        })
                    }
                })
                d.plan.practiced?.let { put("practiced", it.toString()) }
            })
        }.toString(2)

        fun decode(json: String): PrepData {
            val o = JSONObject(json)
            require(o.optString("format") == FORMAT) { "not a Fallback Manual preparedness file" }
            require(o.optInt("version") in 1..VERSION) { "made by a newer version of the app" }
            val household = o.optJSONObject("household")?.let { h ->
                Household(
                    country = runCatching { Country.valueOf(h.getString("country")) }.getOrDefault(Country.NO),
                    adults = h.optInt("adults", 1).coerceIn(0, 99),
                    children = h.optInt("children", 0).coerceIn(0, 99),
                    pets = h.optInt("pets", 0).coerceIn(0, 99),
                    regularMedicines = h.optBoolean("regularMedicines"),
                    infant = h.optBoolean("infant"),
                    extraWaterNeeds = h.optBoolean("extraWaterNeeds"),
                    hotClimate = h.optBoolean("hotClimate"),
                    woodStove = h.optBoolean("woodStove"),
                    indoorHeater = h.optBoolean("indoorHeater"),
                    powerlessCooking = h.optBoolean("powerlessCooking"),
                    backupPower = h.optBoolean("backupPower"),
                    dietNotes = h.optString("dietNotes"),
                    medicalNotes = h.optString("medicalNotes"),
                )
            }
            val supplies = o.optJSONArray("supplies")?.let { a ->
                (0 until a.length()).map { i ->
                    val s = a.getJSONObject(i)
                    Supply(
                        id = s.optString("id").ifBlank { newId() },
                        name = s.optString("name"),
                        category = runCatching { SupplyCategory.valueOf(s.getString("category")) }.getOrDefault(SupplyCategory.Other),
                        amount = if (s.has("amount")) s.getDouble("amount").takeIf { it.isFinite() && it >= 0 } else null,
                        expires = s.optString("expires").takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                        location = s.optString("location"),
                    )
                }
            }.orEmpty()
            val ticked = o.optJSONArray("ticked")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }.orEmpty()
            val plan = o.optJSONObject("plan")?.let { p ->
                fun strings(j: JSONObject?): Map<String, String> =
                    j?.keys()?.asSequence()?.associateWith { j.optString(it) }?.filterValues { it.isNotBlank() }.orEmpty()
                EmergencyPlan(
                    values = strings(p.optJSONObject("values")),
                    entries = p.optJSONArray("entries")?.let { a ->
                        (0 until a.length()).mapNotNull { i ->
                            val e = a.getJSONObject(i)
                            val kind = runCatching { EntryKind.valueOf(e.getString("kind")) }.getOrNull() ?: return@mapNotNull null
                            PlanEntry(e.optString("id").ifBlank { newId() }, kind, strings(e.optJSONObject("values")))
                        }
                    }.orEmpty(),
                    practiced = p.optString("practiced").takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                )
            } ?: EmergencyPlan()
            return PrepData(household, supplies, ticked, plan)
        }
    }
}
