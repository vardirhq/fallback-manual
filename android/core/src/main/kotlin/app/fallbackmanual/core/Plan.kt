package app.fallbackmanual.core

import java.time.LocalDate

/*
 * The household emergency plan: what the household has agreed and needs to find in a hurry.
 *
 * Its structure follows Ready.gov's "Make a Plan" form (household information, family members,
 * schools/child care/workplaces, emergency contacts, meeting places, medical information) and the
 * steps of the household-plan and evacuation articles. Every value is the household's own text;
 * the app adds no facts of its own.
 */

/** Fixed fields, filled in once per household. Field keys are unique across sections. */
enum class PlanSection(val fields: List<String>) {
    Household(listOf("home_phone", "address")),
    /** From the household-plan article: alerts, sheltering, leaving, who helps whom, pets. */
    Arrangements(listOf("alerts", "shelter_home", "leave_route", "destination", "transport", "helpers", "pets")),
    Medical(listOf(
        "poison_control", "doctor_name", "doctor_phone", "pediatrician_name", "pediatrician_phone", "allergies",
        "insurance_name", "insurance_policy", "assistive_devices", "vet_name", "vet_phone", "medical_other",
    )),
}

/** Repeating entries. [titleField] names the entry in lists. */
enum class EntryKind(val fields: List<String>, val titleField: String) {
    Member(listOf("name", "mobile", "other_contact", "email", "member_medical"), "name"),
    Place(listOf("name", "address", "phone", "website", "pickup"), "name"),
    Contact(listOf("name", "mobile", "home_phone", "email", "address"), "name"),
    Meeting(listOf("location", "instructions"), "location"),
}

data class PlanEntry(val id: String, val kind: EntryKind, val values: Map<String, String>) {
    val title: String get() = values[kind.titleField].orEmpty()
}

data class EmergencyPlan(
    val values: Map<String, String> = emptyMap(),
    val entries: List<PlanEntry> = emptyList(),
    /** When the household last practiced the plan. */
    val practiced: LocalDate? = null,
) {
    fun value(key: String): String = values[key].orEmpty()
    fun entries(kind: EntryKind): List<PlanEntry> = entries.filter { it.kind == kind }
    fun hasAny(section: PlanSection): Boolean = section.fields.any { value(it).isNotBlank() }
    val isEmpty: Boolean get() = values.values.all { it.isBlank() } && entries.isEmpty() && practiced == null

    companion object {
        /** Fields holding a phone number: shown as a button that opens the phone's dialer. */
        val PHONE_FIELDS = setOf("home_phone", "mobile", "phone", "poison_control", "doctor_phone", "pediatrician_phone", "vet_phone")
    }
}

/**
 * The household-plan article's steps, each checked against what the plan holds. A reminder of
 * what is still empty, not a score. Its text is in the app's strings ("plan_step_<id>").
 */
data class PlanStep(val id: String, val done: Boolean)

object PlanSteps {
    fun of(plan: EmergencyPlan): List<PlanStep> {
        fun filled(vararg keys: String) = keys.any { plan.value(it).isNotBlank() }
        return listOf(
            PlanStep("alerts", filled("alerts")),
            PlanStep("shelter_leave", filled("shelter_home") && filled("leave_route", "destination")),
            PlanStep("meeting", plan.entries(EntryKind.Meeting).isNotEmpty()),
            PlanStep("contacts", plan.entries(EntryKind.Member).isNotEmpty() && plan.entries(EntryKind.Contact).isNotEmpty()),
            PlanStep("places", plan.entries(EntryKind.Place).isNotEmpty()),
            PlanStep("medical", plan.hasAny(PlanSection.Medical)),
            PlanStep("helpers", filled("helpers")),
            PlanStep("pets", filled("pets")),
            PlanStep("practiced", plan.practiced != null),
        )
    }
}
