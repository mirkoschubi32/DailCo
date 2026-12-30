# Privacy information / Datenschutzinformationen

[README](README.md) · [Deutsch](README.de.md) · [Build guide](BUILDING.md)

**Technical documentation for the DailCo 0.9.3 development snapshot.** This describes the current implementation; it is not a completed legal privacy notice or a certification of security or compliance. Before public distribution, review the actual release build and complete any required publisher/contact information and applicable disclosures. The project licence is GPL-3.0-only; the 0.9.2 dependency review is documented; repeat release verification and resolve provider terms before publication. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## 1. General design

DailCo does not require a DailCo account or a Google account. The reviewed implementation has no integrated advertising, analytics or crash-reporting service and does not operate a DailCo server to relay user requests. The app combines data from the Android device and services selected or used by the app. External providers have their own practices and terms; local storage does not mean that all modules work offline or that external providers receive no data.

## 2. Android permissions

| Permission | Purpose |
| --- | --- |
| `INTERNET` | Retrieve weather, market data, RSS/Atom feeds, HTTPS iCalendar sources and configured IMAP mail. |
| `READ_CALENDAR` | Read appointments from selected Android system calendars, after the user grants access. |

The current manifest does not request location/GPS, contacts or calendar write permissions. Weather coordinates are based on the manually chosen place. The add-appointment action opens an installed calendar editor; the other app handles actual creation. Android's system document picker is used for user-selected backup files. Android automatic app backup is disabled in the current manifest (`allowBackup=false`).

## 3. Local data and storage

- **Settings and lists:** optional display name, language, theme, modules, selected weather places and coordinates, commute settings (including preferred weather types and temperature), list heights, calendar selections (including calendar account identifiers), feed configuration, refresh settings, tasks, shopping items, and notes are stored in the application's private Android preferences.
- **Private calendar addresses:** configured iCalendar URLs may themselves contain bearer credentials/access tokens. They are stored in app-private settings, not separately encrypted by DailCo's IMAP credential mechanism in version 0.9.3. Treat them as secrets. A provider may revoke or regenerate a compromised link.
- **Cached data:** previously retrieved weather, market, news or internet-calendar data can be retained in app-private preferences for offline display. The iCalendar cache contains the last valid calendar snapshot and may include private event data. It is not separately encrypted by DailCo in this version. Removing or changing an internet-calendar URL clears its corresponding cache when the settings change is saved; disabling a source is not equivalent to deleting all previously stored data.
- **Mail credentials:** configured IMAP account metadata and passwords are stored separately and encrypted using AES-GCM with a key managed by Android Keystore. Messages are displayed in memory; DailCo does not keep a persistent archive of mailbox contents in its other data cache.

App-private storage restricts ordinary access by other apps on standard Android installations; it is not a guarantee against physical compromise, root access, insecure device configuration or a compromised operating system.

## 4. External services and transmitted data

