package app.fallbackmanual.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.fallbackmanual.PreparednessStore
import app.fallbackmanual.R
import app.fallbackmanual.core.ArticleSummary
import app.fallbackmanual.core.Assessment
import app.fallbackmanual.core.Country
import app.fallbackmanual.core.Household
import app.fallbackmanual.core.PlanSteps
import app.fallbackmanual.core.Preparedness
import app.fallbackmanual.core.Supply
import app.fallbackmanual.core.SupplyCategory
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ceil

val LocalPreparedness = staticCompositionLocalOf<PreparednessStore> { error("no PreparednessStore") }

private val Gutter = PaddingValues(horizontal = 20.dp)

/*
 * Routes: prepare (tab), household, supplies, supply/<id> (supply/new to add one).
 * The module is optional: until the household is set up, the tab only explains what it does.
 */

/** Checklist line ids (core/Preparedness.kt) -> their text. PrepareStringsTest checks that none is missing. */
internal val ITEM_LABELS: Map<String, Int> = mapOf(
    "no_cooking" to R.string.prep_item_no_cooking,
    "no_warm_clothes" to R.string.prep_item_no_warm_clothes,
    "no_matches_candles" to R.string.prep_item_no_matches_candles,
    "no_firewood" to R.string.prep_item_no_firewood,
    "no_place_to_stay" to R.string.prep_item_no_place_to_stay,
    "no_flashlights" to R.string.prep_item_no_flashlights,
    "no_dab_radio" to R.string.prep_item_no_dab_radio,
    "no_medicines" to R.string.prep_item_no_medicines,
    "no_first_aid" to R.string.prep_item_no_first_aid,
    "no_iodine" to R.string.prep_item_no_iodine,
    "no_hygiene" to R.string.prep_item_no_hygiene,
    "no_diapers" to R.string.prep_item_no_diapers,
    "no_batteries" to R.string.prep_item_no_batteries,
    "no_cash_cards" to R.string.prep_item_no_cash_cards,
    "no_pet_supplies" to R.string.prep_item_no_pet_supplies,
    "no_phone_list" to R.string.prep_item_no_phone_list,
    "us_can_opener" to R.string.prep_item_us_can_opener,
    "us_radio" to R.string.prep_item_us_radio,
    "us_flashlight" to R.string.prep_item_us_flashlight,
    "us_first_aid" to R.string.prep_item_us_first_aid,
    "us_batteries" to R.string.prep_item_us_batteries,
    "us_phone_charger" to R.string.prep_item_us_phone_charger,
    "us_whistle" to R.string.prep_item_us_whistle,
    "us_dust_mask" to R.string.prep_item_us_dust_mask,
    "us_sheeting_tape" to R.string.prep_item_us_sheeting_tape,
    "us_sanitation" to R.string.prep_item_us_sanitation,
    "us_wrench" to R.string.prep_item_us_wrench,
    "us_maps" to R.string.prep_item_us_maps,
    "us_medicines" to R.string.prep_item_us_medicines,
    "us_infant" to R.string.prep_item_us_infant,
    "us_pet_supplies" to R.string.prep_item_us_pet_supplies,
    "us_blankets" to R.string.prep_item_us_blankets,
    "us_clothing" to R.string.prep_item_us_clothing,
    "us_fire_extinguisher" to R.string.prep_item_us_fire_extinguisher,
    "us_matches" to R.string.prep_item_us_matches,
    "us_cash" to R.string.prep_item_us_cash,
)

internal val CATEGORY_LABELS: Map<SupplyCategory, Int> = mapOf(
    SupplyCategory.Water to R.string.prep_cat_water,
    SupplyCategory.Food to R.string.prep_cat_food,
    SupplyCategory.Medicine to R.string.prep_cat_medicine,
    SupplyCategory.FirstAid to R.string.prep_cat_first_aid,
    SupplyCategory.LightPower to R.string.prep_cat_light_power,
    SupplyCategory.Communication to R.string.prep_cat_communication,
    SupplyCategory.HeatCooking to R.string.prep_cat_heat_cooking,
    SupplyCategory.Hygiene to R.string.prep_cat_hygiene,
    SupplyCategory.CashDocuments to R.string.prep_cat_cash_documents,
    SupplyCategory.Pets to R.string.prep_cat_pets,
    SupplyCategory.Other to R.string.prep_cat_other,
)

