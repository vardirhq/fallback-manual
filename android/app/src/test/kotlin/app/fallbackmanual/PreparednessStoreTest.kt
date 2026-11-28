package app.fallbackmanual

import app.fallbackmanual.core.Country
import app.fallbackmanual.core.Household
import app.fallbackmanual.core.Preparedness
import app.fallbackmanual.core.Supply
import app.fallbackmanual.core.SupplyCategory
import app.fallbackmanual.ui.CATEGORY_LABELS
import app.fallbackmanual.ui.ITEM_LABELS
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
}
