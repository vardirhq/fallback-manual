package app.fallbackmanual.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.fallbackmanual.PlanPrint
import app.fallbackmanual.PreparednessStore
import app.fallbackmanual.R
import app.fallbackmanual.core.EmergencyPlan
import app.fallbackmanual.core.EntryKind
import app.fallbackmanual.core.PlanEntry
import app.fallbackmanual.core.PlanSection
import app.fallbackmanual.core.PlanSteps
import java.time.LocalDate

/*
 * Routes: plan, plan-section/<PlanSection>, plan-entry/<EntryKind>/<id> (id "new" to add one).
 * The plan is kept with the rest of the preparedness data, so "Delete all preparedness data" and
 * "Save a copy" on the Prepare tab cover it too.
 */

private val Gutter = PaddingValues(horizontal = 20.dp)

/** Field keys (core/Plan.kt) -> their labels. PreparednessStoreTest checks that none is missing. */
internal val FIELD_LABELS: Map<String, Int> = mapOf(
    "home_phone" to R.string.plan_f_home_phone,
    "address" to R.string.plan_f_address,
    "alerts" to R.string.plan_f_alerts,
    "shelter_home" to R.string.plan_f_shelter_home,
    "leave_route" to R.string.plan_f_leave_route,
    "destination" to R.string.plan_f_destination,
    "transport" to R.string.plan_f_transport,
    "helpers" to R.string.plan_f_helpers,
    "pets" to R.string.plan_f_pets,
    "poison_control" to R.string.plan_f_poison_control,
    "doctor_name" to R.string.plan_f_doctor_name,
    "doctor_phone" to R.string.plan_f_doctor_phone,
    "pediatrician_name" to R.string.plan_f_pediatrician_name,
    "pediatrician_phone" to R.string.plan_f_pediatrician_phone,
    "allergies" to R.string.plan_f_allergies,
    "insurance_name" to R.string.plan_f_insurance_name,
    "insurance_policy" to R.string.plan_f_insurance_policy,
    "assistive_devices" to R.string.plan_f_assistive_devices,
    "vet_name" to R.string.plan_f_vet_name,
    "vet_phone" to R.string.plan_f_vet_phone,
    "medical_other" to R.string.plan_f_medical_other,
    "name" to R.string.plan_f_name,
    "mobile" to R.string.plan_f_mobile,
    "other_contact" to R.string.plan_f_other_contact,
    "email" to R.string.plan_f_email,
    "member_medical" to R.string.plan_f_member_medical,
    "phone" to R.string.plan_f_phone,
    "website" to R.string.plan_f_website,
    "pickup" to R.string.plan_f_pickup,
    "location" to R.string.plan_f_location,
    "instructions" to R.string.plan_f_instructions,
)

internal val SECTION_TITLES: Map<PlanSection, Int> = mapOf(
    PlanSection.Household to R.string.plan_s_household,
    PlanSection.Arrangements to R.string.plan_s_arrangements,
    PlanSection.Medical to R.string.plan_s_medical,
)

internal val KIND_TITLES: Map<EntryKind, Int> = mapOf(
    EntryKind.Meeting to R.string.plan_k_meeting,
    EntryKind.Member to R.string.plan_k_member,
    EntryKind.Contact to R.string.plan_k_contact,
    EntryKind.Place to R.string.plan_k_place,
)

internal val KIND_ADD: Map<EntryKind, Int> = mapOf(
    EntryKind.Meeting to R.string.plan_add_meeting,
    EntryKind.Member to R.string.plan_add_member,
    EntryKind.Contact to R.string.plan_add_contact,
    EntryKind.Place to R.string.plan_add_place,
)

internal val STEP_LABELS: Map<String, Int> = mapOf(
    "alerts" to R.string.plan_step_alerts,
    "shelter_leave" to R.string.plan_step_shelter_leave,
    "meeting" to R.string.plan_step_meeting,
    "contacts" to R.string.plan_step_contacts,
    "places" to R.string.plan_step_places,
    "medical" to R.string.plan_step_medical,
    "helpers" to R.string.plan_step_helpers,
    "pets" to R.string.plan_step_pets,
    "practiced" to R.string.plan_step_practiced,
)

/** The order the plan is shown in: what is needed first in an emergency comes first. */
private val ORDER: List<Any> = listOf(
    EntryKind.Meeting, EntryKind.Member, EntryKind.Contact, PlanSection.Household,
    PlanSection.Arrangements, EntryKind.Place, PlanSection.Medical,
)

// -- The plan -----------------------------------------------------------------