@StringRes
private fun countryLabel(c: Country) = when (c) {
    Country.NO -> R.string.prep_country_no
    Country.US -> R.string.prep_country_us
}

/** The country whose guidance to start with: Norway for Norwegian readers or phones, else the US. */
private fun defaultCountry(): Country {
    val l = Locale.getDefault()
    return if (l.country == "NO" || l.language in setOf("nb", "nn", "no")) Country.NO else Country.US
}

private fun num(x: Double, decimals: Int = 0): String = String.format(Locale.getDefault(), "%.${decimals}f", x)

/** Liters, rounded up to whole liters, with gallons for US guidance. */
@Composable
private fun liters(l: Double, country: Country): String {
    val whole = if (l <= 0.0) 0.0 else ceil(l - 1e-9) // never "-0"
    return if (country == Country.US) stringResource(R.string.prep_liters_gallons, num(whole), num(l / Preparedness.LITERS_PER_GALLON, 1))
    else stringResource(R.string.prep_liters, num(whole))
}

// -- Overview (tab) -----------------------------------------------------------

@Composable
fun PrepareScreen(go: (String) -> Unit, bottomBar: @Composable () -> Unit) {
    val store = LocalPreparedness.current
    val data = store.data
    val household = data.household
    Scaffold(containerColor = fm.bg, topBar = { Bar(stringResource(R.string.bar_prepare), null) }, bottomBar = bottomBar) { pad ->
        val modifier = Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Gutter).padding(bottom = 32.dp)
        if (household == null) {
            PrepareIntro(modifier, start = { go("household") }, plan = { go("plan") })
        } else {
            val assessment = remember(data) { Preparedness.assess(household, data.supplies, data.ticked, LocalDate.now()) }
            PrepareOverview(household, assessment, data.supplies.size, go, modifier)
        }
    }
}

@Composable
private fun PrepareIntro(modifier: Modifier, start: () -> Unit, plan: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PrepTitle(stringResource(R.string.prep_title))
        Text(stringResource(R.string.prep_intro), style = MaterialTheme.typography.bodyLarge, color = fm.ink)
        Callout(CalloutKind.Info, stringResource(R.string.prep_private_title), stringResource(R.string.prep_private_body))
        BigButton(stringResource(R.string.prep_start), onClick = start)
        OutlineButton(stringResource(R.string.plan_open), onClick = plan)
        Text(stringResource(R.string.prep_optional), style = MaterialTheme.typography.bodyMedium, color = fm.muted)
    }
}

@Composable
internal fun PrepTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineLarge, color = fm.ink, modifier = Modifier.semantics { heading() })
}

