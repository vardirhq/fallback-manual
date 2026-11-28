package app.fallbackmanual

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Assert.assertEquals
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasClickAction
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

    /** Waits until a screen has gone: text that only the screen being left shows. */
    private fun waitGone(text: String) = rule.waitUntilDoesNotExist(hasText(text, substring = true), 30_000)

    @Test
    fun homeShowsEmergencyTilesAndCategories() {
        waitFor("Emergency")
        rule.onNodeWithText("Development build · ", substring = true).assertExists() // and how many await review
        shot("01-home")
        // With 11 emergency tiles, some sit below the first screen of the list.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Severe bleeding"))
        rule.onNodeWithText("Severe bleeding").assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Navigation and signaling"))
        shot("02-home-manual")
    }

    @Test
    fun openArticleFromEmergencyTile() {
        waitFor("Emergency")
        rule.onNodeWithText("Hypothermia").performClick()
        waitFor("When to use")
        rule.onNodeWithText("Awaiting expert review").assertExists()
        rule.onNodeWithText("Call emergency services first").assertExists()
        rule.onNodeWithText("FA-04 · First aid").assertExists()
        // Sources are folded away until asked for.
        rule.onNodeWithText("Preventing Hypothermia", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Sources and review").performScrollTo().performClick()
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
        waitFor("Emergency")
        rule.onNodeWithText("CPR (adults)").performClick()
        waitFor("Step by step")
        shot("03b-article-cpr")
        rule.onNodeWithText("Step by step").performClick()
        waitFor("FA-02 · Step 1 of 14")
        rule.onNodeWithText("Make sure it is safe for you to approach.").assertExists()
        rule.onNodeWithText("Keep to the beat").assertDoesNotExist()
        rule.onNodeWithText("Next").performClick()
        waitFor("Step 2 of 14")
        shot("12-step-mode")
        repeat(7) { rule.onNodeWithText("Next").performClick() }
        waitFor("Step 9 of 14")
        rule.onNodeWithText("Keep to the beat").assertExists() // CPR rhythm covers steps 9-13
        rule.onNodeWithText("110 a minute").assertExists()
        // The beat sound is off until switched on, and says so to screen readers.
        rule.onNode(hasText("Beat sound") and hasStateDescription("Off")).assertExists()
        rule.onNodeWithText("Beat sound").performClick()
        rule.onNode(hasText("Beat sound") and hasStateDescription("On")).assertExists()
        shot("13-step-mode-beat")
        rule.onNodeWithText("Back").performClick()
        waitFor("Step 8 of 14")
        rule.onNodeWithText("Keep to the beat").assertDoesNotExist()
        rule.onNodeWithContentDescription("Close step-by-step mode").performClick()
        waitFor("Step by step")
    }

    @Test
    fun tabsSwitchBetweenHomeManualSavedAndShare() {
        waitFor("Emergency")
        rule.onNode(hasText("Manual") and hasClickAction()).performClick() // the tab, not the Home section heading
        // Wait for the list itself: the top bar appears before the categories have loaded.
        waitFor("Fire and warmth")
        rule.onNodeWithText("Offline manual").assertExists()
        shot("14-manual-tab")
        rule.onNodeWithText("Saved").performClick()
        waitFor("Nothing saved yet")
        rule.onNodeWithText("Home").performClick()
        waitFor("Emergency")
    }

    @Test
    fun searchFindsArticle() {
        waitFor("Emergency")
        rule.onNode(hasSetTextAction()).performTextInput("my friend is shivering and confused")
        rule.onNode(hasSetTextAction()).performImeAction()
        waitFor("Best match")
        rule.onNodeWithText("Hypothermia").assertExists()
        shot("04-search-match")
    }

    @Test
    fun searchSaysNoMatchInsteadOfGuessing() {
        waitFor("Emergency")
        rule.onNode(hasSetTextAction()).performTextInput("snake bite")
        rule.onNode(hasSetTextAction()).performImeAction()
        waitFor("No article matches")
        shot("05-search-no-match")
    }

    @Test
    fun saveArticleShowsOnHome() {
        waitFor("Emergency")
        rule.onNodeWithText("Burns and scalds").performClick()
        waitFor("When to use")
        rule.onNodeWithContentDescription("Save article").performClick()
        rule.onNodeWithContentDescription("Remove from saved").assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        waitFor("Emergency")
        // The Saved section sits below the Emergency tiles, which can fill the screen: scroll to it.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Saved"))
        rule.onAllNodesWithText("Saved").assertCountEquals(2) // the section and the tab
    }

    private fun openCarbonMonoxideAndTapCprLink() {
        waitFor("Emergency")
        rule.onNodeWithText("Carbon monoxide poisoning").performClick()
        waitFor("When to use")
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
        waitFor("Nødsituasjon")
        rule.onNodeWithText("Hva skjer?").assertExists()
        rule.onNodeWithText("Hjerte-lunge-redning (voksne)").assertExists()
        shot("15-home-norwegian")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Nedkjøling (hypotermi)"))
        rule.onNodeWithText("Nedkjøling (hypotermi)").performClick()
        waitFor("Trinn for trinn")
        rule.onNodeWithText("Ring nødnummeret først").assertExists()
        rule.onNodeWithText("Når brukes dette").assertExists()
        shot("16-article-norwegian")
        rule.onNodeWithText("Trinn for trinn").performClick()
        // Step-by-step mode finds the steps by position, whatever the heading is called.
        waitFor("Trinn 1 av 8")
        rule.onNodeWithText("Få personen bort fra kulde, vind og væte, helst inn i ly.").assertExists()
        shot("17-step-mode-norwegian")
    }

    @Test
    fun preparednessSetUpAddSupplyAndDeleteEverything() {
        val store = ApplicationProvider.getApplicationContext<FallbackApp>().preparedness
        store.clear()
        waitFor("Emergency")
        rule.onNodeWithText("Prepare").performClick()
        waitFor("Set up household")
        rule.onNodeWithText("Stays on this phone").assertExists()
        shot("19-prepare-intro")
        rule.onNodeWithText("Set up household").performClick()
        waitFor("Your household")
        rule.onNodeWithContentDescription("More: Adults").performClick() // 1 -> 2
        rule.onNodeWithContentDescription("More: Children").performClick()
        rule.onNodeWithText("Norway (DSB)").performScrollTo().performClick()
        rule.onNodeWithText("Save").performScrollTo().performClick()

        // 3 people x about 20 L for a week; nothing stored yet.
        waitFor("0 L of 60 L")
        rule.onNodeWithText("2 adults, 1 child", substring = true).assertExists()
        shot("20-prepare-overview")
        rule.onNodeWithText("Supplies (0)").performScrollTo().performClick()
        rule.onNodeWithText("Add supply").performClick()
        waitFor("What is it?")
        rule.onNode(hasSetTextAction() and hasText("What is it?")).performTextInput("Water bottles")
        rule.onNode(hasSetTextAction() and hasText("Liters")).performTextInput("30")
        rule.onNode(hasSetTextAction() and hasText("Best before", substring = true)).performTextInput("2020-01-01")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        waitGone("What is it?") // the editor has closed: "Water bottles" is also in its own text field
        waitFor("Water bottles")
        rule.onNodeWithText("expired 2020-01-01", substring = true).assertExists()
        rule.onNodeWithText("Water bottles").performClick()
        waitFor("Edit supply")
        rule.onNode(hasSetTextAction() and hasText("2020-01-01")).performTextReplacement("2099-01-01")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        waitGone("Edit supply")
        waitFor("Add supply") // back on the supplies list
        rule.onNodeWithContentDescription("Back").performClick()

        waitFor("30 L of 60 L")
        rule.onNodeWithText("Not enough water stored for the recommended minimum.").assertExists()
        shot("20b-prepare-overview-water")

        rule.onNodeWithText("Checklist").performScrollTo().performClick()
        waitFor("DAB radio")
        rule.onNodeWithText("DAB radio", substring = true).performClick()
        assertEquals(setOf("no_dab_radio"), store.data.ticked)
        shot("21-prepare-checklist")
        rule.onNodeWithContentDescription("Back").performClick()
        waitGone("DAB radio") // the checklist has closed
        waitFor("How these numbers are worked out")
        rule.onNodeWithText("How these numbers are worked out").performScrollTo()
        rule.waitForIdle() // let the scroll settle before tapping
        rule.onNodeWithText("How these numbers are worked out").performClick()
        waitFor("How this works")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Delete all preparedness data"))
        rule.onNodeWithText("Delete all preparedness data").performClick()
        rule.waitUntilExactlyOneExists(hasText("Delete"), 30_000) // the confirmation dialog's button
        rule.onNodeWithText("Delete").performClick()
        rule.waitUntil(30_000) { store.data.household == null }
        rule.onNodeWithContentDescription("Back").performClick()
        waitFor("Set up household")
        assertEquals(null, store.data.household)
    }

    @Test
    fun emergencyPlanAddMeetingPlaceAndContactThenFindItFromHome() {
        val store = ApplicationProvider.getApplicationContext<FallbackApp>().preparedness
        store.clear()
        waitFor("Emergency")
        rule.onNodeWithText("Prepare").performClick()
        waitFor("Set up household")
        rule.onNodeWithText("Emergency plan").performClick() // works without setting up the household
        waitFor("Plan · 0 of 9 steps done")
        shot("22-plan-empty")

        rule.onNodeWithText("Add meeting place").performScrollTo().performClick()
        waitFor("Choose a place that is familiar and easy to find.")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.onNodeWithText("Give it a name").assertExists() // "Where" is required
        rule.onNode(hasSetTextAction() and hasText("Where")).performTextInput("The school gate")
        rule.onNode(hasSetTextAction() and hasText("Instructions")).performTextInput("Wait until everyone is there")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        waitFor("The school gate")

        rule.onNodeWithText("Add emergency contact").performScrollTo().performClick()
        waitFor("Add emergency contact")
        rule.onNode(hasSetTextAction() and hasText("Name")).performTextInput("Neighbor Kari")
        rule.onNode(hasSetTextAction() and hasText("Mobile")).performTextInput("+47 400 00 000")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        waitFor("Neighbor Kari")
        rule.onNodeWithText("+47 400 00 000").assertHasClickAction() // opens the dialer
        rule.onNodeWithText("Plan · 1 of 9 steps done").assertExists()
        shot("23-plan-filled")

        // Back on Home, the plan is one tap away.
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Home").performClick()
        waitFor("Emergency")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Meet at: The school gate"))
        shot("24-home-with-plan")
        rule.onNodeWithText("Meet at: The school gate").performClick()
        waitFor("Neighbor Kari")
        store.clear()
    }

    /** Android's largest text size (200%): every screen must still work, not just look big. */
    @Test
    fun largestTextSize() {
        val store = ApplicationProvider.getApplicationContext<FallbackApp>().preparedness
        store.clear()
        store.setHousehold(app.fallbackmanual.core.Household(app.fallbackmanual.core.Country.NO, adults = 2, children = 1))
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        rule.activityRule.scenario.recreate()
        try {
            waitFor("Emergency")
            shot("25-large-text-home")
            rule.onNodeWithText("CPR (adults)").performClick()
            waitFor("When to use")
            shot("26-large-text-article")
            rule.onNodeWithContentDescription("Back").performClick()
            waitFor("Emergency")
            rule.onNode(hasText("Prepare") and hasClickAction()).performClick()
            waitFor("Drinking water")
            shot("27-large-text-prepare")
        } finally {
            org.robolectric.RuntimeEnvironment.setFontScale(1f)
            store.clear()
        }
    }

    /** Review status: always shown, explained on tap, never presented as expert-approved. */
    @Test
    fun reviewStatusIsShownAndExplainedAndProblemsCanBeReported() {
        waitFor("Emergency")
        rule.onNodeWithText("CPR (adults)").performClick()
        waitFor("When to use")
        rule.onNodeWithText("Expert reviewed").assertDoesNotExist()
        rule.onNodeWithText("Awaiting expert review").assertHasClickAction().performClick()
        // The chip opens the review details at the end of the article.
        rule.onNodeWithText("No independent expert has reviewed it yet.", substring = true).performScrollTo().assertExists()
        rule.onNodeWithText("Automatically checked:", substring = true).assertExists()
        rule.onNodeWithText("Report a problem").performScrollTo()
        shot("28-review-details")
        rule.onNodeWithText("Report a problem").performClick()
        rule.onNodeWithText("Report on GitHub").assertExists()
        rule.onNodeWithText("Send by email").assertExists() // reportEmail in gradle.properties
        shot("29-report-problem")
        rule.onNodeWithText("Cancel").performClick()
    }

    @Config(qualifiers = "+night")
    @Test
    fun darkMode() {
        waitFor("Emergency")
        shot("06-home-dark")
    }

    @Test
    fun settingsSwitchTheTheme() {
        val settings = (ApplicationProvider.getApplicationContext<FallbackApp>()).settings
        waitFor("Emergency")
        rule.onNodeWithContentDescription("Settings").performClick()
        waitFor("Appearance")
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
