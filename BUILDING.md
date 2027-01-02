# Building, testing and using DailCo

[README](README.md) · [Deutsch](README.de.md) · [Changelog](CHANGELOG.md) · [Privacy](PRIVACY.md)

This guide applies to DailCo 0.9.6. Build from the project root (the directory containing `settings.gradle.kts` and `gradlew`).

## Requirements

| Component | Version / requirement |
| --- | --- |
| Android | Minimum API 26 (Android 8.0) |
| Android SDK | Compile/target API 36; Build Tools 36.0.0 |
| Gradle | 8.13, via the project's wrapper |
| Android Gradle Plugin | 8.13.2 |
| Kotlin | 2.2.21 |
| JDK for Gradle | 17 recommended; 21 is an alternative used during development |
| Java/Kotlin bytecode target | 17 |
| UI | Jetpack Compose UI/Foundation 1.8.2, Material3 1.3.2 |
| Application ID | `de.dailco.app` |
| Version | `0.9.6`, version code `16` |

Use a compatible Android Studio version or command-line Android SDK tools. Internet access is generally required for the initial Gradle distribution and dependency downloads; the build does not require a DailCo account or an Android Google account. Make sure the Android SDK is installed and available to Gradle via local configuration or environment variables. Do not commit `local.properties`.

## Build in Android Studio

1. Open the repository/project root in Android Studio (**File → Open**).
2. If the Gradle wrapper JAR is absent or needs verification, run `bash prepare.sh` in the project terminal. It retrieves the official Gradle 8.13 wrapper JAR when necessary, verifies the expected SHA-256 checksum, and makes `gradlew` executable.
3. Select JDK 17 (or 21) as the Gradle JVM and install Android SDK Platform 36 and Build Tools 36.0.0.
4. Complete the Gradle sync. For the initial download, allow access to the configured Gradle and Maven repositories.
5. Select an emulator or connected Android device and run the `app` configuration.
6. For a test APK, choose the APK generation option in the **Build** menu (wording may vary with Android Studio version).

## Build from the command line (Linux/macOS)

From the project root:

```bash
bash prepare.sh
./gradlew --version
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The standard debug APK output is `app/build/outputs/apk/debug/app-debug.apk`. The debug APK is intended for development testing. Successful unit tests do not replace device testing or an audit.

Build reference links:

- [Gradle release checksums](https://gradle.org/release-checksums/)
- [Android Gradle Plugin 8.13 release notes](https://developer.android.com/build/releases/agp-8-13-0-release-notes)

## Updating an existing installation

- Export your existing settings before an update. Use the password-encrypted complete backup if you need to transfer IMAP credentials or private iCalendar subscriptions.
- Keep an independently stored copy of the previous APK and backup until the update and restoration have been verified.
- Android requires a compatible signing identity for an update of the same installed application. Do not uninstall a functioning installation merely to work around a signature mismatch; this can erase local app data.
- For GitHub APK releases, maintain a **dedicated release signing key** and a stable signing workflow. Never publish or commit the keystore, passwords, private keys or signing configuration containing secrets. A locally generated debug APK is not a suitable long-term distribution strategy.
- F-Droid may produce and sign its own builds. Use a consistent reproducible-build/signing strategy for distributed releases, to avoid unnecessary reinstallations.
- Settings schema 11 reads older schemas 1–10. Shopping JSON schema 2 accepts schema 1; CSV import accepts both three-column legacy and new four-column files with Quantity/Menge. Old entries have an empty quantity. Importing a new backup into an older app version is not guaranteed to work. Review restored settings and grant any necessary system permissions again.

## Tests

Unit tests are located under `app/src/test/java/de/dailco/app/`:

- `Calendar09Test.kt`: calendar subscription parsing and compatibility tests.
- `CsvBackupTest.kt`: CSV list backup tests.
- `UpdateTest.kt`: settings migrations and other functional checks.
- `Update091Test.kt`: settings migration, news-source backup and commute preference logic.

Run the test directory in Android Studio or `./gradlew testDebugUnitTest` from the command line. The local validation of version 0.9.1 reported all 49 unit tests passing and successful emulator checks. Version 0.9.5 contains 82 test annotations, including new weather refresh, migration, cooldown and response-header tests. Run all tests and device checks before releasing. The JVM encryption tests do not exercise Android Keystore; use a device/emulator for migration and storage checks.

### Device testing checklist for current versions

- [ ] Start without a Google or DailCo account. Check permissions, language, light/dark mode and individual card visibility, order, collapse state and colours.
- [ ] Update with the same signing identity. Check existing settings, tasks, shopping items, notes and mail accounts.
- [ ] Create an offline calendar in a system-provider-compatible app such as Etar; grant access and select it in DailCo. Test appointment creation via the installed calendar app, refresh and calendar preview duration.
- [ ] Add a sample HTTPS iCalendar subscription; test colours, multiple sources, changes and removals, failed requests/offline display and unsupported recurrence handling. Use fictional or authorised test data only.
- [ ] Check current weather, the 36-hour display, seven-day display, two locations, sunrise/sunset and commute weather around hour boundaries, midnight and daylight-saving transitions. Distinguish forecast location from route and note that remaining-day rain is the maximum of available hourly probabilities, not an accumulated daily probability.
- [ ] Mark an item at the bottom of the shopping list or complete a task; verify the disabled/enabled scroll options, adjustable shopping list height, categories, searches and sorting. Delete a task and undo; verify confirmation for other item types where offered.
- [ ] Test notes and list capacity limits, JSON/CSV import and export, malformed input, and that unrelated data remain unchanged when importing a single list.
- [ ] Check personal commute preferences: select any weather types (including rain), vary temperature, verify strict threshold, both smileys, and unknown/offline data.
- [ ] Check news and email list heights and independent scrolling; import/export news sources in CSV and JSON and verify that unrelated settings are preserved. Verify that all-day appointments show a calendar symbol.
- [ ] Check RSS/Atom limits and sorting, Bitcoin chart and provider failures; use test data and reasonable refresh intervals.
- [ ] Verify optional shopping quantities with free-text units, quick edit from the quantity button, legacy backups and new exports; test creating tasks, notes and shopping items after a search returns no matches.
- [ ] Verify weather icons before sunrise and after sunset at both locations and in the 36-hour/commute views. Verify that the source links and Kraken attribution appear with the expanded weather/commute/Bitcoin cards and are hidden on collapsed cards. In weather settings, verify side-by-side search/remove buttons, search results above the divider and provider links below; check at small screen widths in both languages.
- [ ] Test the news reader on compatible public HTTPS articles, blocked/paywalled/JavaScript-only pages and network errors. The browser button must remain available, including while loading and after successful preview.
- [ ] Test IMAP with a dedicated test account. Opening a message must not change its status. Explicitly toggle read/unread and verify in the provider webmail or another mail client, including unread counts; verify no message is moved, deleted or sent. Test provider/certificate errors and offline behaviour.
- [ ] Verify ordinary JSON exports exclude IMAP credentials and private iCalendar URLs; encrypted backup import must fail safely with wrong passwords or modified data. Test restoration with fictional data, keeping a separate backup.
- [ ] Review About text, English/German wording, offline GPL text and actual application version. Repeat on at least one real Android device in addition to the emulator where possible.

## Short usage guide (Deutsch)

### E-Mail-Konten

Unter **Einstellungen → E-Mail** ein IMAP-Konto hinzufügen. Server-Hostname, TLS-Port (üblicherweise 993), Benutzername und Passwort bzw. App-Passwort des Anbieters eintragen. Angaben beim Anbieter prüfen, Verbindung testen und speichern. DailCo nutzt nur IMAP über TLS mit Serveridentitätsprüfung, öffnet den Posteingang für Abruf und Textvorschau lesend; ausschließlich das Statussymbol ändert gelesen/ungelesen auf dem Server. SMTP, OAuth2 und STARTTLS werden in 0.9.5 nicht angeboten. Bei einem Gerätewechsel die Konten neu anlegen oder die verschlüsselte Komplettsicherung verwenden. Ein Konto zu entfernen löscht nicht die Nachrichten auf dem Mailserver.

### Listen und Datensicherung

Im Ordner `examples/` befinden sich JSON- und CSV-Beispiele. Sie können mit einem Texteditor bzw. LibreOffice Calc bearbeitet werden. Vor dem Import eine Sicherung anlegen: Ein Einzelimport ersetzt die ausgewählte Liste, nicht nur einzelne Einträge.

Für CSV in LibreOffice: UTF-8, Semikolon als Feldtrenner, `"` als Texttrenner; Textspalten als Text importieren, automatische Formelerkennung deaktivieren und Kopfzeile beibehalten. Statuswerte Ja/Nein verwenden. CSV als Text-CSV speichern. Die App akzeptiert auch unterstützte andere Trennzeichen und Zeilenenden. CSV speichert keine leeren Kategorien oder A–Z-Sortiereinstellung; JSON ist dafür besser geeignet. Limits: 500 Einkaufsartikel, 50 Kategorien, 200 To-do-Einträge; zusätzlich bis zu 200 Notizen mit je 2.500 Zeichen. Keine persönlichen Exportdateien in das GitHub-Repository übernehmen.