@Composable
private fun PrepareOverview(h: Household, a: Assessment, supplyCount: Int, go: (String) -> Unit, modifier: Modifier) {
    val g = a.guidance
    val articles = load(Unit) { kb -> kb.summaries(Preparedness.allArticleIds()).associateBy { it.id } }.value?.getOrNull().orEmpty()
    val store = LocalPreparedness.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PrepTitle(stringResource(R.string.prep_title))
        Callout(CalloutKind.Caution, stringResource(R.string.prep_draft_title), stringResource(R.string.prep_draft_body))

        // Household
        Text(householdLine(h), style = MaterialTheme.typography.titleMedium, color = fm.ink)
        Text(stringResource(R.string.prep_compared_with, stringResource(countryLabel(h.country))),
            style = MaterialTheme.typography.bodyMedium, color = fm.muted)
        if (h.dietNotes.isNotBlank()) Note(stringResource(R.string.prep_diet_notes), h.dietNotes)
        if (h.medicalNotes.isNotBlank()) Note(stringResource(R.string.prep_medical_notes), h.medicalNotes)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(stringResource(R.string.prep_edit_household), Modifier.weight(1f)) { go("household") }
            OutlineButton(pluralStringResource(R.plurals.prep_supplies_button, supplyCount, supplyCount), Modifier.weight(1f)) { go("supplies") }
        }
        if (a.gapCount > 0) {
            Callout(CalloutKind.Caution, pluralStringResource(R.plurals.prep_gaps, a.gapCount, a.gapCount))
        } else if (a.people > 0) {
            Callout(CalloutKind.Info, stringResource(R.string.prep_no_gaps))
        }

        // Water
        SectionLabel(stringResource(R.string.prep_cat_water), accent = a.waterShort)
        if (a.people == 0) {
            Text(stringResource(R.string.prep_no_people), style = MaterialTheme.typography.bodyLarge, color = fm.ink)
        } else {
            Big(stringResource(R.string.prep_of, liters(a.waterLiters, g.country), liters(a.waterGoalLiters, g.country)))
            a.waterDays?.takeIf { a.waterLiters > 0 }?.let { Text(stringResource(R.string.prep_water_lasts, num(it, 1)), style = MaterialTheme.typography.bodyLarge, color = fm.ink) }
            Text(
                if (g.country == Country.NO) stringResource(R.string.prep_water_rule_no)
                else stringResource(R.string.prep_water_rule_us, liters(a.waterMinLiters, g.country)),
                style = MaterialTheme.typography.bodyMedium, color = fm.muted,
            )
            if (a.waterShort) Callout(CalloutKind.Caution, stringResource(R.string.prep_water_short))
            else if (a.waterBelowGoal) Callout(CalloutKind.Info, stringResource(R.string.prep_water_below_goal))
            if (g.country == Country.US && (h.extraWaterNeeds || h.hotClimate || h.pets > 0)) {
                Text(stringResource(R.string.prep_water_more_us), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
            }
            if (h.pets > 0) Text(stringResource(R.string.prep_pets_not_counted), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
        }
        ArticleLinks(Preparedness.WATER_ARTICLES, articles, go)

        // Food
        SectionLabel(stringResource(R.string.prep_cat_food), accent = a.foodShort)
        if (a.people > 0) {
            Big(pluralDays(a.foodDays ?: 0.0))
            Text(
                g.foodDays?.let { stringResource(R.string.prep_food_rule_no, it) } ?: stringResource(R.string.prep_food_rule_us),
                style = MaterialTheme.typography.bodyMedium, color = fm.muted,
            )
            if (a.foodShort) Callout(CalloutKind.Caution, stringResource(R.string.prep_food_short))
            Text(stringResource(R.string.prep_food_how), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
        }
        ArticleLinks(Preparedness.FOOD_ARTICLES, articles, go)

        // Dates
        if (a.expired.isNotEmpty() || a.expiringSoon.isNotEmpty()) {
            SectionLabel(stringResource(R.string.prep_dates), accent = a.expired.isNotEmpty())
            a.expired.forEach { s -> SupplyDateRow(s, expired = true) { go("supply/${s.id}") } }
            a.expiringSoon.forEach { s -> SupplyDateRow(s, expired = false) { go("supply/${s.id}") } }
            if (a.expired.isNotEmpty()) Text(stringResource(R.string.prep_expired_not_counted), style = MaterialTheme.typography.bodyMedium, color = fm.muted)
        }

        // Checklist
        SectionLabel(stringResource(R.string.prep_checklist, a.items.size - a.missing.size, a.items.size))
        Text(stringResource(R.string.prep_checklist_from, stringResource(countryLabel(g.country))),
            style = MaterialTheme.typography.bodyMedium, color = fm.muted)
        a.items.forEach { item ->
            val label = stringResource(ITEM_LABELS.getValue(item.id))
            CheckRow(label, checked = item.id !in a.missing.map { it.id }.toSet()) { store.toggle(item.id) }
            ArticleLinks(item.articles, articles, go, Modifier.padding(start = 48.dp))
        }
        // Equipment that is dangerous to use wrongly: point to the article, say nothing of our own.
        if (h.backupPower) ArticleLinks(listOf("generator-safety"), articles, go)
        if (h.woodStove || h.indoorHeater || h.powerlessCooking) ArticleLinks(listOf("carbon-monoxide"), articles, go)

        // Plan
        SectionLabel(stringResource(R.string.prep_plan))
        Text(stringResource(R.string.prep_plan_body), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
        val planSteps = PlanSteps.of(store.data.plan)
        Text(stringResource(R.string.plan_todo, planSteps.count { it.done }, planSteps.size),
            style = MaterialTheme.typography.titleMedium, color = fm.ink)
        BigButton(stringResource(R.string.plan_open)) { go("plan") }
        ArticleLinks(Preparedness.PLAN_ARTICLES, articles, go)

        // Assumptions and sources
        SectionLabel(stringResource(R.string.prep_assumptions))
        listOf(
            stringResource(R.string.prep_assume_1),
            stringResource(R.string.prep_assume_2),
            stringResource(R.string.prep_assume_3),
            stringResource(R.string.prep_assume_4),
            stringResource(R.string.prep_assume_5, Preparedness.EXPIRING_SOON_DAYS.toInt()),
        ).forEach { Text("–  $it", style = MaterialTheme.typography.bodyMedium, color = fm.ink) }
        SectionLabel(stringResource(R.string.prep_sources))
        g.sources.forEach { s ->
            Column {
                Text(stringResource(R.string.source_line_unchecked, s.title, s.publisher), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
                s.url?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = fm.muted) }
            }
        }

        // The data itself
        SectionLabel(stringResource(R.string.prep_your_data))
        DataActions()
    }
}

@Composable
private fun householdLine(h: Household): String {
    val parts = mutableListOf(pluralStringResource(R.plurals.prep_adults, h.adults, h.adults))
    if (h.children > 0) parts += pluralStringResource(R.plurals.prep_children, h.children, h.children)
    if (h.pets > 0) parts += pluralStringResource(R.plurals.prep_pets, h.pets, h.pets)
    return parts.joinToString(", ")
}

@Composable
private fun pluralDays(days: Double): String {
    val whole = days.toInt()
    return pluralStringResource(R.plurals.prep_food_days, whole, num(days, 1))
}

@Composable
private fun Big(text: String) {
    Text(text, style = MaterialTheme.typography.headlineMedium, color = fm.ink)
}

@Composable
private fun Note(label: String, text: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = fm.forest)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = fm.ink)
    }
}

