# DailCo

**Your everyday overview – in one Android dashboard.**

[Deutsch](README.de.md) · [Changelog](CHANGELOG.md) · [Build guide](BUILDING.md) · [Privacy](PRIVACY.md)

DailCo is a native Android application that combines frequently used information and personal organisation tools in a single, customisable dashboard. It is designed to make everyday information accessible with minimal interaction, while keeping personal data on the device wherever possible.

**Current development version:** 0.9.3 · **Android:** 8.0 (API 26) or later · **Languages:** English and German

## Features

| Module | What it offers |
| --- | --- |
| Weather | Current conditions, sunrise and sunset, a 36-hour forecast and a seven-day overview; optional second location. |
| Commute weather | Weather and precipitation information for individually configured departure times and journey durations, with a smiley based on user-selected weather types and minimum temperature. |
| Calendar | Selected Android system calendars and HTTPS iCalendar subscriptions, combined in a single overview. |
| To-do list | Local tasks, completion status, editing, search and undo after deletion. |
| Shopping list | Categories, quantities, priorities, sorting, search and adjustable list height. |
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

DailCo does not require a DailCo account or a Google account. The current implementation does not include advertising or analytics integrations. Tasks, notes, settings and supported cached data are stored on the device. Network requests are made directly to the configured providers, without a DailCo intermediary server.

External services receive the data necessary for their requests. For example, weather requests include the selected coordinates, and mail requests authenticate directly with the configured server. Private calendar links may contain access tokens. See the [technical privacy information](PRIVACY.md) for storage details, backup contents, permissions and limitations.

## Data sources

- Weather and place search: [Open-Meteo](https://open-meteo.com/) (weather data licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); data are processed into dashboard forecasts).
- Location data used for geocoding: [GeoNames](https://www.geonames.org/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), via Open-Meteo.
- Bitcoin market information: [Kraken](https://www.kraken.com/) public market data.
- Calendars: Android Calendar Provider and user-configured HTTPS iCalendar URLs.
- News and email: the RSS/Atom and IMAP services selected by the user.

Third-party services have their own terms, privacy policies, availability and usage limits. Open-Meteo's hosted free API is intended for non-commercial use; weather data licensing and hosted API usage conditions are separate. See [Open-Meteo's terms](https://open-meteo.com/en/terms) and [licence information](https://open-meteo.com/en/license).

Project contact: **dailco.project@mail.de**. Do not send credentials or personal backups.

## Development and installation

DailCo is written in Kotlin using Jetpack Compose and Gradle. See [BUILDING.md](BUILDING.md) for Android Studio and command-line instructions, local testing and APK signing considerations.

The project is in pre-1.0 development. Public APK releases and inclusion in F-Droid are planned, but are not claimed to be available yet. The current version has limitations, including no scheduled background refresh, no full email client, and incomplete support for some advanced iCalendar recurrence rules.

## Feedback and project credits

DailCo is developed as an independent software project. Its concept development, programming, design and technical documentation are supported by ChatGPT (OpenAI).

When the project is publicly available, non-sensitive bug reports and feature requests can be submitted via the repository's Issues area. Please remove personal information, passwords, private calendar links and access tokens from any attached logs or images.

## Licence

DailCo's original project code and project-authored resources and documentation are licensed under the **GNU General Public License, version 3 only** (SPDX: `GPL-3.0-only`). See [LICENSE](LICENSE) for the complete terms. The software is provided without warranty as set out in that licence.

Third-party components, including the Gradle wrapper, and external data are governed by their respective licences and notices; they are not relicensed by this declaration. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the preliminary direct-dependency inventory and release checks. The review of resolved transitives, packaged notices, corresponding source availability and external provider terms is still pending. Repository visibility and public APK distribution are separate decisions.
