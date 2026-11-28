# Knowledge base

**Adding or editing articles? Follow [AGENTS.md](../AGENTS.md) step by step** (it is written for AI agents, but it's the clearest guide for people too). Run `python -m tools.check` when you're done.

Articles live in `articles/<category>/<id>.md`. Each file is Markdown with a YAML front matter block. `tools/build_kb.py` checks every article and compiles them into `build/knowledge.db`, the SQLite file the app ships.

## Status of the current content

**No article here has been reviewed by an expert yet.** Each is written from the official sources it cites and passes the automated checks, but no qualified person has checked it, and its sources have not yet been compared with the originals (`checked: false`). The app says so on every article ("Awaiting expert review").

## Review and publication

Fallback Manual publishes source-based guidance and is open about how far each article has been checked. Expert review is an ongoing way to improve articles, not a condition for publishing them.

- **Publication.** A release build (`--release`) includes every article that passes `tools.check`: the editorial rules, the sourcing rules (two publishers for high-risk articles) and the automated validation. High-risk articles are included on the same terms; this is the project owner's decision, made instead of assessing each high-risk article individually before publication.
- **Three review states**, shown on every article, in its list rows, in step-by-step mode and (as a count) on the home screen:
  - *Expert reviewed*: a qualified reviewer listed in `reviewers.yaml` approved this version, in this language, and the review period (`review_by`) has not ended.
  - *Review outdated*: an earlier version was approved and the article has changed since, or the review period has ended. The app compares `review_by` with the phone's date.
  - *Awaiting expert review*: never reviewed.
- **High risk is separate from review state.** `high_risk` sets the sourcing rules; it says nothing about review.
- **An approval covers one version in one language.** `tools/apply_review` records the version approved (`review.version`). Editing an article sets it back to `status: draft` and raises its version, but keeps the review block, so the app can say which version was approved. A draft is never shown as reviewed.
- **Reporting problems.** Every article and the About screen have "Report a problem": a pre-filled GitHub issue opened in the browser, or an email to the address in `android/gradle.properties` (`reportEmail`). The app itself has no network access.
- **Priorities for review:** high-risk articles and the home screen's emergency topics first.

## Front matter

```yaml
id: hypothermia                 # must match the file name
title: Hypothermia
category: first-aid             # must match the folder name
status: draft                   # draft | reviewed
version: 1                      # bump on every content change
high_risk: true                 # gets a home-screen shortcut and stricter review
license: CC-BY-4.0              # provisional until the content license is decided
situations:                     # how people describe the problem; weighted heavily in search
  - someone is shivering and confused
keywords: [cold, exposure]      # extra search terms
diagrams_needed:                # diagrams still to be drawn
  - where to apply warmth
sources:
  - title: Hypothermia first aid
    publisher: Example Org
    url: null                   # optional
    checked: false              # true once someone has compared the article with this source
review:                         # filled in by tools/apply_review, never by hand
  reviewer: null                # name, as in reviewers.yaml
  date: null                    # YYYY-MM-DD
  review_by: null               # YYYY-MM-DD; after this the app shows "Review outdated"
  # version: 3                  # the version approved; kept after an edit, so the app shows "Review outdated"
```

## Body

The body must contain these sections, in any order:

- `## When to use`
- `## What you need`
- `## Steps` (a numbered list)
- `## Warnings`
- `## Common mistakes`
- `## Get help`

Inside the body, link to another article with `[link text](article:<id>)`, for example `[start CPR](article:cpr)`. The app opens the target in a sheet over the current article. The build fails if a link points to an article that doesn't exist, or anywhere other than another article.

## Codes, icons and rhythm

- `code` (required): a stable reference like `FA-02`. The prefix comes from the category (`categories.yaml`); `python -m tools.new_article` assigns the next free number. Codes are never changed or reused.
- `icon` (optional): a name from `icons.yaml`. Without one, the article uses its category's icon.
- `rhythm` (optional): `{bpm: 110, from_step: 9, to_step: 13}` shows a pulsing beat guide during those steps in step-by-step mode (CPR compressions). The rate must come from the article's sources, like any other number.

## Pictures

Pictures live in `images/`, registered in `images.yaml` with their license, creator and source. Add them only with `python -m tools.add_image`, and place them in an article's `## Steps` as `![description](image:<id>)` on the line under the step they show. AI-generated pictures are not allowed. See [AGENTS.md](../AGENTS.md#adding-a-picture).

## Synonyms

`synonyms.yaml` holds groups of words that mean the same thing to a person in trouble ("shivering", "freezing", "hypothermia"). A query that uses any word in a group also searches for the rest of the group. This is the cheapest way to make search understand everyday language. Add to it whenever the benchmark shows a miss.