/** Links to the articles in [ids] that this copy of the manual has. */
@Composable
internal fun ArticleLinks(ids: List<String>, articles: Map<String, ArticleSummary>, go: (String) -> Unit, modifier: Modifier = Modifier) {
    val present = ids.mapNotNull { articles[it] }
    if (present.isEmpty()) return
    Column(modifier) {
        present.forEach { s ->
            Text(
                stringResource(R.string.prep_read, s.title),
                style = MaterialTheme.typography.bodyMedium, color = fm.forest, textDecoration = TextDecoration.Underline,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button) { go("article/${s.id}") }
                    .padding(vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Checkbox) { onToggle() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = fm.forest, uncheckedColor = fm.muted))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = fm.ink, modifier = Modifier.padding(start = 14.dp))
    }
}

@Composable
private fun SupplyDateRow(s: Supply, expired: Boolean, onClick: () -> Unit) {
    Text(
        stringResource(if (expired) R.string.prep_expired_on else R.string.prep_expires_on, s.name, s.expires.toString()),
        style = MaterialTheme.typography.bodyLarge, color = if (expired) fm.accentText else fm.ink,
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
    )
}

/** Export to a file the person saves themselves, import one, or delete everything. */
@Composable
private fun DataActions() {
    val store = LocalPreparedness.current
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    val saved = stringResource(R.string.prep_exported)
    val exportFailed = stringResource(R.string.prep_export_failed)
    val importFailed = stringResource(R.string.prep_import_failed)
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        message = runCatching {
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(store.export().toByteArray()) }
        }.fold({ saved }, { exportFailed.format(it.message ?: it.toString()) })
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            PreparednessStore.decode(text) // check it before asking
            text
        }.fold({ pendingImport = it }, { message = importFailed.format(it.message ?: it.toString()) })
    }
    Text(stringResource(R.string.prep_data_body), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
    OutlineButton(stringResource(R.string.prep_export)) { exporter.launch("fallback-preparedness.json") }
    OutlineButton(stringResource(R.string.prep_import)) { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
    OutlineButton(stringResource(R.string.prep_delete_all)) { confirmDelete = true }
    message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = fm.muted) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.prep_delete_title)) },
            text = { Text(stringResource(R.string.prep_delete_body)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; store.clear() }) { Text(stringResource(R.string.prep_delete_confirm)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.source_external_cancel)) } },
        )
    }
    pendingImport?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.prep_import_title)) },
            text = { Text(stringResource(R.string.prep_import_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    message = runCatching { store.import(text) }.fold({ null }, { importFailed.format(it.message ?: it.toString()) })
                }) { Text(stringResource(R.string.prep_import_confirm)) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.source_external_cancel)) } },
        )
    }
}