@Composable
fun PlanScreen(go: (String) -> Unit, back: () -> Unit) {
    val store = LocalPreparedness.current
    val plan = store.data.plan
    val context = LocalContext.current
    val articles = load(Unit) { kb -> kb.summaries(listOf("household-plan", "evacuation", "pets")).associateBy { it.id } }
        .value?.getOrNull().orEmpty()
    val steps = PlanSteps.of(plan)
    Scaffold(containerColor = fm.bg, topBar = { Bar(stringResource(R.string.bar_plan), back) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Gutter).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrepTitle(stringResource(R.string.plan_title))
            Text(stringResource(R.string.plan_intro), style = MaterialTheme.typography.bodyLarge, color = fm.ink)

            // What is still empty, from the household-plan article's steps.
            val todo = steps.filter { !it.done }
            if (todo.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth().clip(Radius).background(fm.forestBg).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(stringResource(R.string.plan_todo, steps.size - todo.size, steps.size),
                        style = MaterialTheme.typography.titleMedium, color = fm.ink)
                    todo.forEach { s ->
                        Text("○  " + stringResource(STEP_LABELS.getValue(s.id)), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
                    }
                }
            }

            ORDER.forEach { part ->
                when (part) {
                    is EntryKind -> EntriesBlock(part, plan, go)
                    is PlanSection -> SectionBlock(part, plan, go)
                }
            }

            SectionLabel(stringResource(R.string.plan_practice))
            Text(
                plan.practiced?.let { stringResource(R.string.plan_practiced_on, it.toString()) } ?: stringResource(R.string.plan_not_practiced),
                style = MaterialTheme.typography.bodyLarge, color = fm.ink,
            )
            OutlineButton(stringResource(R.string.plan_practiced_today)) { store.setPracticed(LocalDate.now()) }

            SectionLabel(stringResource(R.string.plan_paper))
            Text(stringResource(R.string.plan_paper_body), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
            BigButton(stringResource(R.string.plan_print)) { PlanPrint.print(context, plan) }
            Text(stringResource(R.string.plan_data_note), style = MaterialTheme.typography.bodyMedium, color = fm.muted)

            ArticleLinks(listOf("household-plan", "evacuation", "pets"), articles, go)
        }
    }
}

@Composable
private fun EntriesBlock(kind: EntryKind, plan: EmergencyPlan, go: (String) -> Unit) {
    SectionLabel(stringResource(KIND_TITLES.getValue(kind)))
    plan.entries(kind).forEach { e ->
        Column(
            Modifier.fillMaxWidth().clip(Radius).background(fm.surface)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.plan_edit)) { go("plan-entry/${kind.name}/${e.id}") }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(e.title, style = MaterialTheme.typography.titleMedium, color = fm.ink)
            kind.fields.filter { it != kind.titleField }.forEach { f -> e.values[f]?.let { FieldLine(f, it) } }
        }
    }
    OutlineButton(stringResource(KIND_ADD.getValue(kind))) { go("plan-entry/${kind.name}/new") }
}

@Composable
private fun SectionBlock(section: PlanSection, plan: EmergencyPlan, go: (String) -> Unit) {
    SectionLabel(stringResource(SECTION_TITLES.getValue(section)))
    if (plan.hasAny(section)) {
        Column(
            Modifier.fillMaxWidth().clip(Radius).background(fm.surface).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            section.fields.forEach { f -> plan.values[f]?.let { FieldLine(f, it) } }
        }
    }
    OutlineButton(stringResource(if (plan.hasAny(section)) R.string.plan_edit else R.string.plan_fill_in)) { go("plan-section/${section.name}") }
}

/** One field: its label, and its value. Phone numbers open the phone's dialer (no permission needed). */
@Composable
private fun FieldLine(key: String, value: String) {
    val context = LocalContext.current
    Column {
        Text(stringResource(FIELD_LABELS.getValue(key)), style = MaterialTheme.typography.labelSmall, color = fm.muted)
        if (key in EmergencyPlan.PHONE_FIELDS) {
            val call = stringResource(R.string.plan_call)
            Text(
                value, style = MaterialTheme.typography.titleMedium, color = fm.forest, textDecoration = TextDecoration.Underline,
                modifier = Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClickLabel = call) {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", value, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) } // a phone with no dialer does nothing
                }.padding(vertical = 8.dp),
            )
        } else {
            Text(value, style = MaterialTheme.typography.bodyLarge, color = fm.ink)
        }
    }
}

