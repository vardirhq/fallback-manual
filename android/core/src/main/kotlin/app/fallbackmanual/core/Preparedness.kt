package app.fallbackmanual.core

import java.time.LocalDate

/*
 * Household preparedness: an optional module for use *before* an emergency.
 *
 * Every number here comes from an official source listed in [Preparedness.guidance], and nothing
 * else: where the guidance gives no number (for example how much food, or water for pets), the app
 * gives none either and says so. Like the articles, this guidance has not yet been reviewed by an
 * expert. Change a number only together with the source that states it.
 */

/** Whose national recommendations to compare with. */
enum class Country { NO, US }

/** What the household is, as the person entered it. Everything stays on the phone. */
data class Household(
    val country: Country,
    val adults: Int = 1,
    val children: Int = 0,
    val pets: Int = 0,
    /** Someone takes medicine or uses medical equipment regularly. */
    val regularMedicines: Boolean = false,
    /** A baby who needs formula, bottles or diapers. */
    val infant: Boolean = false,
    /** Someone pregnant or sick: the CDC suggests storing more water for them. */
    val extraWaterNeeds: Boolean = false,
    val hotClimate: Boolean = false,
    val woodStove: Boolean = false,
    /** A gas or paraffin heater made for indoor use. */
    val indoorHeater: Boolean = false,
    /** A camping stove, gas grill or other way to cook without power. */
    val powerlessCooking: Boolean = false,
    /** A generator or a battery with a 230 V outlet. */
    val backupPower: Boolean = false,
    val dietNotes: String = "",
    val medicalNotes: String = "",
) {
    val people: Int get() = adults + children
}

enum class SupplyCategory { Water, Food, Medicine, FirstAid, LightPower, Communication, HeatCooking, Hygiene, CashDocuments, Pets, Other }

/**
 * One thing the household has stored. [amount] is liters for water, "days it would feed one
 * person" for food, and a plain count for everything else.
 */
data class Supply(
    val id: String,
    val name: String,
    val category: SupplyCategory,
    val amount: Double?,
    val expires: LocalDate? = null,
    val location: String = "",
)

/** A line of an official supply checklist. Its text is in the app's strings ("prep_item_<id>"). */
data class ChecklistItem(
    val id: String,
    /** Articles that help with this item, by id. Missing ones (e.g. drafts in a release build) are skipped. */
    val articles: List<String> = emptyList(),
    val appliesTo: (Household) -> Boolean = { true },
)

data class Guidance(
    val country: Country,
    /** Drinking water per person per day, in liters. */
    val waterPerPersonPerDay: Double,
    /** The least the guidance asks for, and what it recommends if possible, in days. */
    val waterMinDays: Int,
    val waterGoalDays: Int,
    /** Days of food for everyone in the household, or null where the guidance gives no number. */
    val foodDays: Int?,
    /** Extra days of regular medicines, or null where the guidance gives no number. */
    val medicineDays: Int?,
    /** How often to replace water you bottled yourself. */
    val replaceWaterMonths: Int,
    val sources: List<Source>,
    val checklist: List<ChecklistItem>,
)

data class Assessment(
    val guidance: Guidance,
    val people: Int,
    val waterMinLiters: Double,
    val waterGoalLiters: Double,
    /** Stored water that has not passed its date. */
    val waterLiters: Double,
    /** How many days the stored water lasts at the guidance's daily amount; null with nobody in the household. */
    val waterDays: Double?,
    val foodPersonDays: Double,
    val foodDays: Double?,
    val expired: List<Supply>,
    val expiringSoon: List<Supply>,
    /** The checklist lines that apply to this household. */
    val items: List<ChecklistItem>,
    /** Those not yet ticked. */
    val missing: List<ChecklistItem>,
) {
    val waterShort: Boolean get() = people > 0 && waterLiters < waterMinLiters
    val waterBelowGoal: Boolean get() = people > 0 && waterLiters < waterGoalLiters
    val foodShort: Boolean get() = people > 0 && guidance.foodDays != null && (foodDays ?: 0.0) < guidance.foodDays
    val gapCount: Int get() = missing.size + (if (waterShort) 1 else 0) + (if (foodShort) 1 else 0)
}

object Preparedness {
    const val LITERS_PER_GALLON = 3.785411784

    /** Supplies whose date is this close count as "expiring soon". An app choice, not official guidance. */
    const val EXPIRING_SOON_DAYS = 30L