// -- Household ----------------------------------------------------------------

@Composable
fun HouseholdScreen(back: () -> Unit) {
    val store = LocalPreparedness.current
    val start = store.data.household ?: Household(country = defaultCountry())
    var country by rememberSaveable { mutableStateOf(start.country) }
    var adults by rememberSaveable { mutableIntStateOf(start.adults) }
    var children by rememberSaveable { mutableIntStateOf(start.children) }
    var pets by rememberSaveable { mutableIntStateOf(start.pets) }
    var medicines by rememberSaveable { mutableStateOf(start.regularMedicines) }
    var infant by rememberSaveable { mutableStateOf(start.infant) }
    var extraWater by rememberSaveable { mutableStateOf(start.extraWaterNeeds) }
    var hot by rememberSaveable { mutableStateOf(start.hotClimate) }
    var wood by rememberSaveable { mutableStateOf(start.woodStove) }
    var heater by rememberSaveable { mutableStateOf(start.indoorHeater) }
    var cooking by rememberSaveable { mutableStateOf(start.powerlessCooking) }
    var power by rememberSaveable { mutableStateOf(start.backupPower) }
    var diet by rememberSaveable { mutableStateOf(start.dietNotes) }
    var medical by rememberSaveable { mutableStateOf(start.medicalNotes) }
    Scaffold(containerColor = fm.bg, topBar = { Bar(stringResource(R.string.bar_prepare), back) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Gutter).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrepTitle(stringResource(R.string.prep_household))
            SectionLabel(stringResource(R.string.prep_people))
            Counter(stringResource(R.string.prep_adults_label), adults) { adults = it }
            Counter(stringResource(R.string.prep_children_label), children) { children = it }
            Counter(stringResource(R.string.prep_pets_label), pets) { pets = it }

            SectionLabel(stringResource(R.string.prep_needs))
            CheckRow(stringResource(R.string.prep_need_medicines), medicines) { medicines = !medicines }
            CheckRow(stringResource(R.string.prep_need_infant), infant) { infant = !infant }
            CheckRow(stringResource(R.string.prep_need_extra_water), extraWater) { extraWater = !extraWater }
            CheckRow(stringResource(R.string.prep_need_hot), hot) { hot = !hot }
            TextBox(stringResource(R.string.prep_diet_notes), diet) { diet = it }
            TextBox(stringResource(R.string.prep_medical_notes), medical) { medical = it }

            SectionLabel(stringResource(R.string.prep_equipment))
            CheckRow(stringResource(R.string.prep_has_wood_stove), wood) { wood = !wood }
            CheckRow(stringResource(R.string.prep_has_indoor_heater), heater) { heater = !heater }
            CheckRow(stringResource(R.string.prep_has_cooking), cooking) { cooking = !cooking }
            CheckRow(stringResource(R.string.prep_has_backup_power), power) { power = !power }

            SectionLabel(stringResource(R.string.prep_country))
            Column(Modifier.selectableGroup()) {
                Country.entries.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).selectable(c == country, role = Role.RadioButton) { country = c },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = c == country, onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = fm.accentText, unselectedColor = fm.muted))
                        Text(stringResource(countryLabel(c)), style = MaterialTheme.typography.bodyLarge, color = fm.ink,
                            modifier = Modifier.padding(start = 14.dp))
                    }
                }
            }
            Text(stringResource(R.string.prep_stays_here), style = MaterialTheme.typography.bodyMedium, color = fm.muted)
            BigButton(stringResource(R.string.prep_save), Modifier.padding(top = 8.dp)) {
                store.setHousehold(
                    Household(country, adults, children, pets, medicines, infant, extraWater, hot, wood, heater, cooking, power,
                        diet.trim(), medical.trim()),
                )
                back()
            }
        }
    }
}

