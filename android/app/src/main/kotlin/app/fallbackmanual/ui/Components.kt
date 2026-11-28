package app.fallbackmanual.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fallbackmanual.R
import app.fallbackmanual.core.ArticleSummary
import app.fallbackmanual.core.Category

/** The one corner radius (docs/DESIGN.md). */
val Radius = RoundedCornerShape(12.dp)

// -- Bars ---------------------------------------------------------------------

/** The top row of a screen: optional back button, a small mono label, and actions. */
@Composable
fun Bar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 8.dp, top = 6.dp).heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(FmIcons.stroke(FmIcons.BACK, 2.2f), contentDescription = stringResource(R.string.back), tint = fm.ink)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title, style = MaterialTheme.typography.bodyMedium, color = fm.muted,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        )
        actions()
    }
}

/** The brand mark (res/drawable/logo_mark.xml): an F whose stem and middle bar form a white plus. */
@Composable
fun LogoMark(size: Int = 30) {
    Image(
        painterResource(R.drawable.logo_mark), contentDescription = null,
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.23f).dp)),
    )
}

enum class Tab(val route: String, @StringRes val label: Int, val icon: String) {
    Home("home", R.string.tab_home, FmIcons.HOME),
    Manual("manual", R.string.tab_manual, FmIcons.BOOK),
    Prepare("prepare", R.string.tab_prepare, FmIcons.CHECKLIST),
    Saved("saved", R.string.tab_saved, FmIcons.BOOKMARK),
    Share("share", R.string.tab_share, FmIcons.SHARE),
}

@Composable
fun BottomNav(current: Tab, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(fm.nav).navigationBarsPadding()) {
        HorizontalDivider(color = fm.rule)
        Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 12.dp)) {
            Tab.entries.forEach { tab ->
                val on = tab == current
                val color = if (on) fm.accentText else fm.muted
                val label = stringResource(tab.label)
                Column(
                    Modifier.weight(1f).fillMaxSize()
                        .clickable(role = Role.Tab, onClickLabel = label) { onSelect(tab) }
                        .semantics { selected = on },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(width = 56.dp, height = 30.dp).clip(RoundedCornerShape(15.dp))
                            .background(if (on) fm.activePill else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) { Icon(FmIcons.stroke(tab.icon), contentDescription = null, tint = color, modifier = Modifier.size(22.dp)) }
                                        // Tab labels grow with the phone's text size only up to 130%, so all five still fit;
                    // the icons and the screen titles carry the rest.
                    val scale = LocalDensity.current.fontScale
                    Text(label, style = MaterialTheme.typography.titleSmall.copy(fontSize = (12f * minOf(scale, 1.3f) / scale).sp, lineHeight = (16f * minOf(scale, 1.3f) / scale).sp),
                        color = color, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

// -- Labels and chips ---------------------------------------------------------

/** A section heading: sentence case, set apart by space rather than rules. [accent] marks act-now sections. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Text(
        text, style = MaterialTheme.typography.headlineSmall, color = if (accent) fm.urgent else fm.ink,
        modifier = modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** Kept for screens that use a plain section heading. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) = SectionLabel(text, modifier)

@Composable
fun Chip(text: String, bg: Color, ink: Color) {
    Text(
        text, style = MaterialTheme.typography.labelSmall, color = ink,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** The home screen's note on review status. Tapping it explains what the statuses mean (About). */
@Composable
fun ReviewStrip(release: Boolean, notReviewed: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val parts = listOfNotNull(
        if (!release) stringResource(R.string.build_development_strip) else null,
        if (notReviewed > 0) pluralStringResource(R.plurals.review_strip, notReviewed, notReviewed) else null,
    )
    Text(
        parts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = fm.draftInk,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(fm.draftBg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

// -- Search -------------------------------------------------------------------

@Composable
fun SearchBox(initial: String = "", onSearch: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val keyboard = LocalSoftwareKeyboardController.current
    val description = stringResource(R.string.search_description)
    val submit = {
        if (text.isNotBlank()) {
            keyboard?.hide()
            onSearch(text.trim())
        }
    }
    BasicTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = fm.ink),
        cursorBrush = SolidColor(fm.accentText),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().height(56.dp).clip(Radius).background(fm.surface)
                    .border(1.dp, fm.muted.copy(alpha = 0.35f), Radius).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(FmIcons.stroke(FmIcons.SEARCH, 2f), contentDescription = null, tint = fm.muted, modifier = Modifier.size(22.dp))
                Box(Modifier.weight(1f).padding(start = 12.dp)) {
                    if (text.isEmpty()) {
                        Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge,
                            color = fm.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                if (text.isNotEmpty()) {
                    IconButton(onClick = { text = "" }) {
                        Icon(FmIcons.stroke(FmIcons.CLOSE), contentDescription = stringResource(R.string.search_clear), tint = fm.muted)
                    }
                }
            }
        },
    )
}

// -- Rows and tiles -----------------------------------------------------------

@Composable
fun IconBox(path: String?, highRisk: Boolean, size: Int = 36) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(if (highRisk) fm.urgentSoft else fm.forestBg),
        contentAlignment = Alignment.Center,
    ) {
        if (path != null) {
            Icon(FmIcons.stroke(path), contentDescription = null, tint = if (highRisk) fm.urgent else fm.forest,
                modifier = Modifier.size((size * 0.56f).dp))
        }
    }
}

@Composable
fun ArticleRow(a: ArticleSummary, supporting: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBox(a.iconPath, a.highRisk)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(a.title, style = MaterialTheme.typography.titleMedium, color = fm.ink)
            val bits = listOfNotNull(a.code, supporting, reviewLabel(a.reviewState))
            Text(bits.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = fm.muted,
                modifier = Modifier.padding(top = 2.dp))
        }
        Icon(FmIcons.stroke(FmIcons.CHEVRON), contentDescription = null, tint = fm.muted, modifier = Modifier.size(20.dp))
    }
    HorizontalDivider(Modifier.padding(start = 70.dp), color = fm.rule)
}

@Composable
fun CategoryRow(c: Category, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBox(c.iconPath, highRisk = false)
        Text(c.title, style = MaterialTheme.typography.titleMedium, color = fm.ink,
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
        val count = pluralStringResource(R.plurals.category_articles, c.articleCount, c.articleCount)
        Text(c.articleCount.toString(), style = MaterialTheme.typography.bodyMedium, color = fm.muted,
            modifier = Modifier.semantics { contentDescription = count })
        Icon(FmIcons.stroke(FmIcons.CHEVRON), contentDescription = null, tint = fm.muted,
            modifier = Modifier.padding(start = 6.dp).size(20.dp))
    }
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = fm.rule)
}

