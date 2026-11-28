package app.fallbackmanual.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class PreparednessTest {
    private val today = LocalDate.of(2026, 11, 28)
    private fun water(l: Double, expires: LocalDate? = null) = Supply("w$l$expires", "Water", SupplyCategory.Water, l, expires)
    private fun food(personDays: Double) = Supply("f$personDays", "Food", SupplyCategory.Food, personDays)

    @Test
    fun norwayAsksForTwentyLitersPerPersonForAWeek() {
        val h = Household(Country.NO, adults = 2, children = 1)
        val a = Preparedness.assess(h, listOf(water(30.0)), emptySet(), today)
        assertEquals(60.0, a.waterGoalLiters, 1e-9)
        assertEquals(60.0, a.waterMinLiters, 1e-9)
        assertEquals(3.5, a.waterDays!!, 1e-9) // 30 L / (3 people x 20/7 L a day)
        assertTrue(a.waterShort)
        val enough = Preparedness.assess(h, listOf(water(60.0)), emptySet(), today)
        assertFalse(enough.waterShort)
        assertFalse(enough.waterBelowGoal)
    }

    @Test
    fun unitedStatesAsksForAGallonADayForThreeDaysAndTwoWeeksIfPossible() {
        val h = Household(Country.US, adults = 2)
        val a = Preparedness.assess(h, listOf(water(25.0)), emptySet(), today)
        assertEquals(2 * 3 * 3.785411784, a.waterMinLiters, 1e-9)
        assertEquals(2 * 14 * 3.785411784, a.waterGoalLiters, 1e-9)
        assertFalse(a.waterShort)
        assertTrue(a.waterBelowGoal)
    }

    @Test
    fun foodIsCountedInDaysAndOnlyNorwayGivesATarget() {
        val no = Preparedness.assess(Household(Country.NO, adults = 2), listOf(food(6.0), food(4.0)), emptySet(), today)
        assertEquals(5.0, no.foodDays!!, 1e-9)
        assertTrue(no.foodShort)
        val us = Preparedness.assess(Household(Country.US, adults = 2), listOf(food(2.0)), emptySet(), today)
        assertNull(us.guidance.foodDays)
        assertFalse(us.foodShort) // Ready.gov gives no number of days, so the app claims no shortfall
    }

    @Test
    fun expiredSuppliesAreNotCountedAndSoonOnesAreListed() {
        val h = Household(Country.NO, adults = 1)
        val expired = water(20.0, today.minusDays(1))
        val soon = water(5.0, today.plusDays(10))
        val later = water(5.0, today.plusDays(200))
        val a = Preparedness.assess(h, listOf(expired, soon, later), emptySet(), today)
        assertEquals(10.0, a.waterLiters, 1e-9)
        assertEquals(listOf(expired), a.expired)
        assertEquals(listOf(soon), a.expiringSoon)
    }

    @Test
    fun checklistFollowsTheHousehold() {
        val ids = { h: Household -> Preparedness.assess(h, emptyList(), emptySet(), today).items.map { it.id } }
        val plain = ids(Household(Country.NO))
        assertFalse("no_pet_supplies" in plain)
        assertFalse("no_medicines" in plain)
        assertFalse("no_firewood" in plain)
        assertTrue("no_place_to_stay" in plain) // no stove or indoor heater
        val full = ids(Household(Country.NO, pets = 1, regularMedicines = true, woodStove = true, infant = true))
        assertTrue(listOf("no_pet_supplies", "no_medicines", "no_firewood", "no_diapers").all { it in full })
        assertFalse("no_place_to_stay" in full)
    }

    @Test
    fun tickedItemsAreNotMissingAndGapsAddUp() {
        val h = Household(Country.US, adults = 1)
        val all = Preparedness.assess(h, emptyList(), emptySet(), today)
        val ticked = all.items.map { it.id }.toSet() - "us_whistle"
        val a = Preparedness.assess(h, emptyList(), ticked, today)
        assertEquals(listOf("us_whistle"), a.missing.map { it.id })
        assertEquals(2, a.gapCount) // the whistle, and no water at all
    }

    @Test
    fun nobodyInTheHouseholdGivesNoDays() {
        val a = Preparedness.assess(Household(Country.NO, adults = 0), listOf(water(10.0)), emptySet(), today)
        assertNull(a.waterDays)
        assertFalse(a.waterShort)
    }

    @Test
    fun everyChecklistIdIsUniqueAndEveryLinkedArticleExists() {
        Country.entries.forEach { c ->
            val ids = Preparedness.guidance(c).checklist.map { it.id }
            assertEquals("duplicate checklist ids for $c", ids.size, ids.toSet().size)
            assertTrue(Preparedness.guidance(c).sources.all { it.url!!.startsWith("https://") })
        }
        val path = System.getProperty("kb.path") ?: return
        if (!File(path).exists()) return
        KnowledgeBase.open(path).use { kb ->
            val missing = Preparedness.allArticleIds().filter { kb.summary(it) == null }
            assertTrue("Preparedness links to articles that don't exist: $missing", missing.isEmpty())
        }
    }
}