@Composable
private fun Counter(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = fm.ink, modifier = Modifier.weight(1f))
        RoundButton("−", stringResource(R.string.prep_fewer, label), enabled = value > 0) { onChange(value - 1) }
        Text(value.toString(), style = MaterialTheme.typography.headlineSmall, color = fm.ink,
            modifier = Modifier.padding(horizontal = 16.dp).semantics { contentDescription = "$label: $value" })
        RoundButton("+", stringResource(R.string.prep_more, label), enabled = value < 99) { onChange(value + 1) }
    }
}

@Composable
private fun RoundButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp)
        .border(2.dp, if (enabled) fm.ink else fm.rule, Radius).semantics { contentDescription = description }) {
        Text(symbol, style = MaterialTheme.typography.headlineSmall, color = if (enabled) fm.ink else fm.rule)
    }
}

@Composable
internal fun TextBox(label: String, value: String, keyboard: KeyboardType = KeyboardType.Text, supporting: String? = null,
                    isError: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        supportingText = supporting?.let { { Text(it) } },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = fm.ink, unfocusedTextColor = fm.ink, focusedBorderColor = fm.forest,
            unfocusedBorderColor = fm.muted, focusedLabelColor = fm.forest, unfocusedLabelColor = fm.muted, cursorColor = fm.forest,
        ),
    )
}

// -- Supplies -------------------------------------------------------------------

@Composable
fun SuppliesScreen(go: (String) -> Unit, back: () -> Unit) {
    val store = LocalPreparedness.current
    val supplies = store.data.supplies
    Scaffold(containerColor = fm.bg, topBar = { Bar(stringResource(R.string.bar_prepare), back) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Gutter).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrepTitle(stringResource(R.string.prep_supplies))
            BigButton(stringResource(R.string.prep_add_supply)) { go("supply/new") }
            if (supplies.isEmpty()) {
                Text(stringResource(R.string.prep_no_supplies), style = MaterialTheme.typography.bodyLarge, color = fm.muted)
            }
            val today = LocalDate.now()
            SupplyCategory.entries.forEach { cat ->
                val inCat = supplies.filter { it.category == cat }
                if (inCat.isEmpty()) return@forEach
                SectionLabel(stringResource(CATEGORY_LABELS.getValue(cat)))
                inCat.forEach { s -> SupplyRow(s, today) { go("supply/${s.id}") } }
            }
        }
    }
}

@Composable
private fun amountText(s: Supply): String? {
    val a = s.amount ?: return null
    return when (s.category) {
        SupplyCategory.Water -> stringResource(R.string.prep_liters, num(a, if (a % 1.0 == 0.0) 0 else 1))
        SupplyCategory.Food -> pluralStringResource(R.plurals.prep_person_days, a.toInt(), num(a, if (a % 1.0 == 0.0) 0 else 1))
        else -> stringResource(R.string.prep_count, num(a, if (a % 1.0 == 0.0) 0 else 1))
    }
}