    /** Articles about water, linked from the water calculation. */
    val WATER_ARTICLES = listOf("emergency-water-storage", "water-outage", "boiling-water", "bleach-water")
    val FOOD_ARTICLES = listOf("emergency-supplies", "food-safety-power-outage")
    /** Articles about planning, linked from the overview. */
    val PLAN_ARTICLES = listOf("household-plan", "evacuation", "emergency-supplies")

    private val hasPets: (Household) -> Boolean = { it.pets > 0 }
    private val noOwnHeat: (Household) -> Boolean = { !it.woodStove && !it.indoorHeater }

    /*
     * Norway: DSB.
     * - "be prepared to fend for themselves for a week"; checklist (How to contribute to Norway's
     *   emergency preparedness).
     * - "rundt 20 liter drikkevann per person. Det holder for en uke"; replace "en gang i året"
     *   (Slik lagrer du drikkevann).
     * - "nok mat for en uke til alle i hjemmet" (Mat du bør ha i hus i tilfelle krise).
     * - "minst sju dagers ekstra forsyning av legemidler" (Legemidler og førstehjelpsutstyr).
     */
    private val norway = Guidance(
        country = Country.NO,
        waterPerPersonPerDay = 20.0 / 7,
        waterMinDays = 7,
        waterGoalDays = 7,
        foodDays = 7,
        medicineDays = 7,
        replaceWaterMonths = 12,
        sources = listOf(
            Source("How to contribute to Norway's emergency preparedness", "Norwegian Directorate for Civil Protection (DSB)",
                "https://www.dsb.no/en/Safe-everyday-life/Self-preparedness/How-to-contribute-to-Norway_78s-emergency-preparedness2/", false),
            Source("Slik lagrer du drikkevann", "Norwegian Directorate for Civil Protection (DSB)",
                "https://www.dsb.no/sikkerhverdag/egenberedskap/slik-lagrer-du-drikkevann/", false),
            Source("Mat du bør ha i hus i tilfelle krise", "Norwegian Directorate for Civil Protection (DSB)",
                "https://www.dsb.no/sikkerhverdag/egenberedskap/mat-du-bor-ha-i-hus-i-tilfelle-krise/", false),
            Source("Legemidler og førstehjelpsutstyr du bør ha hjemme", "Norwegian Directorate for Civil Protection (DSB)",
                "https://www.dsb.no/sikkerhverdag/egenberedskap/legemidler-og-forstehjelpsutstyr-du-bor-ha-hjemme/", false),
            Source("Slik beholder du varme og lys hvis strømmen går", "Norwegian Directorate for Civil Protection (DSB)",
                "https://www.dsb.no/sikkerhverdag/egenberedskap/slik-beholder-du-varme-og-lys-hvis-strommen-gar/", false),
        ),
        checklist = listOf(
            ChecklistItem("no_cooking", listOf("carbon-monoxide")),
            ChecklistItem("no_warm_clothes", listOf("staying-warm-power-outage", "hypothermia")),
            ChecklistItem("no_matches_candles", listOf("house-fire")),
            ChecklistItem("no_firewood", listOf("staying-warm-power-outage", "carbon-monoxide")) { it.woodStove },
            ChecklistItem("no_place_to_stay", listOf("staying-warm-power-outage", "evacuation"), noOwnHeat),
            ChecklistItem("no_flashlights", listOf("power-outage")),
            ChecklistItem("no_dab_radio", listOf("power-outage")),
            ChecklistItem("no_medicines", listOf("medicines-emergency")) { it.regularMedicines },
            ChecklistItem("no_first_aid", listOf("medicines-emergency")),
            ChecklistItem("no_iodine"),
            ChecklistItem("no_hygiene", listOf("handwashing", "emergency-toilet")),
            ChecklistItem("no_diapers") { it.infant },
            ChecklistItem("no_batteries", listOf("power-outage")),
            ChecklistItem("no_cash_cards"),
            ChecklistItem("no_pet_supplies", listOf("pets"), hasPets),
            ChecklistItem("no_phone_list", listOf("household-plan")),
        ),
    )

