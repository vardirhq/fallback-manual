package app.fallbackmanual

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Assert.assertEquals
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Drives the real app (real database, real search) on the desktop and saves screenshots to
 * docs/screenshots. This is not a substitute for testing on a phone: it cannot check the
 * Android build of the bundled SQLite library.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xhdpi")
class AppScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) = rule.onRoot().captureRoboImage("${System.getProperty("screenshots.dir")}/$name.png")

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text, substring = true), 30_000)

    @Test
    fun homeShowsEmergencyTilesAndCategories() {
        waitFor("EMERGENCY")
        rule.onNodeWithText("DRAFT CONTENT · NOT YET REVIEWED").assertExists()
        shot("01-home")
        // With 11 emergency tiles, some sit below the first screen of the list.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Severe bleeding"))
        rule.onNodeWithText("Severe bleeding").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Navigation and signaling"))
        shot("02-home-manual")
    }

    @Test
    fun openArticleFromEmergencyTile() {
        waitFor("EMERGENCY")
        rule.onNodeWithText("Hypothermia").performClick()
        waitFor("WHEN TO USE")
        rule.onNodeWithText("DRAFT · NOT REVIEWED").assertExists()
        rule.onNodeWithText("Call emergency services first").assertExists()
        rule.onNodeWithText("FA-04 · FIRST AID").assertExists()
        // Sources are folded away until asked for.
        rule.onNodeWithText("Preventing Hypothermia", substring = true).assertDoesNotExist()
        rule.onNodeWithText("SOURCES & REVIEW").performScrollTo().performClick()
        rule.onNodeWithText("Preventing Hypothermia", substring = true).assertExists()
        rule.onNodeWithText("https://www.cdc.gov/winter-weather/prevention/index.html")
            .performScrollTo().assertExists().assertHasClickAction().performClick()
        rule.onNodeWithText("Open external website?").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.onNodeWithText("Open external website?").assertDoesNotExist()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Hypothermia", substring = false))
        shot("03-article")
    }

    @Test
    fun stepByStepModeWalksThroughStepsWithBeatGuide() {
        waitFor("EMERGENCY")
        rule.onNodeWithText("CPR (adults)").performClick()
        waitFor("STEP BY STEP")
        shot("03b-article-cpr")
        rule.onNodeWithText("STEP BY STEP").performClick()
        waitFor("FA-02 · STEP 1 OF 14")
        rule.onNodeWithText("Make sure it is safe for you to approach.").assertExists()
        rule.onNodeWithText("KEEP TO THE BEAT").assertDoesNotExist()
        rule.onNodeWithText("NEXT").performClick()
        waitFor("STEP 2 OF 14")
        shot("12-step-mode")
        repeat(7) { rule.onNodeWithText("NEXT").performClick() }
        waitFor("STEP 9 OF 14")
        rule.onNodeWithText("KEEP TO THE BEAT").assertExists() // CPR rhythm covers steps 9-13
        rule.onNodeWithText("110 a minute").assertExists()
        shot("13-step-mode-beat")
        rule.onNodeWithText("BACK").performClick()
        waitFor("STEP 8 OF 14")
        rule.onNodeWithText("KEEP TO THE BEAT").assertDoesNotExist()
        rule.onNodeWithContentDescription("Close step-by-step mode").performClick()
        waitFor("STEP BY STEP")
    }

    @Test
    fun tabsSwitchBetweenHomeManualSavedAndShare() {
        waitFor("EMERGENCY")
        rule.onNodeWithText("Manual").performClick()
        // Wait for the list itself: the top bar appears before the categories have loaded.
        waitFor("Fire and warmth")
        rule.onNodeWithText("OFFLINE MANUAL").assertExists()
        shot("14-manual-tab")
        rule.onNodeWithText("Saved").performClick()
        waitFor("Nothing saved yet")
        rule.onNodeWithText("Home").performClick()
        waitFor("EMERGENCY")
    }

    @Test
    fun searchFindsArticle() {
        waitFor("EMERGENCY")
        rule.onNode(hasSetTextAction()).performTextInput("my friend is shivering and confused")
        rule.onNode(hasSetTextAction()).performImeAction()
        waitFor("BEST MATCH")
        rule.onNodeWithText("Hypothermia").assertExists()
        shot("04-search-match")
    }

    @Test
    fun searchSaysNoMatchInsteadOfGuessing() {
        waitFor("EMERGENCY")
        rule.onNode(hasSetTextAction()).performTextInput("snake bite")
        rule.onNode(hasSetTextAction()).performImeAction()
        waitFor("No reviewed article matches")
        shot("05-search-no-match")
    }

    @Test
    fun saveArticleShowsOnHome() {
        waitFor("EMERGENCY")
        rule.onNodeWithText("Burns and scalds").performClick()
        waitFor("WHEN TO USE")
        rule.onNodeWithContentDescription("Save article").performClick()
        rule.onNodeWithContentDescription("Remove from saved").assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        waitFor("EMERGENCY")
        // The Saved section sits below the Emergency tiles, which can fill the screen: scroll to it.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("SAVED"))
        rule.onNodeWithText("SAVED").assertExists()
    }

    private fun openCarbonMonoxideAndTapCprLink() {
        waitFor("EMERGENCY")
        rule.onNodeWithText("Carbon monoxide poisoning").performClick()
        waitFor("WHEN TO USE")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("start CPR", substring = true))
        rule.onNodeWithText("start CPR", substring = true).performFirstLinkClick()
        waitFor("Push hard and fast")
    }

    @Test
    fun linkOpensArticleInSheetAndClosingReturnsToArticle() {
        openCarbonMonoxideAndTapCprLink()
        rule.onNodeWithText("Open as full article").assertExists()
        captureScreenRoboImage("${System.getProperty("screenshots.dir")}/08-link-sheet.png")
        rule.onNodeWithContentDescription("Close").performClick()
        rule.waitUntilDoesNotExist(hasText("Push hard and fast", substring = true), 5_000)
        // Still on the carbon monoxide article, at the same place.
        rule.onNodeWithText("start CPR", substring = true).assertExists()
    }

    @Test
    fun linkSheetCanOpenTheFullArticleAndBackReturns() {
        openCarbonMonoxideAndTapCprLink()
        rule.onNodeWithText("Open as full article").performScrollTo().performClick()
        rule.waitUntilDoesNotExist(hasText("Open as full article"), 5_000)
        // The sheet animates away while the full article opens: wait for the title rather than checking at once.
        waitFor("CPR (adults)")
        rule.onNodeWithContentDescription("Back").performClick()
        // Back on the carbon monoxide article, still scrolled to the CPR link rather than the top.
        waitFor("start CPR")
        rule.onNodeWithText("start CPR", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Carbon monoxide poisoning").assertIsNotDisplayed()
    }

    @Config(qualifiers = "+nb")
    @Test
    fun norwegian() {
        // The app's text and the articles both follow the phone's language (knowledge-nb.db).
        waitFor("NØDSITUASJON")
        rule.onNodeWithText("Hva skjer?").assertExists()
        rule.onNodeWithText("Hjerte-lunge-redning (voksne)").assertExists()
        shot("15-home-norwegian")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Nedkjøling (hypotermi)"))
        rule.onNodeWithText("Nedkjøling (hypotermi)").performClick()
        waitFor("TRINN FOR TRINN")
        rule.onNodeWithText("Ring nødnummeret først").assertExists()
        rule.onNodeWithText("NÅR BRUKES DETTE").assertExists()
        shot("16-article-norwegian")
        rule.onNodeWithText("TRINN FOR TRINN").performClick()
        // Step-by-step mode finds the steps by position, whatever the heading is called.
        waitFor("TRINN 1 AV 8")
        rule.onNodeWithText("Få personen bort fra kulde, vind og væte, helst inn i ly.").assertExists()
        shot("17-step-mode-norwegian")
    }

    @Test
    fun preparednessSetUpAddSupplyAndDeleteEverything() {
        val store = ApplicationProvider.getApplicationContext<FallbackApp>().preparedness
        store.clear()
        waitFor("EMERGENCY")
        rule.onNodeWithText("Prepare").performClick()
        waitFor("Set up household".uppercase())
        rule.onNodeWithText("Stays on this phone").assertExists()
        shot("19-prepare-intro")
        rule.onNodeWithText("SET UP HOUSEHOLD").performClick()
        waitFor("Your household")
        rule.onNodeWithContentDescription("More: Adults").performClick() // 1 -> 2
        rule.onNodeWithContentDescription("More: Children").performClick()
        rule.onNodeWithText("Norway (DSB)").performScrollTo().performClick()
        rule.onNodeWithText("SAVE").performScrollTo().performClick()

        // 3 people x about 20 L for a week; nothing stored yet.
        waitFor("0 L of 60 L")
        rule.onNodeWithText("2 adults, 1 child").assertExists()
        shot("20-prepare-overview")
        rule.onNodeWithText("Supplies (0)").performClick()
        rule.onNodeWithText("ADD SUPPLY").performClick()
        waitFor("What is it?")
        rule.onNode(hasSetTextAction() and hasText("What is it?")).performTextInput("Water bottles")
        rule.onNode(hasSetTextAction() and hasText("Liters")).performTextInput("30")
        rule.onNode(hasSetTextAction() and hasText("Best before", substring = true)).performTextInput("2020-01-01")
        rule.onNodeWithText("SAVE").performScrollTo().performClick()
        waitFor("Water bottles")
        rule.onNodeWithText("expired 2020-01-01", substring = true).assertExists()
        rule.onNodeWithText("Water bottles").performClick()
        waitFor("Edit supply")
        rule.onNode(hasSetTextAction() and hasText("2020-01-01")).performTextReplacement("2099-01-01")
        rule.onNodeWithText("SAVE").performScrollTo().performClick()
        waitFor("Water bottles")
        rule.onNodeWithContentDescription("Back").performClick()

        waitFor("30 L of 60 L")
        rule.onNodeWithText("At the recommended amount, this lasts about 3.5 days.").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("DAB radio", substring = true))
        rule.onNodeWithText("DAB radio", substring = true).performClick()
        assertEquals(setOf("no_dab_radio"), store.data.ticked)
        shot("21-prepare-checklist")

        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Delete all preparedness data"))
        rule.onNodeWithText("Delete all preparedness data").performClick()
        rule.onNodeWithText("Delete").performClick()
        waitFor("SET UP HOUSEHOLD")
        assertEquals(null, store.data.household)
    }

    @Test
    fun emergencyPlanAddMeetingPlaceAndContactThenFindItFromHome() {
        val store = ApplicationProvider.getApplicationContext<FallbackApp>().preparedness
        store.clear()
        waitFor("EMERGENCY")
        rule.onNodeWithText("Prepare").performClick()
        waitFor("SET UP HOUSEHOLD")
        rule.onNodeWithText("Emergency plan").performClick() // works without setting up the household
        waitFor("Plan · 0 of 9 steps done")
        shot("22-plan-empty")

        rule.onNodeWithText("Add meeting place").performScrollTo().performClick()
        waitFor("Choose a place that is familiar and easy to find.")
        rule.onNodeWithText("SAVE").performScrollTo().performClick()
        rule.onNodeWithText("Give it a name").assertExists() // "Where" is required
        rule.onNode(hasSetTextAction() and hasText("Where")).performTextInput("The school gate")
        rule.onNode(hasSetTextAction() and hasText("Instructions")).performTextInput("Wait until everyone is there")
        rule.onNodeWithText("SAVE").performScrollTo().performClick()
        waitFor("The school gate")

        rule.onNodeWithText("Add emergency contact").performScrollTo().performClick()
        waitFor("Add emergency contact")
        rule.onNode(hasSetTextAction() and hasText("Name")).performTextInput("Neighbor Kari")
        rule.onNode(hasSetTextAction() and hasText("Mobile")).performTextInput("+47 400 00 000")
        rule.onNodeWithText("SAVE").performScrollTo().performClick()
        waitFor("Neighbor Kari")
        rule.onNodeWithText("+47 400 00 000").assertHasClickAction() // opens the dialer
        rule.onNodeWithText("Plan · 1 of 9 steps done").assertExists()
        shot("23-plan-filled")

        // Back on Home, the plan is one tap away.
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Home").performClick()
        waitFor("Meet at: The school gate")
        shot("24-home-with-plan")
        rule.onNodeWithText("Meet at: The school gate").performClick()
        waitFor("Neighbor Kari")
        store.clear()
    }

    @Config(qualifiers = "+night")
    @Test
    fun darkMode() {
        waitFor("EMERGENCY")
        shot("06-home-dark")
    }

    @Test
    fun settingsSwitchTheTheme() {
        val settings = (ApplicationProvider.getApplicationContext<FallbackApp>()).settings
        waitFor("EMERGENCY")
        rule.onNodeWithContentDescription("Settings").performClick()
        waitFor("APPEARANCE")
        rule.onAllNodesWithText("Same as the phone").assertCountEquals(2) // language and appearance
        rule.onNodeWithText("Norsk bokmål").assertExists()
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        assertEquals(ThemeMode.Dark, settings.theme)
        shot("18-settings-dark")
        rule.onNodeWithText("Light").performClick()
        rule.waitForIdle()
        assertEquals(ThemeMode.Light, settings.theme)
        settings.theme = ThemeMode.System
    }
}
