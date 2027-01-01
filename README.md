# DailCo

**Your everyday overview – in one Android dashboard.**

[Deutsch](README.de.md) · [Roadmap (German)](ROADMAP.md) · [Changelog](CHANGELOG.md) · [Build guide](BUILDING.md) · [Privacy](PRIVACY.md) · [AI-assisted development](#ai-assisted-development-with-chatgpt)

DailCo is a native Android application that combines frequently used information and personal organisation tools in a single, customisable dashboard. It is designed to make everyday information accessible with minimal interaction, while keeping personal data on the device wherever possible.

**Current development version:** 0.9.5 · **Android:** 8.0 (API 26) or later · **Languages:** English and German

## Screenshots

| Dashboard | Weather | Bitcoin |
| :---: | :---: | :---: |
| <img src="Screenshots/Dashboard.png" width="220" alt="Dashboard"> | <img src="Screenshots/Weather.png" width="220" alt="Weather"> | <img src="Screenshots/Bitcoin.png" width="220" alt="Bitcoin"> |

| Shopping list | Shopping categories | Settings |
| :---: | :---: | :---: |
| <img src="Screenshots/Shoppinglist.png" width="220" alt="Shopping list"> | <img src="Screenshots/Shoppingcategories.png" width="220" alt="Shopping categories"> | <img src="Screenshots/Settings.png" width="220" alt="Settings"> |

### Downlad DailCo-App
[![Download APK](https://img.shields.io/badge/Download-APK-3DDC84?logo=android&logoColor=white)](https://github.com/mirkoschubi32/DailCo/releases)

## Features

| Module | What it offers |
| --- | --- |
| Weather | Current conditions, sunrise and sunset, a 36-hour forecast and a seven-day overview; optional second location; each location can be removed separately. |
| Commute weather | Weather and precipitation information for individually configured departure times and journey durations, with a smiley based on user-selected weather types and minimum temperature. |
| Calendar | Selected Android system calendars and HTTPS iCalendar subscriptions, combined in a single overview. |
| To-do list | Local tasks, completion status, editing, search and undo after deletion. |
| Shopping list | Categories, quantities, priorities, optional marking of new items on creation (enabled by default), sorting, search and adjustable list height. |
| Notes | Local, editable notes with search. |
| Email | Overview of configured IMAP inboxes, explicit read/unread status updates, unread counts where available and plain-text message previews, adjustable scrollable list height. |
| News | User-configured RSS/Atom feeds, a text-only article reader with a permanent browser link, and filters, sorting, adjustable list height and separate CSV/JSON source import/export. |
| Bitcoin | Public market prices and historical chart data in EUR or USD; no trading. |
| Dashboard | Reorder, enable, disable and collapse individual cards; customise the appearance and colours. |
| Backups | Local JSON settings backups, JSON/CSV list import and export, plus optional password-encrypted complete backups. |

## Getting started

1. Open **Settings** and choose the modules you want to use.
2. Add a weather location, commute times and any desired news sources or mail accounts.
3. For local calendars, grant calendar access and select the Android system calendars you want to display. A Google account is not required. Apps such as [Etar](https://f-droid.org/packages/ws.xsoh.etar/) can create an offline system calendar. An app-internal calendar that is not exposed through Android's calendar provider cannot be read by DailCo.
4. Alternatively, add a trusted HTTPS iCalendar subscription to the calendar settings. Subscriptions are read-only; use your installed calendar app to create local appointments.
5. Save your settings and customise the dashboard to suit your needs.

## Privacy by design

DailCo aims to make everyday life easier without unnecessary collection of personal information. No DailCo or Google account, no integrated advertising or analytics and no DailCo server are required. You choose the modules and sources to use.

| When you use | Data sent directly to the respective service |
| --- | --- |
| Weather and place search | Search terms or selected coordinates and forecast parameters (no GPS permission) to Open-Meteo |
| Bitcoin | Public market pair and candle resolution to Kraken |
| Internet calendars | Configured subscription URL, potentially containing a secret token, to its provider |
| News | RSS/Atom URL and the article URL when tapped |
| Email | IMAP login and requests to the configured email service |

Providers also receive IP addresses and other connection metadata. DailCo does not upload tasks, notes, shopping lists or system calendars to its own server. Disable online modules you do not need.

**How your data is protected:** Android isolates app storage. From 0.9.4, DailCo additionally encrypts settings (including lists, notes and private calendar/RSS URLs), IMAP accounts and cached online responses using AES-256-GCM. Android Keystore manages the keys; daily use requires no separate password. Data is readable while in use. Ordinary JSON and CSV exports are unencrypted; the optional encrypted full backup uses a password you choose.

Visit **Settings → About → Privacy** to clear cached online data when troubleshooting stale data, reclaiming storage or removing old content without deleting your settings or lists. Active sources reload afterwards and occupy storage again, subject to the weather cooldown; clearing regularly is unnecessary. The [detailed privacy information](PRIVACY.md) also explains the limits of encryption.

## Data sources

- Weather and place search: [Open-Meteo](https://open-meteo.com/) (weather data licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); data are processed into dashboard forecasts).
- Location data used for geocoding: [GeoNames](https://www.geonames.org/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), via Open-Meteo.
- Bitcoin market information: [Kraken](https://www.kraken.com/) public market data (“Market Data: Kraken”).
- Calendars: Android Calendar Provider and user-configured HTTPS iCalendar URLs.
- News and email: the RSS/Atom and IMAP services selected by the user.

Third-party services have their own terms, privacy policies, availability and usage limits. Open-Meteo's hosted free API is intended for non-commercial use; weather data licensing and hosted API usage conditions are separate. See [Open-Meteo's terms](https://open-meteo.com/en/terms) and [licence information](https://open-meteo.com/en/license).

Weather refresh defaults to **On open / manual**. On opening the app, the saved forecast is reused for up to 45 minutes; manual refresh and re-attempts for the same forecast are separated by at least 15 minutes. Optional automatic weather refresh runs only in the foreground at 30, 60 or 120 minutes. Existing shorter weather intervals migrate to 30 minutes. Weather and commute share forecasts for identical coordinates.

DailCo retains its local 10% safety margin (540 units/minute, 4,500/hour, 9,000/24 hours). Forecasts reserve two units and searches one; HTTP 429/503 trigger a pause. **Settings → Weather and commute** displays local attempted request counts and, if supplied, the last response's X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset, Retry-After and time window. Missing values are identified and no extra network request is made. Local counters and the cooldown survive restart and clearing the online cache; they are not sent to anyone.

Open-Meteo confirmed on 31 December 2026 that the described free, ad-free, non-commercial open-source app generally qualifies for the free API. Their stated limits (600/minute, 5,000/hour, 10,000/day, 300,000/month) also apply to combined usage across installations, in addition to IP-based limiting. Local counters and individual response headers cannot reliably establish or enforce the remaining app-wide allowance. The provider may restrict the entire app if combined usage exceeds its allowance. The Kraken display follows the provider's confirmation for the described project; no raw market-data feed or download is provided.

Project contact: **dailco.project@mail.de**. Do not send credentials or personal backups.

## Development and installation

DailCo is written in Kotlin using Jetpack Compose and Gradle. See [BUILDING.md](BUILDING.md) for Android Studio and command-line instructions, local testing and APK signing considerations.

The project is continuously developed. See the build guide for APK creation and F-Droid considerations. The current version has limitations, including no scheduled background refresh, no full email client, and incomplete support for some advanced iCalendar recurrence rules.

## AI-assisted development with ChatGPT

DailCo is an independent project developed collaboratively with [ChatGPT (OpenAI)](https://chatgpt.com/). The developer provides ideas, requirements, practical feedback and the desired functionality. ChatGPT assists with design, Kotlin/Jetpack Compose implementation, refactoring, debugging, test cases, technical documentation and preparing version updates.

**Workflow:** discuss requirements and alternatives, prepare source changes, build in Android Studio, run unit tests and evaluate functionality on an emulator and real device. Findings inform subsequent versions. The developer remains responsible for reviewing changes and deciding on releases; AI-generated code can contain errors and must be tested.

ChatGPT is a development tool, **not part of the running Android app**. DailCo requires no OpenAI account or API key and does not itself send user data to ChatGPT. No partnership or endorsement by OpenAI is implied. The project licence covers the original project code.

## Feedback

Non-sensitive bug reports and feature requests can be submitted via the repository's Issues area. Please remove personal information, passwords, private calendar links and access tokens from any attached logs or images.

## Licence

DailCo's original project code and project-authored resources and documentation are licensed under the **GNU General Public License, version 3 only** (SPDX: `GPL-3.0-only`). See [LICENSE](LICENSE) for the complete terms. The software is provided without warranty as set out in that licence.

Third-party components, including the Gradle wrapper, and external data are governed by their respective licences and notices; they are not relicensed by this declaration. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the preliminary direct-dependency inventory and release checks. Recheck the actual dependencies, packaged notices, corresponding source availability and provider terms for each release.
