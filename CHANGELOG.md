# Changelog

[README](README.md) · [Deutsch](README.de.md) · [Build guide](BUILDING.md) · [Roadmap](ROADMAP.md)

This file records the development history of DailCo, consolidated from the original project README. Older entries describe the behaviour of those versions, not necessarily the current interface.

## 0.9.7 (planned)

- Gmail: add “Mit Google anmelden” via OAuth 2.0 with Google account selection, automatic server setup, secure token storage and automatic refresh. No manual app password required for this option. Keep existing manual IMAP sign-in available.

## 0.9.6 (pre-release, version code 16)

- Shopping list: swipe through visible categories independently of the list, including Marked and Uncategorized. Tap a category to jump to its heading. Vertical scrolling highlights the current group. Navigation preserves the search, and marking an item clears it.
- Weather icons: added three-second animations for sunshine, clouds, rain, snow, thunderstorms, stars and fog on expansion and interaction. Rain clouds are grey and other clouds are white. A yellow sun rises and an orange sun sets at the horizon.
- Hourly forecast: the date above the 36-hour strip follows the first visible hour. A vertical line marks midnight. Three static, slanted drops identify precipitation probability.
- Seven-day forecast: select a day in a horizontally scrollable, square-cornered chart with local 14:00 and 02:00 icons, labelled yellow highs and blue lows, shaded curves, precipitation probabilities and daily totals in millimetres. Missing totals display a dash. Swiping to either forecast’s edge keeps the current location.
- Commute: both trips use the animated weather icons. Larger, borderless green and grey faces show whether conditions match preferences. A question mark indicates unavailable or stale data.
- Settings: added compact static weather icons and a matching face legend. Open-Meteo limits retain their translated labels and values without raw HTTP header names.
- First launch: a bilingual welcome dialog explains local processing, external services, possible inaccuracies and GPL-3.0 licensing before automatic requests start. Users can agree to online features or close the app. The decision to proceed is stored locally. Notices remain available under Settings → About.

## 0.9.5

- Weather defaults to on-open/manual refresh: reuse cached data for 45 minutes on opening, at least 15 minutes between manual/repeated attempts for the same forecast, and optional foreground intervals of 30/60/120 minutes. Shorter existing weather intervals migrate to 30 minutes; other module intervals remain unchanged.
- Local forecast attempt cooldown is persisted independently of the online cache. Existing local quotas and HTTP 429/503 backoff remain in effect.
- Open-Meteo local request counters and last-response rate-limit headers are now in Weather settings, showing missing values explicitly, without additional network traffic. Include endpoint, HTTP status, response time and optional time window.
- Updated attribution and documentation following Open-Meteo's 31 December 2026 confirmation of non-commercial eligibility and combined app-wide limits.
- Version code 15; no new dependencies or backup schema changes. Added regression tests.

## 0.9.4

- Local AES-256-GCM protection of settings, lists, notes, calendar/RSS subscription URLs and cached online responses, with keys managed by Android Keystore. Existing settings migrate on startup; legacy disposable plaintext caches are removed.
- Privacy card under About with explanations and cache clearing, preserving configuration and usage counters; cache invalidation when subscriptions are removed or disabled.
- Open-Meteo rolling local quotas at 90% of documented limits (540/4,500/9,000 units), conservative forecast weighting, persistent usage counters, short forecast reuse, and HTTP 429/503 backoff. Application-wide/shared-IP usage remains a provider question.
- Explicit warning on unencrypted settings and RSS exports, consistent Kraken attribution, expanded bilingual privacy and AI-assisted development documentation.
- Simplified local Open-Meteo request counts, independently removable weather locations, default opt-in marking of new shopping items, and project/market links moved to settings. Weather/commute attribution links and the Kraken source label remain in the expanded cards; collapsed cards show only their summary. The weather settings place search and remove buttons side by side, with search results separated from provider links.
- Version code 14; unchanged backup schemas and Gradle dependencies. New quota/envelope and preference regression tests. Verify migration on a real Android install.

## 0.9.3

- Optional shopping quantities shown before the edit icon; tap to edit the quantity. Backups preserve quantities; old CSV/JSON and settings migrate without changing existing titles.
- Create shopping items, tasks and notes directly from an unsuccessful search.
- Night symbols in current, hourly and commute weather using the selected location's sunrise/sunset; sunrise and sunset pictograms.
- Text-only article dialog for compatible HTTPS pages with an always-available original browser link; unsupported or access-gated pages fall back to browser.
- Explicit IMAP read/unread status icon. Reading a preview remains read-only. No sending, moving or deletion.
- Compact collapsed shopping title; project contact and provider attribution links (Open-Meteo, GeoNames).
- Settings schema 11, shopping JSON schema 2, version code 13; no new dependencies. Provider terms review remains open.

## 0.9.2

- Selected GNU GPL version 3 only (GPL-3.0-only) for the original DailCo project.
- Added the full GPL licence to the repository and an offline-readable copy in About, plus links to the licence and the preliminary third-party dependency inventory.
- Added the resolved runtime inventory and offline third-party notices; identified and added the Android Activation EDL/BSD text and original Jakarta Mail licence/notice. The updated APK, remaining attribution and corresponding-source checks and provider terms are part of release verification.
- Version code 12; settings schema 10 unchanged. No functional-module changes. Rerun the 49 unit tests and the device checks before tagging.

## 0.9.1