@Composable
private fun SupplyRow(s: Supply, today: LocalDate, onClick: () -> Unit) {
    val details = listOfNotNull(
        amountText(s),
        s.expires?.let { stringResource(if (it < today) R.string.prep_expired_date else R.string.prep_expires_date, it.toString()) },
        s.location.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    Column(
        Modifier.fillMaxWidth().clip(Radius).background(fm.surface).clickable(role = Role.Button, onClick = onClick).padding(14.dp),
    ) {
        Text(s.name, style = MaterialTheme.typography.titleMedium, color = fm.ink)
        if (details.isNotEmpty()) {
            val expired = s.expires?.let { it < today } == true
            Text(details, style = MaterialTheme.typography.bodyMedium, color = if (expired) fm.accentText else fm.muted)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupplyScreen(id: String, back: () -> Unit) {
    val store = LocalPreparedness.current
    val existing = store.data.supplies.firstOrNull { it.id == id }
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: SupplyCategory.Water) }
    var amount by rememberSaveable { mutableStateOf(existing?.amount?.let { num(it, if (it % 1.0 == 0.0) 0 else 1) }.orEmpty()) }
    var expires by rememberSaveable { mutableStateOf(existing?.expires?.toString().orEmpty()) }
    var location by rememberSaveable { mutableStateOf(existing?.location.orEmpty()) }
    var tried by rememberSaveable { mutableStateOf(false) }

    val parsedAmount = amount.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val amountOk = amount.isBlank() || (parsedAmount != null && parsedAmount >= 0 && parsedAmount.isFinite())
    val parsedDate = expires.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val dateOk = expires.isBlank() || parsedDate != null
    val nameOk = name.isNotBlank()
    val country = store.data.household?.country

    Scaffold(containerColor = fm.bg, topBar = { Bar(stringResource(R.string.bar_prepare), back) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Gutter).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrepTitle(stringResource(if (existing == null) R.string.prep_add_supply else R.string.prep_edit_supply))
            TextBox(stringResource(R.string.prep_supply_name), name, isError = tried && !nameOk,
                supporting = if (tried && !nameOk) stringResource(R.string.prep_name_needed) else null) { name = it }
            SectionLabel(stringResource(R.string.prep_supply_category))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SupplyCategory.entries.forEach { c ->
                    val on = c == category
                    Text(
                        stringResource(CATEGORY_LABELS.getValue(c)),
                        style = MaterialTheme.typography.titleSmall, color = if (on) fm.onOrange else fm.ink,
                        modifier = Modifier.clip(Radius).background(if (on) fm.orange else fm.chipBg)
                            .selectable(on, role = Role.RadioButton) { category = c }
                            .heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
            val amountLabel = stringResource(when (category) {
                SupplyCategory.Water -> R.string.prep_amount_water
                SupplyCategory.Food -> R.string.prep_amount_food
                else -> R.string.prep_amount_count
            })
            val amountHint = when (category) {
                SupplyCategory.Food -> stringResource(R.string.prep_amount_food_hint)
                else -> null
            }
            TextBox(amountLabel, amount, KeyboardType.Decimal, isError = !amountOk,
                supporting = if (!amountOk) stringResource(R.string.prep_amount_invalid) else amountHint) { amount = it }
            TextBox(stringResource(R.string.prep_supply_expires), expires, KeyboardType.Number, isError = !dateOk,
                supporting = stringResource(if (dateOk) R.string.prep_date_hint else R.string.prep_date_invalid)) { expires = it }
            if (category == SupplyCategory.Water && country != null) {
                val months = Preparedness.guidance(country).replaceWaterMonths
                Text(stringResource(if (country == Country.NO) R.string.prep_replace_water_no else R.string.prep_replace_water_us, months),
                    style = MaterialTheme.typography.bodyMedium, color = fm.ink)
            }
            TextBox(stringResource(R.string.prep_supply_location), location) { location = it }
            BigButton(stringResource(R.string.prep_save), Modifier.padding(top = 8.dp)) {
                tried = true
                if (nameOk && amountOk && dateOk) {
                    store.putSupply(Supply(existing?.id ?: PreparednessStore.newId(), name.trim(), category, parsedAmount, parsedDate, location.trim()))
                    back()
                }
            }
            if (existing != null) {
                OutlineButton(stringResource(R.string.prep_delete_supply)) {
                    store.removeSupply(existing.id)
                    back()
                }
            }
        }
    }
}
