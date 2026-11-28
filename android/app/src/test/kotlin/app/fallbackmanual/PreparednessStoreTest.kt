package app.fallbackmanual

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import app.fallbackmanual.core.Country
import app.fallbackmanual.core.EmergencyPlan
import app.fallbackmanual.core.EntryKind
import app.fallbackmanual.core.PlanEntry
import app.fallbackmanual.core.PlanSection
import app.fallbackmanual.core.PlanSteps
import app.fallbackmanual.core.Household
import app.fallbackmanual.core.Preparedness
import app.fallbackmanual.core.Supply
import app.fallbackmanual.core.SupplyCategory
import app.fallbackmanual.ui.CATEGORY_LABELS
import app.fallbackmanual.ui.ITEM_LABELS
import app.fallbackmanual.ui.FIELD_LABELS
import app.fallbackmanual.ui.KIND_ADD
import app.fallbackmanual.ui.KIND_TITLES
import app.fallbackmanual.ui.SECTION_TITLES
import app.fallbackmanual.ui.STEP_LABELS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreparednessStoreTest {
    private val file = File(Files.createTempDirectory("prep").toFile(), "preparedness.json")

    @Test
    fun savesLoadsExportsAndDeletes() {
        val store = PreparednessStore(file)
        assertNull(store.data.household)
        val h = Household(Country.NO, adults = 2, children = 1, pets = 1, woodStove = true, medicalNotes = "insulin")
        store.setHousehold(h)
        val water = Supply("a", "Bottles", SupplyCategory.Water, 24.0, LocalDate.of(2027, 6, 1), "Basement")
        store.putSupply(water)
        store.putSupply(Supply("b", "Crispbread", SupplyCategory.Food, 10.0))
        store.putSupply(water.copy(amount = 30.0)) // replaces, keeps its place
        store.toggle("no_dab_radio")

        val reloaded = PreparednessStore(file).data
        assertEquals(h, reloaded.household)
        assertEquals(listOf("a", "b"), reloaded.supplies.map { it.id })
        assertEquals(30.0, reloaded.supplies.first().amount!!, 0.0)
        assertEquals(setOf("no_dab_radio"), reloaded.ticked)

        val copy = PreparednessStore(File(file.parentFile, "other.json"))
        copy.import(store.export())
        assertEquals(store.data, copy.data)

        store.clear()
        assertFalse(file.exists())
        assertNull(PreparednessStore(file).data.household)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesFilesThatAreNotPreparednessData() {
        PreparednessStore.decode("""{"format":"something-else"}""")
    }

    @Test
    fun aDamagedFileStartsEmptyInsteadOfCrashing() {
        file.writeText("{ not json")
        assertNull(PreparednessStore(file).data.household)
    }

    @Test
    fun everyChecklistLineAndCategoryHasText() {
        val ids = Country.entries.flatMap { c -> Preparedness.guidance(c).checklist.map { it.id } }.toSet()
        assertEquals(ids, ITEM_LABELS.keys)
        assertTrue(SupplyCategory.entries.all { it in CATEGORY_LABELS })
    }

    @Test
    fun planIsSavedExportedAndDeletedWithTheRest() {
        val store = PreparednessStore(file)
        store.setPlanValues(mapOf("address" to "  1 Main St ", "alerts" to "Radio"))
        store.setPlanValues(mapOf("alerts" to "")) // blank removes
        store.putEntry(PlanEntry("m", EntryKind.Meeting, mapOf("location" to "School gate", "instructions" to "")))
        store.putEntry(PlanEntry("m", EntryKind.Meeting, mapOf("location" to "Library")))
        store.setPracticed(LocalDate.of(2026, 11, 2))

        val plan = PreparednessStore(file).data.plan
        assertEquals(mapOf("address" to "1 Main St"), plan.values)
        assertEquals(listOf(PlanEntry("m", EntryKind.Meeting, mapOf("location" to "Library"))), plan.entries)
        assertEquals(LocalDate.of(2026, 11, 2), plan.practiced)

        val copy = PreparednessStore(File(file.parentFile, "copy.json"))
        copy.import(store.export())
        assertEquals(store.data.plan, copy.data.plan)

        store.removeEntry("m")
        assertTrue(store.data.plan.entries.isEmpty())
        store.clear()
        assertTrue(PreparednessStore(file).data.plan.isEmpty)
    }

    @Test
    fun filesFromVersionOneStillLoad() {
        val d = PreparednessStore.decode("""{"format":"fallback-manual/preparedness","version":1,"supplies":[],"ticked":["us_cash"]}""")
        assertEquals(setOf("us_cash"), d.ticked)
        assertTrue(d.plan.isEmpty)
    }

    @Test
    fun anUnreadableFileIsKeptAside() {
        file.writeText("""{"format":"fallback-manual/preparedness","version":99}""")
        val store = PreparednessStore(file)
        assertNull(store.data.household)
        assertTrue(File(file.path + ".unreadable").exists())
    }

    @Test
    fun everyPlanFieldSectionKindAndStepHasText() {
        val keys = PlanSection.entries.flatMap { it.fields } + EntryKind.entries.flatMap { it.fields }
        assertEquals(keys.toSet(), FIELD_LABELS.keys)
        assertTrue(PlanSection.entries.all { it in SECTION_TITLES })
        assertTrue(EntryKind.entries.all { it in KIND_TITLES && it in KIND_ADD })
        assertEquals(PlanSteps.of(EmergencyPlan()).map { it.id }.toSet(), STEP_LABELS.keys)
    }

    @Test
    fun printedPlanEscapesWhatPeopleTyped() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val plan = EmergencyPlan(
            values = mapOf("address" to "<script>x</script> & \"Co\""),
            entries = listOf(PlanEntry("1", EntryKind.Contact, mapOf("name" to "Ann", "mobile" to "+47 123"))),
        )
        val html = PlanPrint.html(context, plan)
        assertFalse("<script>" in html)
        assertTrue("&lt;script&gt;x&lt;/script&gt; &amp; &quot;Co&quot;" in html)
        assertTrue("+47 123" in html)
        assertTrue("Meeting places" in html) // empty sections still print, to fill in by hand
    }
}