    /*
     * United States: CDC and FEMA (Ready.gov).
     * - "at least 1 gallon of water per person, per day for 3 days"; "Try to store a 2-week supply
     *   if possible"; replace self-filled water "every 6 months" (CDC, How to Create an Emergency
     *   Water Supply).
     * - Food: "at least a several-day supply" (Ready.gov Food): no number of days, so none here.
     * - Checklist: Ready.gov Build a Kit, basic kit and additional supplies.
     */
    private val unitedStates = Guidance(
        country = Country.US,
        waterPerPersonPerDay = LITERS_PER_GALLON,
        waterMinDays = 3,
        waterGoalDays = 14,
        foodDays = null,
        medicineDays = null,
        replaceWaterMonths = 6,
        sources = listOf(
            Source("How to Create an Emergency Water Supply", "Centers for Disease Control and Prevention",
                "https://www.cdc.gov/water-emergency/about/how-to-create-and-store-an-emergency-water-supply.html", false),
            Source("Build A Kit", "Federal Emergency Management Agency (Ready.gov)", "https://www.ready.gov/kit", false),
            Source("Food", "Federal Emergency Management Agency (Ready.gov)", "https://www.ready.gov/food", false),
        ),
        checklist = listOf(
            ChecklistItem("us_can_opener", listOf("food-safety-power-outage")),
            ChecklistItem("us_radio", listOf("power-outage")),
            ChecklistItem("us_flashlight", listOf("power-outage")),
            ChecklistItem("us_first_aid", listOf("medicines-emergency")),
            ChecklistItem("us_batteries", listOf("power-outage")),
            ChecklistItem("us_phone_charger", listOf("power-outage")),
            ChecklistItem("us_whistle", listOf("signaling-for-help")),
            ChecklistItem("us_dust_mask"),
            ChecklistItem("us_sheeting_tape", listOf("extended-sheltering")),
            ChecklistItem("us_sanitation", listOf("emergency-toilet", "handwashing")),
            ChecklistItem("us_wrench"),
            ChecklistItem("us_maps", listOf("evacuation")),
            ChecklistItem("us_medicines", listOf("medicines-emergency")) { it.regularMedicines },
            ChecklistItem("us_infant") { it.infant },
            ChecklistItem("us_pet_supplies", listOf("pets"), hasPets),
            ChecklistItem("us_blankets", listOf("staying-warm-power-outage")),
            ChecklistItem("us_clothing"),
            ChecklistItem("us_fire_extinguisher", listOf("house-fire")),
            ChecklistItem("us_matches"),
            ChecklistItem("us_cash"),
        ),
    )

    fun guidance(country: Country): Guidance = when (country) {
        Country.NO -> norway
        Country.US -> unitedStates
    }

    /** Every article id the module may link to; tests check that each one exists. */
    fun allArticleIds(): Set<String> =
        (WATER_ARTICLES + FOOD_ARTICLES + PLAN_ARTICLES + Country.entries.flatMap { c -> guidance(c).checklist.flatMap { it.articles } } +
            listOf("generator-safety", "carbon-monoxide")).toSet()

    /**
     * Compares what the household has with the guidance for its country. Supplies past their date
     * are not counted: the conservative choice when the guidance says to replace them.
     */
    fun assess(household: Household, supplies: List<Supply>, ticked: Set<String>, today: LocalDate): Assessment {
        val g = guidance(household.country)
        val people = household.people.coerceAtLeast(0)
        val expired = supplies.filter { s -> s.expires?.let { it < today } == true }
        val soon = supplies.filter { s -> s.expires?.let { it >= today && it <= today.plusDays(EXPIRING_SOON_DAYS) } == true }
        val usable = supplies - expired.toSet()
        val water = usable.filter { it.category == SupplyCategory.Water }.sumOf { it.amount ?: 0.0 }
        val food = usable.filter { it.category == SupplyCategory.Food }.sumOf { it.amount ?: 0.0 }
        val daily = people * g.waterPerPersonPerDay
        val items = g.checklist.filter { it.appliesTo(household) }
        return Assessment(
            guidance = g,
            people = people,
            waterMinLiters = daily * g.waterMinDays,
            waterGoalLiters = daily * g.waterGoalDays,
            waterLiters = water,
            waterDays = if (people > 0) water / daily else null,
            foodPersonDays = food,
            foodDays = if (people > 0) food / people else null,
            expired = expired.sortedBy { it.expires },
            expiringSoon = soon.sortedBy { it.expires },
            items = items,
            missing = items.filter { it.id !in ticked },
        )
    }
}