/** On the home screen once a plan exists, so it can be found quickly in an emergency. */
@Composable
fun PlanHomeRow(go: (String) -> Unit, modifier: Modifier = Modifier) {
    val plan = LocalPreparedness.current.data.plan
    if (plan.isEmpty) return
    Row(
        modifier.fillMaxWidth().clip(Radius).background(fm.surface).clickable(role = Role.Button) { go("plan") }
            .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FmIcons.stroke(FmIcons.CHECKLIST), contentDescription = null, tint = fm.forest, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(stringResource(R.string.plan_title), style = MaterialTheme.typography.titleMedium, color = fm.ink)
            plan.entries(EntryKind.Meeting).firstOrNull()?.let {
                Text(stringResource(R.string.plan_home_meeting, it.title), style = MaterialTheme.typography.bodyMedium, color = fm.muted)
            }
        }
        Icon(FmIcons.stroke(FmIcons.CHEVRON), contentDescription = null, tint = fm.muted, modifier = Modifier.size(20.dp))
    }
}

// -- Editors ------------------------------------------------------------------

@Composable
fun PlanSectionScreen(name: String, back: () -> Unit) {
    val section = runCatching { PlanSection.valueOf(name) }.getOrNull() ?: run { LaunchedEffect(Unit) { back() }; return }
    val store = LocalPreparedness.current
    val start = store.data.plan
    // One saveable string per field, in the section's order.
    var values by rememberSaveable { mutableStateOf(section.fields.map { start.value(it) }) }
    Scaffold(containerColor = fm.bg, topBar = { Bar(stringResource(R.string.bar_plan), back) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Gutter).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrepTitle(stringResource(SECTION_TITLES.getValue(section)))
            if (section == PlanSection.Arrangements) {
                Text(stringResource(R.string.plan_arrangements_intro), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
            }
            section.fields.forEachIndexed { i, f ->
                TextBox(stringResource(FIELD_LABELS.getValue(f)), values[i], keyboardFor(f)) { v ->
                    values = values.toMutableList().apply { set(i, v) }
                }
            }
            Text(stringResource(R.string.prep_stays_here), style = MaterialTheme.typography.bodyMedium, color = fm.muted)
            BigButton(stringResource(R.string.prep_save), Modifier.padding(top = 8.dp)) {
                store.setPlanValues(section.fields.zip(values).toMap())
                back()
            }
        }
    }
}

@Composable
fun PlanEntryScreen(arg: String, back: () -> Unit) {
    val kind = runCatching { EntryKind.valueOf(arg.substringBefore('/')) }.getOrNull() ?: run { LaunchedEffect(Unit) { back() }; return }
    val id = arg.substringAfter('/', "new")
    val store = LocalPreparedness.current
    val existing = store.data.plan.entries.firstOrNull { it.id == id && it.kind == kind }
    var values by rememberSaveable { mutableStateOf(kind.fields.map { existing?.values?.get(it).orEmpty() }) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val titleIndex = kind.fields.indexOf(kind.titleField)
    val titleOk = values[titleIndex].isNotBlank()
    Scaffold(containerColor = fm.bg, topBar = { Bar(stringResource(R.string.bar_plan), back) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Gutter).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrepTitle(stringResource(if (existing == null) KIND_ADD.getValue(kind) else KIND_TITLES.getValue(kind)))
            if (kind == EntryKind.Meeting) {
                Text(stringResource(R.string.plan_meeting_intro), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
            }
            kind.fields.forEachIndexed { i, f ->
                val missing = i == titleIndex && tried && !titleOk
                TextBox(stringResource(FIELD_LABELS.getValue(f)), values[i], keyboardFor(f), isError = missing,
                    supporting = if (missing) stringResource(R.string.prep_name_needed) else null) { v ->
                    values = values.toMutableList().apply { set(i, v) }
                }
            }
            Text(stringResource(R.string.prep_stays_here), style = MaterialTheme.typography.bodyMedium, color = fm.muted)
            BigButton(stringResource(R.string.prep_save), Modifier.padding(top = 8.dp)) {
                tried = true
                if (titleOk) {
                    store.putEntry(PlanEntry(existing?.id ?: PreparednessStore.newId(), kind, kind.fields.zip(values).toMap()))
                    back()
                }
            }
            if (existing != null) {
                OutlineButton(stringResource(R.string.plan_delete_entry)) {
                    store.removeEntry(existing.id)
                    back()
                }
            }
        }
    }
}

private fun keyboardFor(field: String): KeyboardType = when (field) {
    in EmergencyPlan.PHONE_FIELDS -> KeyboardType.Phone
    "email" -> KeyboardType.Email
    "website" -> KeyboardType.Uri
    else -> KeyboardType.Text
}
