# Design system

Fallback Manual is read by people who may be frightened, in poor light, on a small phone. The design
has one job: help them find the right thing and read it without effort. It should feel calm and
trustworthy, like a well-made field manual, not like an alarm.

The tokens live in `android/app/src/main/kotlin/app/fallbackmanual/ui/Theme.kt`, the shared
components in `ui/Components.kt`.

## Principles

1. **Calm by default, loud only for emergencies.** One loud thing per screen at most. Red is
   reserved for act-now topics and "call for help". Preparing, browsing and settings are calm.
2. **Type does the hierarchy.** Headings are set apart by size, weight and space, not by capitals,
   rules or color.
3. **Readable is not the same as big.** Body text is 17sp with 26sp line spacing. Readability comes
   from contrast between levels, comfortable line length, generous spacing and plain words. All
   sizes are in sp, so they follow the phone's own text-size setting; every screen must still work
   at Android's largest setting.
4. **Surfaces, not outlines.** Group things on quiet surfaces. No heavy borders.
5. **Say less.** Show status first; put explanations, assumptions and sources one tap away.

## Color

Each color has one meaning. Light and dark values are in `Theme.kt`.

| Token | Meaning |
|---|---|
| `bg`, `surface` | Warm neutral page, white cards. Dark mode uses true black for OLED screens. |
| `ink`, `muted`, `rule` | Text, secondary text (at least 4.5:1 on `bg`), hairlines. |
| `primary` / `onPrimary` | Ordinary main actions ("Step by step", "Save"): near-black. |
| `chipBg` / `chipInk` | Secondary actions, chips, neutral fills. |
| `forest`, `forestBg` | The calm accent: links, preparedness, positive status. |
| `urgent`, `urgentSoft` | Act-now topics: red icon on a soft red tile. |
| `emergency` / `onEmergency` | "Call emergency services first": the one solid red block. |
| `draftBg`, `draftInk` | Drafts, cautions and shortfalls. Not alarming. |
| `orange` / `onOrange` | Step-by-step mode only (progress, step number, "Next"), and the brand mark. |
| `accentText`, `activePill` | The active tab in the bottom bar. |

## Type

One typeface, Barlow, always in sentence case. The share screen's signing fingerprint uses the
system monospace font so its groups line up.

| Style | Size / line | Use |
|---|---|---|
| `headlineLarge` | 28 / 34 bold | Screen title, the home question |
| `displaySmall` | 30 / 36 bold | Article title |
| `headlineMedium` | 24 / 30 bold | Key figures ("30 of 60 L") |
| `headlineSmall` | 20 / 26 semibold | Section headings, article headings |
| `titleMedium` | 17 / 24 semibold | Card titles, row titles, buttons |
| `bodyLarge` | 17 / 26 | Body text |
| `bodyMedium` | 15 / 22 | Secondary text, notes |
| `labelSmall` | 13 / 18 medium | Meta lines, chips |

## Shape and space

- One corner radius: 12dp (`Radius`). Chips and small icon boxes use 8–10dp.
- Spacing scale: 4, 8, 12, 16, 24, 32. Screen gutter 20dp. Sections start with 24dp of space above.
- Touch targets at least 48dp; main buttons 56dp.

## Components

- **Main button** (`BigButton`): `primary` fill, sentence case. One per screen. Step-by-step mode
  passes `orange`.
- **Secondary button** (`OutlineButton`): `chipBg` fill, no outline.
- **Section heading** (`SectionLabel`): `headlineSmall`, no rule; `accent` turns it `urgent` for
  act-now sections.
- **Emergency tile**: `urgentSoft` surface, `urgent` icon, `ink` title.
- **Call block**: the only solid red element.
- **Status card** (Prepare): icon, title, one figure, an optional bar against the official
  recommendation, and one line of explanation. A bar is a real quantity, never a score.
- **Notices** (`Callout`): rare. Prefer a chip or a single line of text.

## Large text

Checked at Android's largest text size (200%, `AppScreensTest.largestTextSize`, screenshots 25–27):

- Home shows the emergency tiles one per row from 150% up, so titles never break inside a word.
- Bottom-bar labels grow only up to 130%, so all five tabs fit; icons and screen titles carry the rest.
- Buttons center wrapped labels.
