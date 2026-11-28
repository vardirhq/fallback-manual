package app.fallbackmanual

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import app.fallbackmanual.core.Article
import app.fallbackmanual.core.Review
import app.fallbackmanual.core.ReviewState
import app.fallbackmanual.ui.ProblemReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProblemReportTest {
    private val article = Article(
        id = "cpr", title = "CPR (adults)", category = "first-aid", categoryTitle = "First aid",
        reviewState = ReviewState.Awaiting, version = 7, highRisk = true, emergency = true, license = "CC-BY-4.0",
        bodyMarkdown = "", sources = emptyList(), review = Review(null, null, null), code = "FA-02", iconPath = null, rhythm = null,
    )

    @Test
    fun githubReportNamesTheExactArticleVersionAndReviewState() {
        val report = ProblemReport.text(ApplicationProvider.getApplicationContext(), article)
        assertEquals("Problem in FA-02 CPR (adults) (version 7)", report.title)
        assertTrue(report.body, "Article: FA-02 cpr, version 7, language en, review: awaiting" in report.body)
        val intent = ProblemReport.githubIntent(report)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        val uri = intent.data!!
        assertTrue(uri.toString().startsWith("https://github.com/vardirhq/fallback-manual/issues/new?"))
        assertEquals(report.title, uri.getQueryParameter("title"))
        assertEquals(report.body, uri.getQueryParameter("body"))
    }

    @Test
    fun emailReportsGoToTheProjectAddress() {
        assertEquals("chris@vardir.no", ProblemReport.email) // android/gradle.properties
        val intent = ProblemReport.emailIntent(ProblemReport.text(ApplicationProvider.getApplicationContext(), article))
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto", intent.data!!.scheme)
        assertEquals(listOf("chris@vardir.no"), intent.getStringArrayExtra(Intent.EXTRA_EMAIL)!!.toList())
        assertEquals("Problem in FA-02 CPR (adults) (version 7)", intent.getStringExtra(Intent.EXTRA_SUBJECT))
    }
}