- Updated About and dashboard information dialogs with GitHub project documentation links.
- Added separate CSV/JSON RSS/Atom source backup and restore, including filters and article limits.
- Simplified commute rows: rain probability label, no separate duration text, divider and personal weather preference smileys for outbound and return journeys. Weather categories can be selected independently; the temperature threshold is strict. Missing/offline data show a question mark rather than a positive or negative rating.
- Added adjustable height and independent scrolling for news and email lists; shortened the email title.
- Replaced all-day text with a calendar symbol.
- Settings schema 10 reads previous schemas 1–9. Added nine unit tests for migration, news-source backup and commute preference logic; run all tests before releasing. Version code 11.

## 0.9.0

- Unified calendar: retired the separate waste-collection card, migrating earlier selected Android calendars into the general calendar without deleting or modifying the underlying calendars.
- Added configurable HTTPS iCalendar subscriptions alongside Android system calendars. Supports up to 20 subscriptions, individual names and colours, offline cache of the last valid snapshot, editing, enabling/disabling and removal. A response is limited to 2 MB. `webcal://` addresses are normalised to HTTPS.
- iCalendar parsing includes all-day events, UTC/local/IANA time zones, event durations, common recurrence rules, exceptions and individual recurrence overrides. Some advanced recurrence rules are incomplete; the app marks incomplete results rather than silently claiming full support.
- Separated private iCalendar configuration from normal JSON exports; it is included in encrypted complete backups. Existing private subscriptions are retained during a normal settings import on the same device.
- Made automatic scrolling when marking shopping items or completing tasks optional (off by default); changing search/sort can still deliberately return to the start.
- Added configurable shopping list height (180–720 dp). Task deletion no longer requires a confirmation dialog and offers a time-limited undo. The existing confirmation behaviour for other lists remains.
- Collapsed dashboard cards now show key information where available, while completely disabled modules stay hidden.
- Extended the horizontal weather forecast to 36 hours, including weekday and time. The current weather view shows remaining-day rain probability and wind on separate lines.
- Added a calendar colour picker and moved the project description into the settings' About section, in both languages.
- Settings schema 9 preserves existing schemas 1–8. New backups may require this or a later app version. Update with the same signing key and make a backup first.
- Local development checks: 40 unit tests were reported passing on the 0.9.0 Android Studio development state. Additional device and provider compatibility testing remains necessary.

## 0.8.0

- Added independently collapsible dashboard cards, persistent collapse states and individually configurable card colours.
- Added separate search fields for tasks, shopping lists and notes; improved list actions and internal scrolling.
- Introduced up to 200 multi-line notes, each with up to 2,500 characters, including editing, search and complete backup support.
- Added optional second weather location, switching between locations, separate hourly/weekly forecast controls and remaining-day precipitation information.
- Added commute icon choices (walking, cycling, scooter, motorcycle); the selection affects appearance, not the forecast calculation.
- Added global newest-first or provider-grouped news ordering, with dates when available.
- Improved Bitcoin chart labels and added selectable points with exact closing values and dates.
- Added the calendar action for opening an installed calendar editor without requesting Calendar Provider write access.
- Added optional password-encrypted `.dailco` complete backup including saved IMAP credentials; AES-256-GCM and PBKDF2-HMAC-SHA256 with 600,000 iterations. Standard JSON and CSV were retained.
- Introduced schema 8 and migration from earlier settings backups.

## 0.7.1

- Added CSV import/export for shopping and to-do lists alongside JSON, suitable for editing in spreadsheet software.
- CSV export uses UTF-8 with BOM, semicolons, quoted text and CRLF line separators. Protects text from unintended spreadsheet formula interpretation; import reverses the application's protection.
- CSV import accepts supported alternate delimiters, English/German headers, reordered columns and different line endings, and validates content and size before replacement.
- Included CSV examples; JSON remains available for preserving list-specific settings and empty categories.

## 0.7.0

- Improved shopping item editing, priority grouping, scrolling and category selection.
- Added up to 50 user-defined shopping categories and optional alphabetical sorting, while retaining up to 500 shopping items and 200 tasks.
- Added independent JSON import/export for shopping and to-do lists, validating files before replacing the selected list.
- Added explanatory information dialogs instead of lengthy descriptions inside dashboard cards.
- Added configurable calendar preview periods of 1, 3, 7, 14 or 30 days.

## 0.6.0

- Added custom HSL colour controls with preview, separate background/card and text colours, and contrast checks.
- Introduced shopping list with independent scrolling and priority marking, initially supporting up to 500 items.
- Added individual commute durations, arrival times, and hourly precipitation checks across the planned journey period. This remains a location forecast, not a route forecast.
- Removed fixed on-screen shortcut navigation, leaving Android system navigation intact.

## 0.5.0

- Added a toggle for the seven-day weather forecast.
- Grouped news by source and added an independently scrollable news area.
- Introduced settings categories and earlier forms of configurable appearance.
- Added on-screen dashboard navigation shortcuts (removed in 0.6.0).

## 0.4.0

- Added per-feed RSS/Atom article limits and keyword/exclusion filtering.
- Extended commute weather to four selectable days.
- Added seven-day weather forecast with daily minimum/maximum temperatures, weather description and precipitation values.
- Shared and cached weather data across weather modules, taking the selected location's time zone into account.

## 0.3.0

- Improved task deletion controls and added time-of-day greetings.
- Added configurable module refresh intervals for active modules while the app is in the foreground.
- Introduced read-only IMAP email overview (up to 10 accounts), unread counts when available, recent messages and text previews.
- Required TLS and server identity verification, and encrypted locally saved mail account credentials via Android Keystore. No mail sending, deletion or OAuth2 support.

## 0.2.0

- Refined waste-collection calendar labels (the separate card was later retired in 0.9.0).
- Added sunrise/sunset and clearer weather timestamps.
- Extended Bitcoin chart periods and historical candles, flagging insufficient history.
- Added the local to-do list, including editing, completion, deletion, module placement and backup support.
