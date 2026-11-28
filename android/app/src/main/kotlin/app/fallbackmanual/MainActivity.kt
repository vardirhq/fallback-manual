package app.fallbackmanual

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import app.fallbackmanual.ui.AboutScreen
import app.fallbackmanual.ui.ArticleScreen
import app.fallbackmanual.ui.BottomNav
import app.fallbackmanual.ui.CategoryScreen
import app.fallbackmanual.ui.ManualScreen
import app.fallbackmanual.ui.StepModeScreen
import app.fallbackmanual.ui.Tab
import app.fallbackmanual.ui.FallbackTheme
import app.fallbackmanual.ui.HomeScreen
import app.fallbackmanual.ui.LocalBookmarks
import app.fallbackmanual.ui.LocalSharing
import app.fallbackmanual.ui.ShareScreen
import app.fallbackmanual.ui.LocalStore
import app.fallbackmanual.ui.SavedScreen
import app.fallbackmanual.ui.SearchScreen
import app.fallbackmanual.ui.LocalSettings
import app.fallbackmanual.ui.LocalPreparedness
import app.fallbackmanual.ui.PrepareScreen
import app.fallbackmanual.ui.HouseholdScreen
import app.fallbackmanual.ui.SuppliesScreen
import app.fallbackmanual.ui.SupplyScreen
import app.fallbackmanual.ui.PlanScreen
import app.fallbackmanual.ui.PrepareChecklistScreen
import app.fallbackmanual.ui.PrepareAboutScreen
import app.fallbackmanual.ui.PlanSectionScreen
import app.fallbackmanual.ui.PlanEntryScreen
import app.fallbackmanual.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    // Android 12 and older have no per-app language, so the reader's choice is applied here.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Settings(newBase).wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FallbackApp
        setContent {
            val dark = when (app.settings.theme) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                ThemeMode.System -> isSystemInDarkTheme()
            }
            // Status and navigation bar icons follow the app's theme, not only the phone's.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            FallbackTheme(dark) {
                CompositionLocalProvider(
                    LocalStore provides app.knowledge,
                    LocalBookmarks provides app.bookmarks,
                    LocalSharing provides app.sharing,
                    LocalSettings provides app.settings,
                    LocalPreparedness provides app.preparedness,
                ) {
                    App()
                }
            }
        }
    }
}

/**
 * Routes: home, manual, prepare, saved, share (the tabs), category/<id>, article/<id>, steps/<id>,
 * search/<query>, about, settings, and the preparedness screens prepare-checklist, prepare-about, household, supplies, supply/<id>,
 * plan, plan-section/<section>, plan-entry/<kind>/<id>. Switching tabs resets the stack to that tab, with Home underneath.
 */
@Composable
fun App() {
    val stack = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>({ it.toList() }, { it.toMutableStateList() }),
    ) { mutableStateListOf("home") }

    // Each back-stack entry keeps its own saved state (scroll position, open sheet), so going
    // back returns the reader to exactly where they were.
    val states = rememberSaveableStateHolder()
    fun entryKey(index: Int) = "$index:${stack[index]}"
    fun pop() {
        states.removeState(entryKey(stack.lastIndex))
        stack.removeAt(stack.lastIndex)
    }

    val go: (String) -> Unit = { stack.add(it) }
    val back: () -> Unit = { if (stack.size > 1) pop() }
    val replace: (String) -> Unit = { states.removeState(entryKey(stack.lastIndex)); stack[stack.lastIndex] = it }
    val home: () -> Unit = { while (stack.size > 1) pop() }
    val selectTab: (Tab) -> Unit = { tab ->
        home()
        if (tab != Tab.Home) go(tab.route)
    }
    val nav: @Composable (Tab) -> Unit = { current -> BottomNav(current, selectTab) }
    BackHandler(enabled = stack.size > 1, onBack = back)

    val route = stack.last()
    val kind = route.substringBefore('/')
    val arg = route.substringAfter('/', "")
    val entry = entryKey(stack.lastIndex)
    key(entry) {
        states.SaveableStateProvider(entry) {
            when (kind) {
                "category" -> CategoryScreen(arg, go, back)
                "article" -> ArticleScreen(arg, go, back)
                "steps" -> StepModeScreen(arg, back)
                "search" -> SearchScreen(arg, go, replace, home, back)
                "manual" -> ManualScreen(go) { nav(Tab.Manual) }
                "prepare" -> PrepareScreen(go) { nav(Tab.Prepare) }
                "household" -> HouseholdScreen(back)
                "supplies" -> SuppliesScreen(go, back)
                "supply" -> SupplyScreen(arg, back)
                "prepare-checklist" -> PrepareChecklistScreen(go, back)
                "prepare-about" -> PrepareAboutScreen(back)
                "plan" -> PlanScreen(go, back)
                "plan-section" -> PlanSectionScreen(arg, back)
                "plan-entry" -> PlanEntryScreen(arg, back)
                "saved" -> SavedScreen(go) { nav(Tab.Saved) }
                "share" -> ShareScreen { nav(Tab.Share) }
                "about" -> AboutScreen(back)
                "settings" -> SettingsScreen(back)
                else -> HomeScreen(go) { nav(Tab.Home) }
            }
        }
    }
}
