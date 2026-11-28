package app.fallbackmanual

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import app.fallbackmanual.core.EmergencyPlan
import app.fallbackmanual.core.EntryKind
import app.fallbackmanual.core.PlanSection
import app.fallbackmanual.ui.FIELD_LABELS
import app.fallbackmanual.ui.KIND_TITLES
import app.fallbackmanual.ui.SECTION_TITLES

/**
 * The emergency plan on paper: plain HTML handed to Android's print system, which can also save
 * it as a PDF. Nothing is loaded from the network; the page has no scripts or external files.
 */
object PlanPrint {
    /** Keeps the WebView alive until printing has started; it would otherwise be garbage collected. */
    private var printing: WebView? = null

    fun print(context: Context, plan: EmergencyPlan) {
        val title = context.getString(R.string.plan_title)
        val web = WebView(context)
        web.settings.javaScriptEnabled = false
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val manager = context.getSystemService(PrintManager::class.java) ?: return
                runCatching { manager.print(title, view.createPrintDocumentAdapter(title), PrintAttributes.Builder().build()) }
                printing = null
            }
        }
        printing = web
        web.loadDataWithBaseURL(null, html(context, plan), "text/html", "UTF-8", null)
    }

    /** The plan as a printable HTML page, in the same order as on screen. */
    fun html(context: Context, plan: EmergencyPlan): String {
        fun label(key: String) = esc(context.getString(FIELD_LABELS.getValue(key)))
        val b = StringBuilder()
        b.append("<!doctype html><html><head><meta charset=\"utf-8\"><title>")
            .append(esc(context.getString(R.string.plan_title))).append("</title><style>")
            .append("body{font-family:sans-serif;font-size:11pt;color:#000;margin:0}")
            .append("h1{font-size:18pt;margin:0 0 4pt}h2{font-size:13pt;border-bottom:1.5pt solid #000;margin:14pt 0 4pt}")
            .append(".e{margin:0 0 6pt;page-break-inside:avoid}.t{font-weight:bold}dt{font-size:8.5pt;color:#444;margin-top:2pt}")
            .append("dd{margin:0 0 0 0}.empty{color:#666;border-bottom:1pt dotted #999;height:16pt}")
            .append("</style></head><body>")
        b.append("<h1>").append(esc(context.getString(R.string.plan_title))).append("</h1>")
        b.append("<p>").append(esc(context.getString(R.string.plan_print_note))).append("</p>")

        fun fields(keys: List<String>, values: Map<String, String>, blanks: Boolean) {
            b.append("<dl>")
            keys.forEach { k ->
                val v = values[k]
                if (v != null) b.append("<dt>").append(label(k)).append("</dt><dd>").append(esc(v)).append("</dd>")
                else if (blanks) b.append("<dt>").append(label(k)).append("</dt><dd class=\"empty\"></dd>")
            }
            b.append("</dl>")
        }

        val order = listOf(EntryKind.Meeting, EntryKind.Member, EntryKind.Contact, PlanSection.Household,
            PlanSection.Arrangements, EntryKind.Place, PlanSection.Medical)
        order.forEach { part ->
            when (part) {
                is EntryKind -> {
                    b.append("<h2>").append(esc(context.getString(KIND_TITLES.getValue(part)))).append("</h2>")
                    val entries = plan.entries(part)
                    entries.forEach { e ->
                        b.append("<div class=\"e\"><div class=\"t\">").append(esc(e.title)).append("</div>")
                        fields(part.fields - part.titleField, e.values, blanks = false)
                        b.append("</div>")
                    }
                    // Room to write by hand when nothing is entered yet.
                    if (entries.isEmpty()) fields(part.fields, emptyMap(), blanks = true)
                }
                is PlanSection -> {
                    b.append("<h2>").append(esc(context.getString(SECTION_TITLES.getValue(part)))).append("</h2>")
                    fields(part.fields, plan.values, blanks = true)
                }
            }
        }
        plan.practiced?.let { b.append("<p>").append(esc(context.getString(R.string.plan_practiced_on, it.toString()))).append("</p>") }
        b.append("</body></html>")
        return b.toString()
    }

    private fun esc(s: String): String = buildString {
        s.forEach { c ->
            when (c) {
                '<' -> append("&lt;"); '>' -> append("&gt;"); '&' -> append("&amp;")
                '"' -> append("&quot;"); '\'' -> append("&#39;"); '\n' -> append("<br>")
                else -> append(c)
            }
        }
    }
}
