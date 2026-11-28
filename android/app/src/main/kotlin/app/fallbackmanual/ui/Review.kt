package app.fallbackmanual.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.fallbackmanual.BuildConfig
import app.fallbackmanual.R
import app.fallbackmanual.core.Article
import app.fallbackmanual.core.ReviewState

/*
 * Review status (knowledge/README.md, "Review and publication"). Every article ships once it passes
 * the automated checks; whether a qualified expert has approved it is shown, never hidden, and an
 * article is never shown as approved unless this version and language were.
 */

private fun labelRes(state: ReviewState) = when (state) {
    ReviewState.Reviewed -> R.string.review_reviewed
    ReviewState.Outdated -> R.string.review_outdated
    ReviewState.Awaiting -> R.string.review_awaiting
}

/** The full label, e.g. "Awaiting expert review". */
@Composable
fun reviewLabel(state: ReviewState): String = stringResource(labelRes(state))

/** The chip at the top of an article. Tapping it opens the review details. */
@Composable
fun ReviewChip(state: ReviewState, onClick: () -> Unit) {
    val (bg, ink) = when (state) {
        ReviewState.Reviewed -> fm.forestBg to fm.forest
        else -> fm.draftBg to fm.draftInk
    }
    val prefix = if (state == ReviewState.Reviewed) "✓ " else ""
    Text(
        prefix + reviewLabel(state), style = MaterialTheme.typography.labelSmall, color = ink,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.review_details), onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** One sentence on who reviewed what, or that nobody has yet. */
@Composable
fun ReviewDetails(a: Article) {
    val r = a.review
    val text = when (a.reviewState) {
        ReviewState.Reviewed -> stringResource(R.string.review_detail_reviewed, r.reviewer ?: "", r.date ?: "", r.reviewBy ?: "")
        ReviewState.Outdated ->
            r.version.let { reviewed ->
                if (reviewed != null && reviewed != a.version) {
                    stringResource(R.string.review_detail_changed, reviewed, r.reviewer ?: "", r.date ?: "", a.version)
                } else {
                    stringResource(R.string.review_detail_expired, r.reviewer ?: "", r.date ?: "", r.reviewBy ?: "")
                }
            }
        ReviewState.Awaiting -> stringResource(R.string.review_detail_awaiting)
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, color = fm.ink)
}

/** What source-based, automatically checked and expert-reviewed mean. Shown in articles and About. */
@Composable
fun ReviewExplainer() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(R.string.review_explain_sources, R.string.review_explain_checks, R.string.review_explain_expert).forEach {
            Row {
                Text("•", style = MaterialTheme.typography.bodyMedium, color = fm.muted, modifier = Modifier.padding(end = 10.dp))
                Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = fm.ink)
            }
        }
    }
}

/**
 * "Report a problem": a pre-filled GitHub issue in the browser, or an email in the mail app when the
 * build has a report address. The app itself stays offline; it only hands the text to another app.
 */
@Composable
fun ReportProblem(a: Article?) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    OutlineButton(stringResource(R.string.report_problem)) { open = true }
    if (!open) return
    val report = ProblemReport.text(context, a)
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.report_title)) },
        text = { Text(stringResource(if (ProblemReport.email.isBlank()) R.string.report_body_github else R.string.report_body_both)) },
        confirmButton = {
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                TextButton(onClick = {
                    open = false
                    ProblemReport.open(context, ProblemReport.githubIntent(report))
                }) { Text(stringResource(R.string.report_github)) }
                if (ProblemReport.email.isNotBlank()) {
                    TextButton(onClick = {
                        open = false
                        ProblemReport.open(context, ProblemReport.emailIntent(report))
                    }) { Text(stringResource(R.string.report_email)) }
                }
            }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.source_external_cancel)) } },
    )
}

object ProblemReport {
    const val ISSUES = "https://github.com/vardirhq/fallback-manual/issues/new"

    /** Set at build time with -PreportEmail=...; empty hides the email option. */
    val email: String get() = BuildConfig.REPORT_EMAIL

    data class Report(val title: String, val body: String)

    /** The report's title and body, with what a maintainer needs to find the exact text. */
    fun text(context: Context, a: Article?): Report {
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
        val lang = context.resources.configuration.locales[0].language
        val title = if (a != null) "Problem in ${a.code} ${a.title} (version ${a.version})" else "Problem in Fallback Manual"
        val about = if (a != null) {
            "Article: ${a.code} ${a.id}, version ${a.version}, language $lang, review: ${a.reviewState.name.lowercase()}\n"
        } else ""
        val body = context.getString(R.string.report_template) + "\n\n---\n" + about + "App: $version"
        return Report(title, body)
    }

    fun githubIntent(r: Report): Intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse(ISSUES).buildUpon().appendQueryParameter("title", r.title).appendQueryParameter("body", r.body).build(),
    )

    fun emailIntent(r: Report): Intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
        .putExtra(Intent.EXTRA_SUBJECT, r.title)
        .putExtra(Intent.EXTRA_TEXT, r.body)

    fun open(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } // no browser or mail app: nothing happens
    }
}
