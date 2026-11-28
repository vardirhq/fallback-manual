# Fallback Manual

*Knowledge when everything else fails.*

An open-source, fully offline emergency and survival reference for Android. A curated, reviewed and cited manual first, with an optional compact model ("Nano") that helps people find the right procedure in everyday language. Nano never writes the instructions; it only points to reviewed articles.

**Status:** Phase 1 started. Content pipeline, Layer 0 search, benchmark and a first Android app are working. The app has not yet been run on a real phone. **All articles are unreviewed drafts. Do not rely on them.**

- [Project proposal (Revision 2)](docs/PROPOSAL.md)
- [Article format and content status](knowledge/README.md)
- [Adding or editing articles (for people and AI agents)](AGENTS.md)

<p>
  <img src="docs/screenshots/01-home.png" width="200" alt="Home screen">
  <img src="docs/screenshots/03b-article-cpr.png" width="200" alt="CPR article">
  <img src="docs/screenshots/13-step-mode-beat.png" width="200" alt="Step-by-step mode with beat guide">
  <img src="docs/screenshots/04-search-match.png" width="200" alt="Search result">
  <img src="docs/screenshots/06-home-dark.png" width="200" alt="Home in dark mode">
</p>

## Layout

```text
android/      Android app (Kotlin, Jetpack Compose)
  core/       database access and the Kotlin port of the search (plain JVM, unit-testable)
  app/        the app itself
knowledge/    articles (Markdown + YAML), synonyms, stop words, categories
tools/        build_kb.py: validates articles and compiles build/knowledge.db (+ knowledge-nb.db, ...);
              review_pack.py and apply_review.py: expert review
retrieval/    search.py: Layer 0 search (FTS5 + synonyms + typo fixes + confidence)
evaluation/   benchmark questions and runner
tests/        pytest suite
```

## Quick start

Requires Python 3.11+.

```sh
pip install -r requirements-dev.txt

python -m tools.check                         # run every check; prints PASS or what to fix
python -m tools.new_article --list            # categories and existing articles
python -m tools.build_kb                      # build build/knowledge.db (drafts allowed)
python -m tools.build_kb --release            # release build: every article that passes the checks, with its review state

python -m retrieval.search "someone is shivering and confused"
python -m evaluation.run_benchmark --failures
python -m pytest -q
```

## Expert review