| Service | When used / data sent |
| --- | --- |
| [Open-Meteo](https://open-meteo.com/) ([terms and privacy](https://open-meteo.com/en/terms)) | Place-search query or selected coordinates, forecast parameters and technical connection data. Geocoding uses GeoNames location data (CC BY 4.0) via Open-Meteo. Weather data are attributed to Open-Meteo under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The hosted free API is intended for non-commercial use and is subject to rate limits; provider suitability for public distribution is still to be confirmed. |
| [Kraken](https://www.kraken.com/) | Public Bitcoin market-data requests, including selected currency pair and candle interval, plus technical connection data. No exchange login or transaction functionality. The initial default configuration can request this public data when opened; disable the module if not needed. |
| User-selected iCalendar provider | The configured HTTPS subscription URL, potentially including an access token, and technical connection data. No separate DailCo calendar account is needed. |
| User-selected RSS/Atom websites | The configured feed URL (which may contain private parameters) and technical connection data. Feed filter terms are processed in the app. On tapping an article, the app requests its linked web page (HTTPS, including permitted redirects) and attempts a temporary text-only preview. No page is fetched for the reader until the user taps an article. The remote site receives the URL and connection metadata. Reader content is not persistently cached; scripts and images are not loaded. Access-gated and unsupported pages fall back to the browser. |
| User-selected IMAP mail server | Account login details sent directly over the TLS-protected connection to the configured server, along with IMAP requests for inbox headers and selected text previews. The read/unread flag is changed only when the user explicitly taps the status icon; no messages are moved, deleted or sent. |
| Android Calendar Provider | Read access to selected calendar entries on the device; DailCo does not upload those system-calendar entries to its own server. Independently installed calendar/sync apps may have their own networking behaviour. |

External servers may receive IP addresses and other connection metadata. DailCo's HTTPS requests use an app-identifying User-Agent and reject HTTP downgrade redirects. IMAP connections require TLS and server identity verification; previews do not render remote images or attachments via an embedded browser. Opening the original article or other source in a separate browser is subject to that browser's and destination site's behaviour.

Network-backed modules refresh when relevant, including on opening the app, manual refresh and configured refresh intervals in the foreground. There is no scheduled periodic background refresh in this version; a request already in progress may finish or time out after the app leaves the foreground. Disable modules and remove sources that are not needed. Availability and responses outside DailCo's control depend on providers.

## 5. Backup files and user control

| Backup type | Contents and precautions |
| --- | --- |
| Normal settings JSON | User settings, lists and notes, possibly personal location and calendar-selection metadata and configured RSS URLs; excludes IMAP accounts/passwords and private iCalendar subscription addresses. Not password-encrypted. A normal import preserves existing IMAP credentials and private subscriptions on the same device. |
| Separate JSON / CSV list backups | The selected shopping or task list and, depending on format, relevant list settings. Not password-encrypted; protect exported data. |
| News sources JSON/CSV | Configured RSS/Atom source names, URLs, keywords, exclude filters and article limits. No downloaded articles or unrelated settings. Not password-encrypted; feed URLs may contain private access parameters. |
| Password-encrypted complete backup (`.dailco`) | Includes settings, lists, notes, configured private iCalendar URLs and IMAP account credentials. Uses authenticated AES-256-GCM encryption with a random salt/IV and PBKDF2-HMAC-SHA256 (600,000 iterations). The user must choose a strong backup password (minimum 12 characters). The password is not recoverable by the app. |

External appointment snapshots, system calendar entries, actual emails and Android permissions are not copied as backup data. Export files are written to the location selected by the user through Android's document system. If a cloud provider is selected as the destination, the file can be transferred by that provider independently of DailCo. Never publish personal backup files in a Git repository, including unencrypted JSON/CSV and encrypted backups.

Users can edit or remove configured data in the app, revoke calendar access in Android settings, and clear application data or uninstall the app to remove local application data (subject to normal Android and storage behaviour). Separately exported backup files and data held by external services must be managed separately. Make an appropriate backup before clearing data or uninstalling.

## 6. Before public release

Project contact: **dailco.project@mail.de**. Do not send secrets or personal message contents.

- Recheck permissions, data flows and storage against the actual signed release, including dependency and credential handling review.
- Evaluate protecting sensitive internet-calendar URL and cache storage more strongly; do not describe all app data as encrypted.
- Confirm third-party API usage conditions, attribution (including in-app attribution where required), rate limits and data terms; separate Open-Meteo's data licence from access to its hosted API.
- Finalise the required publisher information, privacy contact and any applicable public-distribution notices. Establish a private channel for reporting security issues; do not post passwords, private URLs/tokens or personal backups in public issue reports.

## Deutsch – Zusammenfassung

DailCo benötigt weder ein DailCo- noch ein Google-Konto. Die geprüfte Implementierung enthält keine Werbe-, Analyse- oder Absturzmeldeintegration und nutzt keinen eigenen Vermittlungsserver für Datenabfragen. Aufgaben, Einkaufsliste, Notizen und Einstellungen werden lokal gespeichert. Die Android-Berechtigungen umfassen Internetzugriff und die lesende Kalenderberechtigung, nicht GPS, Kontakte oder schreibenden Kalenderzugriff.

Aktive Online-Module stellen direkte Abfragen an Open-Meteo (Ortssuche und Wetterkoordinaten), Kraken (öffentliche Bitcoin-Marktdaten), die eingetragenen Internetkalender und RSS-Quellen sowie an die konfigurierten IMAP-Server (Anmeldedaten über TLS). Die Anbieter können dabei IP-Adressen und weitere Verbindungsdaten erhalten; ihre eigenen Bedingungen gelten. Links, einschließlich der optionalen GitHub-Projektlinks, können einen externen Browser öffnen. DailCo führt keine geplanten Hintergrundabrufe durch; ein bereits gestarteter Abruf kann nach Verlassen der App noch kurz weiterlaufen.

Beim Antippen eines Nachrichtenartikels wird seine verlinkte HTTPS-Seite für eine temporäre Textvorschau abgerufen, ohne Bilder, Skripte oder dauerhaften Leser-Cache. Der Originalartikel bleibt im externen Browser zugänglich. Der IMAP-Lesestatus wird ausschließlich bei ausdrücklichem Antippen des Statussymbols auf dem Server geändert; keine Nachrichten werden verschoben, gelöscht oder versendet. Projektkontakt: dailco.project@mail.de.

IMAP-Kontodaten werden getrennt mit AES-GCM und Android Keystore geschützt. Private Kalender-URLs können Zugangstoken enthalten; sie werden in appinternen Einstellungen gespeichert, Kalenderinhalte können im letzten gültigen iCal-Cache lokal verbleiben. Beides ist in 0.9.3 nicht zusätzlich durch DailCo verschlüsselt. Appinterner Speicher ist nicht mit einer vollständigen Verschlüsselung sämtlicher Daten gleichzusetzen. Private Adressen nur vertrauenswürdigen Quellen entnehmen und nicht weitergeben.

Separate JSON-/CSV-Sicherungen der Nachrichtenquellen enthalten Namen, URLs, Suchbegriffe, Ausschlussfilter und Artikelanzahl, keine abgerufenen Artikel. Private URLs schützen. Normale JSON-/CSV-Sicherungen sind nicht passwortverschlüsselt und können persönliche Daten, Ortsdaten, Kalenderzuordnungen und bei Einstellungssicherungen RSS-Adressen enthalten. Sie enthalten keine IMAP-Zugangsdaten oder privaten iCal-Abonnementadressen. Die optionale vollständige `.dailco`-Sicherung enthält auch diese Zugangsdaten und verwendet AES-256-GCM sowie PBKDF2-HMAC-SHA256. Das Sicherungspasswort muss getrennt und sicher verwahrt werden; die App kann es nicht wiederherstellen. E-Mail-Inhalte, externe Kalendertermine und Android-Berechtigungen werden nicht als Sicherungsdaten exportiert. Bei Auswahl eines Cloud-Speicherziels kann der betreffende Anbieter Sicherungsdateien unabhängig von DailCo übertragen.

App-Einstellungen, Quellen und lokale Daten lassen sich in der App bearbeiten bzw. entfernen; Kalenderzugriff kann in Android entzogen werden. App-Daten löschen oder deinstallieren kann lokale Daten entfernen. Separat exportierte Dateien und Daten auf den Servern der Anbieter müssen unabhängig davon verwaltet werden. Vor Löschung oder Gerätewechsel eine geeignete Sicherung anlegen.

Diese Datei ist eine technische Datenschutzdokumentation des Entwicklungsstands 0.9.3, keine abschließend geprüfte Datenschutzerklärung. Vor öffentlicher Verteilung sind unter anderem die Prüfung der tatsächlichen Release-Version, die Anbieterbedingungen, gegebenenfalls erforderliche Herausgeber-/Kontaktangaben und die stärkere Absicherung privater Kalenderdaten zu klären.