/**
 * A tile for an act-now topic on the home screen: a soft red surface, red icon, dark title. Calm
 * enough that eleven of them don't shout, distinct enough to find at once. The topic on the home screen: icon and title side by side, compact
 * enough that the whole emergency list fits on about one screen, two to a row.
 */
@Composable
fun EmergencyTile(a: ArticleSummary, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 64.dp).clip(Radius).background(fm.urgentSoft)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        a.iconPath?.let { Icon(FmIcons.stroke(it), contentDescription = null, tint = fm.urgent, modifier = Modifier.size(24.dp)) }
        // The short title, in a normal-width font: easier to read at a glance than the condensed
        // heading font. Screen readers get the full title.
        WholeWordsTitle(a.shortTitle ?: a.title, TileTitle, fm.ink, Modifier.padding(start = 10.dp), spoken = a.title)
    }
}

private val TileTitle = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 21.sp)

/**
 * A title that never breaks inside a word: long words (Norwegian compounds such as
 * "Kullosforgiftning") shrink the text just enough to fit on one line. Lines may still break
 * at spaces and after hyphens ("Hjerte-lunge-redning").
 */
@Composable
private fun WholeWordsTitle(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, spoken: String = text) {
    val measurer = rememberTextMeasurer()
    var available by remember { mutableIntStateOf(0) } // width in pixels, known after the first layout
    val fitted = remember(text, style, available) {
        val widest = text.split(" ").flatMap { it.split(Regex("(?<=-)")) }.filter { it.isNotEmpty() }
            .maxOfOrNull { measurer.measure(it, style, softWrap = false).size.width } ?: 0
        if (available == 0 || widest <= available) style
        else (available.toFloat() / widest * 0.98f).let { s ->
            style.copy(fontSize = style.fontSize * s, lineHeight = style.lineHeight * s)
        }
    }
    Box(modifier.fillMaxWidth().onSizeChanged { available = it.width }) {
        // A zero-width space after each hyphen lets the line break there. Screen readers get the plain title.
        Text(text.replace("-", "-\u200B"), style = fitted, color = color,
            modifier = Modifier.clearAndSetSemantics { this.text = AnnotatedString(spoken) })
    }
}

/** The red "call for help" block at the top of emergency articles. */
@Composable
fun CallBlock(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(Radius).background(fm.emergency).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FmIcons.stroke(FmIcons.PHONE), contentDescription = null, tint = fm.onEmergency, modifier = Modifier.size(28.dp))
        Column(Modifier.padding(start = 14.dp)) {
            Text(stringResource(R.string.call_title), style = MaterialTheme.typography.titleLarge,
                color = fm.onEmergency)
            Text(stringResource(R.string.call_body),
                style = MaterialTheme.typography.bodyMedium, color = fm.onEmergency, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** The main action on a screen ("Step by step", "Save"): solid near-black, sentence case. */
@Composable
fun BigButton(
    text: String, modifier: Modifier = Modifier, icon: String? = null, height: Int = 56,
    bg: Color = fm.primary, ink: Color = fm.onPrimary, onClick: () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = height.dp).clip(Radius).background(bg)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(FmIcons.fill(icon), contentDescription = null, tint = ink,
                modifier = Modifier.padding(end = 10.dp).size(20.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = ink, textAlign = TextAlign.Center)
    }
}

/** A secondary action: a quiet filled surface, no outline. */
@Composable
fun OutlineButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(Radius).background(fm.chipBg)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = fm.ink, textAlign = TextAlign.Center) }
}

// -- Notices ------------------------------------------------------------------

enum class CalloutKind { Emergency, Caution, Info }

@Composable
fun Callout(kind: CalloutKind, title: String, body: String? = null, modifier: Modifier = Modifier) {
    val (bg, ink) = when (kind) {
        CalloutKind.Emergency -> fm.emergency to fm.onEmergency
        CalloutKind.Caution -> fm.draftBg to fm.draftInk
        CalloutKind.Info -> fm.forestBg to fm.ink
    }
    Row(modifier.fillMaxWidth().clip(Radius).background(bg).padding(14.dp), verticalAlignment = Alignment.Top) {
        if (kind != CalloutKind.Info) {
            Icon(FmIcons.stroke(FmIcons.WARNING), contentDescription = null, tint = ink,
                modifier = Modifier.padding(end = 12.dp).size(24.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ink)
            if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = ink)
        }
    }
}

@Composable
fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = fm.accentText) }
}

@Composable
fun LoadFailed(error: Throwable) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Callout(CalloutKind.Emergency, stringResource(R.string.load_failed), error.message ?: error.toString())
    }
}