Articles are published once they pass the checks, and every article shows whether a qualified expert has
approved it: *Expert reviewed*, *Review outdated* or *Awaiting expert review*. Expert review is ongoing
quality improvement, not a gate; the policy is in [knowledge/README.md](knowledge/README.md#review-and-publication).
Reviewers don't need git or any tools:

1. Add the reviewer to `knowledge/reviewers.yaml`: name, qualification, areas, and their GitHub
   username if they have one (`github: drexample`). Only the project owner does this.
2. Send them the link to the review site. Every push to `main` publishes the review pack to GitHub
   Pages (`.github/workflows/review-site.yml`), so it always shows the current text. Each article
   and language has its own page. The pages are marked as drafts and ask search engines not to
   index them. To build it locally (it also works offline, from a zip):
   `python -m tools.review_pack` writes `build/review/` (`--only cpr,choking` for just some).
3. The reviewer reads each article, opens its sources, ticks the checklist, and fills in the
   sign-off at the bottom of the page: approve, or changes needed with comments. Then:
   - **With a GitHub account:** they press "Send review on GitHub" and submit the issue that opens.
     `.github/workflows/review-signoff.yml` checks it and opens a pull request that marks the
     article reviewed, with CI running on it. You merge it. If the sign-off can't be applied, or
     asks for changes, the workflow answers on the issue instead. This needs the reviewer's GitHub
     username in `reviewers.yaml` (`github: <username>`), because anyone can open an issue, and
     "Allow GitHub Actions to create and approve pull requests" switched on under Settings >
     Actions > General.
   - **Without one:** they press "Send review by email", which opens their mail program with the
     sign-off filled in, addressed to the repository variable `REVIEW_EMAIL` (Settings > Secrets
     and variables > Actions > Variables; without it the button is hidden, and they can save or
     copy the sign-off instead). Paste the email into a new issue: an issue from the repository's
     owner or an organization member counts as a relay, so the same workflow opens the pull
     request, skipping only the GitHub account check. Or apply it by hand:
     `python -m tools.apply_review <file>`, then `python -m tools.check`, and commit.
4. Either way, a sign-off is refused if the reviewer isn't in `reviewers.yaml`, if the article has
   changed since they read it (each sign-off carries the article's version and a fingerprint of
   its text), or if it doesn't confirm every source.

Editing a reviewed article sets it back to draft but keeps its review block (see AGENTS.md), so the app
shows "Review outdated" until the new version is reviewed.

## Android app

Requires JDK 17+, the Android SDK (platform 36) and Python 3 with PyYAML, because the build compiles `knowledge/` into the database it ships.

```sh
cd android
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :core:test                  # checks the Kotlin search returns exactly what the Python one does
./gradlew :app:testDebugUnitTest      # drives the app on the desktop (Robolectric) and saves docs/screenshots
./gradlew :app:assembleRelease        # every article that passes the checks, each with its review state
./gradlew :app:assembleRelease -PreportEmail=   # without "Report a problem" by email (set in gradle.properties)
```

What the app does today: step-by-step mode (one step at a time in very large text, screen kept on, read-aloud with the phone's offline voice, a beat guide for CPR compressions, with an optional audible click at the same beat), emergency tiles and a "call emergency services first" block for a short, hand-picked list of act-now articles (`emergency: true`), browsing by category, articles with numbered steps, warnings, sources and review status, links between articles that open in a sheet over the current one (e.g. "start CPR" in the carbon monoxide article), natural-language search that says "no match" instead of guessing, saved articles, light and dark themes, offline sharing (below), and English and Norwegian Bokmål: the app's text and the articles follow the phone's language, or the one chosen under Settings, with the English article shown wherever a translation is missing or out of date. Settings also overrides light or dark theme. It has no internet permission.

### Preparedness (optional)

The **Prepare** tab helps a household get ready *before* an emergency. Nothing is entered unless the person chooses to; the manual works the same without it.

- **Household:** adults, children, pets, special needs (regular medicines, a baby, pregnancy or illness, hot climate), free-text diet and medical notes, and heating, cooking and backup power.
- **Supplies:** what is stored, with amount, best-before date and where it is kept. Water is counted in liters; food in "days it would feed one person", because no official source gives food amounts.
- **Assessment:** stored water and food against the national recommendation (Norway: DSB; United States: CDC and FEMA), how many days they last, expired and soon-expiring supplies (expired ones are not counted), and the official checklist for that country, adjusted to the household. Each gap links to the articles that help with it. A "How this is calculated" section states every assumption.
- **Emergency plan:** laid out like Ready.gov's "Make a Plan" form: meeting places, household members, emergency contacts, home, what the household has agreed (alerts, where to shelter, how and where to leave, who helps whom, pets), schools, child care and workplaces, and medical information. A short list shows which of the [household plan](knowledge/articles/preparedness/household-plan.md) article's steps are still empty, and when the plan was last practiced. Phone numbers open the dialer. Once a plan exists, Home shows it under the emergency tiles, with the first meeting place. **Print or save as PDF** uses Android's print system; empty sections print with room to write by hand. The plan works without setting up the household.
- **Your data:** stored in one file in the app's private, no-backup storage. It can be saved to and loaded from a file the person picks, and deleted in one tap.

The guidance lives in `android/core/src/main/kotlin/app/fallbackmanual/core/Preparedness.kt`, with the source of every number next to it. Like the articles, it has not yet been reviewed by an expert, and the app says so.

### Offline sharing

**Share this app** (the share icon on the home screen) passes the app, with the whole manual inside, to a nearby phone without internet:

- **Send:** opens the system share sheet with the app's own APK, so Quick Share / Nearby Share, Bluetooth or any other installed transport can carry it.
- **Send as ZIP:** the same file wrapped in a ZIP, for phones that refuse app files over Bluetooth.
- **Save a copy:** writes the APK to an SD card, USB stick or Downloads through the system file picker.
- An install guide for the receiving phone, and the app's **signing fingerprint** (also under About) so the receiver can check the copy is genuine.

It needs no permissions: an app can always read its own APK, and the receiving app only gets temporary read access to the one file sent. Copies installed from an app store as split APKs can't be passed on intact; the app detects this and says so.

The fingerprint check only means something once releases are signed with one stable key. Debug builds use each developer's own debug key, and release builds are currently unsigned.

Sizes: debug APK 17.5 MB; release APK 7.5 MB containing three CPU architectures (fonts included), roughly 4 MB per architecture if split.

Tested on one real phone (Samsung, Android, dark mode): the app starts, loads the bundled database and shows articles. Not yet tested on a real device: offline sharing between two phones, and older or low-end phones.

## Current benchmark (Layer 0 only)

9 draft articles, 57 questions, threshold 0.6:

| Set | Questions | Top-1 | Top-3 | Correct "no match" | Dangerous answers |
|---|---:|---:|---:|---:|---:|
| dev (tuned on) | 26 | 100% | 100% | 100% | 0 |
| held-out | 31 | 96% | 100% | 100% | 0 |

These numbers flatter the system: the library is tiny and the questions were written by the same author as the articles. They become meaningful once the library grows and outsiders write questions.
