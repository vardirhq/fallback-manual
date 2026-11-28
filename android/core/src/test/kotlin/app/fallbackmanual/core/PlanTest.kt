package app.fallbackmanual.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlanTest {
    private fun done(plan: EmergencyPlan) = PlanSteps.of(plan).filter { it.done }.map { it.id }.toSet()

    @Test
    fun anEmptyPlanHasEveryStepToDo() {
        val plan = EmergencyPlan()
        assertTrue(plan.isEmpty)
        assertEquals(emptySet<String>(), done(plan))
        assertEquals(9, PlanSteps.of(plan).size)
    }

    @Test
    fun stepsFollowWhatThePlanHolds() {
        val plan = EmergencyPlan(
            values = mapOf("alerts" to "Radio", "shelter_home" to "Basement", "destination" to "Aunt's house", "vet_name" to "Dr Vet"),
            entries = listOf(
                PlanEntry("1", EntryKind.Meeting, mapOf("location" to "The school gate")),
                PlanEntry("2", EntryKind.Member, mapOf("name" to "Kim")),
            ),
            practiced = LocalDate.of(2026, 11, 1),
        )
        assertFalse(plan.isEmpty)
        assertEquals(setOf("alerts", "shelter_leave", "meeting", "medical", "practiced"), done(plan))
        // Contacts needs both a household member and an emergency contact.
        val withContact = plan.copy(entries = plan.entries + PlanEntry("3", EntryKind.Contact, mapOf("name" to "Neighbor")))
        assertTrue("contacts" in done(withContact))
    }

    @Test
    fun fieldKeysAreUniqueAcrossSections() {
        val keys = PlanSection.entries.flatMap { it.fields }
        assertEquals(keys.size, keys.toSet().size)
        EntryKind.entries.forEach { assertTrue(it.titleField in it.fields) }
    }
}

class ReviewStateTest {
    private val today = LocalDate.of(2026, 11, 28)

    @Test
    fun aReviewIsCurrentUntilItsReviewPeriodEndsOnThePhone() {
        assertEquals(ReviewState.Reviewed, ReviewState.of("reviewed", "2027-01-01", today))
        assertEquals(ReviewState.Reviewed, ReviewState.of("reviewed", "2026-11-28", today)) // the last day still counts
        assertEquals(ReviewState.Outdated, ReviewState.of("reviewed", "2026-11-27", today))
        assertEquals(ReviewState.Outdated, ReviewState.of("outdated", null, today))
        assertEquals(ReviewState.Awaiting, ReviewState.of("awaiting", null, today))
        assertEquals(ReviewState.Awaiting, ReviewState.of(null, null, today)) // never presented as reviewed
    }
}