### Kalender

Ein Android-Systemkalender ist auch ohne Google-Konto möglich, beispielsweise mit Etar. Kalenderberechtigung erteilen, unter Einstellungen → Kalender die Quelle auswählen. Internetkalender über HTTPS/iCalendar-Adresse hinzufügen; diese sind schreibgeschützt. Es gibt keinen eingebauten ICS-Datei-Importer und komplexe Wiederholungsregeln sind nicht vollständig unterstützt.

### Grenzen und Veröffentlichung

DailCo ist ein Entwicklungsprojekt vor Version 1.0. Es gibt keine periodische Hintergrundaktualisierung, keine Push-/Morgenbenachrichtigungen und kein Home-Screen-Widget. Die App bietet eine Mailübersicht mit explizitem Lesestatuswechsel, keinen vollständigen Mailclient, und die Pendlerprognose bezieht sich auf einen gewählten Ort, nicht auf den Straßenverlauf. Einige Kalenderregeln und externe Dienste sind noch nicht umfassend getestet.

Die Projektlizenz ist GPL-3.0-only. Bei Releases sind insbesondere die tatsächlich aufgelösten Abhängigkeiten, Lizenztexte und zugehörige Quellcodes, die Nutzungsbedingungen der Datenquellen, abschließende Datenschutz-/Sicherheitsprüfung und Signaturstrategie zu klären. Siehe [Drittanbieterhinweise](THIRD_PARTY_NOTICES.md). Die vorhandenen Build-Hinweise und Tests sind kein Nachweis einer F-Droid-Aufnahme oder einer vollständigen reproduzierbaren Erstellung.


## 0.9.4 upgrade and privacy verification

- Back up using the encrypted full backup outside the repository. Upgrade an existing 0.9.3 test installation using the same signature; verify lists, notes, weather locations, calendar/RSS sources and test IMAP accounts survive. The old online cache is intentionally discarded and active sources reload. When upgrading an earlier 0.9.4 build, older weather/market cache entries are also discarded once to enable location-specific cleanup of weather data. Do not downgrade to older versions after settings are migrated; use a compatible backup to recover data if necessary.
- Check **Settings → About → Privacy** and clear cache while a test source is retrieving. No saved configuration should be lost and no earlier in-flight request may repopulate the cache. Leaving settings restarts active requests; quota counters must not be reset.
- On a debug emulator only, use Android Studio Device Explorer with fictional marker data to inspect the app-private preferences: `settings.xml` should have the encrypted envelope instead of legacy `data`; `public_cache.xml` should contain authenticated encrypted responses, not raw ICS/RSS. Do not share real URLs, secrets, keystore files or user storage.
- Check the Open-Meteo statistics in Settings → Weather and commute (local attempted requests and actual returned headers), including a place search and restart. Remove each location independently, check the remaining forecast and commute behaviour, and verify default/per-item marking of new shopping items. Wait one minute and confirm that old minute-window entries expire. Test high limits and 429/503 responses using fabricated unit-test data or controlled test endpoints, never by deliberately flooding the actual service.
- Verify ordinary JSON exports exclude IMAP credentials and iCal URLs but warn that RSS URLs and personal data may be included. Verify encrypted full backup round-trip, wrong password and tampering behavior.
- Build and verify the actual release APK, review the dependency graph and manifest, and repeat device tests following changes. Do not claim a certified security audit or F-Droid approval.

## 0.9.5 weather verification

- On a fresh install, confirm weather defaults to On open / manual. On upgrade from a 1/5/10/15-minute setting, confirm it becomes 30 minutes; other module intervals must be unchanged. Choose On open / manual for no periodic polling.
- Select a fictional test location. Opening/reopening the app within 45 minutes should reuse the timestamp and not increase the counter. Manually refresh within 15 minutes and verify the same cached timestamp and unchanged attempt count; after the minimum gap check one new attempt. Identical coordinates share the same forecast; different locations are counted separately.
- Verify that restarting the app and clearing the cache cannot bypass the 15-minute minimum forecast-attempt gap. After clearing, no cached forecast is available; request again after the cooldown. Simulate an offline failure rather than flooding a live endpoint.
- Verify all four requested rate-limit headers, optional window, endpoint, HTTP status, and response time; missing headers must appear as not provided, not as zero. Check 429/503 and Retry-After using unit-test data or controlled endpoints; verify the longer local pause and cached fallback. Opening the stats page must not itself contact Open-Meteo.
- Verify DE/EN layouts, source links, and other module refresh behavior. Run all unit tests and build a release APK locally before signing/distribution.
