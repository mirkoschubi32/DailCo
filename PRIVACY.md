# Datenschutz / Privacy

[Deutsch](#datenschutz--verständlich-erklärt) · [English](#privacy--in-plain-language) · [README](README.md) · [Build guide](BUILDING.md)

**DailCo 0.9.6.** Diese Beschreibung dokumentiert die Implementierung. Bei Releases sind die tatsächliche APK, Anbieterbedingungen und gegebenenfalls erforderliche Herausgeber-/Datenschutzangaben zu prüfen. Keine Sicherheits- oder Rechtszertifizierung.

## Datenschutz – verständlich erklärt

DailCo ist so aufgebaut, dass du möglichst viele Funktionen ohne Registrierung und ohne Weitergabe persönlicher Daten nutzen kannst. Es gibt keinen DailCo-Server, keine integrierten Werbe-, Analyse- oder Absturzmeldedienste und keine Pflicht zur Anmeldung bei Google oder OpenAI. ChatGPT unterstützt die Entwicklung, ist aber nicht in der App eingebunden.

### Beim ersten Start

„Einverstanden und weiter“ speichert deine Entscheidung lokal, bis du die App-Daten löschst oder DailCo deinstallierst. „App schließen“ beendet den Start. Automatische Abrufe beginnen erst nach der Bestätigung. Bei einer Neuinstallation ist unter anderem das Bitcoin-Modul aktiv und kann sofort Kraken kontaktieren. Unter Einstellungen kannst du einzelne Module deaktivieren. Einklappen allein stoppt keine Abrufe. Wetter und Pendlerwetter teilen sich die erste Wetterquelle. Die gemeinsame Bestätigung lässt sich in dieser Version nicht separat zurücksetzen.

### Welche Informationen verlassen mein Smartphone?

DailCo wendet sich direkt an die Anbieter, deren Online-Funktionen du nutzt. Diese erhalten technisch bedingt auch deine IP-Adresse und weitere Verbindungsdaten.

| Funktion | Wohin und was wird übertragen? |
| --- | --- |
| Wetter | Open-Meteo erhält die eingegebenen Ortsnamen bei der Suche, die ausgewählten Koordinaten und benötigte Vorhersageparameter. DailCo greift nicht auf GPS zu. |
| Pendlerwetter | Verwendet dieselbe Wetterabfrage für Standort 1. Fahrtdauer, Abfahrtszeiten und Wetterwünsche werden lokal ausgewertet. |
| Bitcoin | Kraken erhält das öffentliche Handelspaar und die gewünschte Kursauflösung, keine Börsen-Anmeldung. Keine Handelsfunktion. |
| Internetkalender | Der eingetragene Anbieter erhält die abonnierte HTTPS-Adresse, ggf. einschließlich eines Zugriffsschlüssels, um Kalendertermine abzurufen. |
| Nachrichten | Die eingetragenen RSS-/Atom-Anbieter erhalten ihre Feed-Adresse. Beim Antippen eines Artikels wird dessen verlinkte HTTPS-Seite für eine temporäre Textvorschau abgerufen; ohne automatisches Laden von Bildern oder Skripten. Der Originalartikel kann im Browser geöffnet werden. |
| E-Mail | Der gewählte IMAP-Server erhält deine Anmeldung über TLS sowie Anfragen für Posteingang und Textvorschau. Nur auf ausdrücklichen Tastendruck wird der Gelesen-/Ungelesen-Status geändert. |
| Android-Systemkalender, Aufgaben, Einkauf und Notizen | Werden von DailCo lokal verarbeitet; kein Upload an einen DailCo-Server. Andere installierte Kalender- oder Cloud-Apps können eigene Synchronisationsfunktionen besitzen. |

DailCo zeigt externe Inhalte an; für diese Anbieter gelten ihre eigenen Bedingungen. Externe Browserlinks unterliegen dem Verhalten des Browsers und der Zielseite. DailCo verwendet HTTPS ohne automatische Weiterleitung auf HTTP; IMAP erfordert TLS mit Prüfung der Serveridentität. Es gibt keine geplanten regelmäßigen Hintergrundabfragen. Ein bereits begonnener Abruf kann nach Verlassen der App noch kurz weiterlaufen.

### Wie schützt die App meine Daten?

1. Android schützt den privaten App-Speicher vor gewöhnlichen anderen Apps.
2. DailCo verschlüsselt zusätzlich Einstellungen, Aufgaben, Einkaufslisten, Notizen, private Kalender- und RSS-Adressen sowie gespeicherte Online-Antworten mit **AES-256-GCM**. Dieser Standard schützt auch vor unbemerkten Veränderungen des verschlüsselten Inhalts. Die bereits verschlüsselten IMAP-Konten bleiben in einem separaten Speicher. Android Keystore verwaltet die jeweiligen Schlüssel; sie werden nicht in Sicherungen exportiert. Bei der täglichen Nutzung ist kein zusätzliches Passwort erforderlich.
3. Für Gerätewechsel und Sicherungen gibt es die optionale passwortverschlüsselte Komplettsicherung. Sie verwendet einen aus deinem Passwort abgeleiteten Schlüssel und AES-256-GCM. Bewahre das Passwort sicher und getrennt auf.

Beim Update aus 0.9.3 werden die bisher lesbar im App-Speicher abgelegten Einstellungen in einen verschlüsselten Datensatz migriert. Der alte temporäre Online-Cache wird gelöscht, anschließend neu geladen. Das ist keine Garantie für physische Überschreibung alter Flash-Speicherblöcke. Bei einem Speicher- bzw. Schlüsselfehler wird die vorhandene Konfiguration nicht durch Standardeinstellungen ersetzt. Vor einem Update empfiehlt sich deshalb eine verschlüsselte vollständige Sicherung. Ein Downgrade auf ältere App-Versionen nach der Migration kann nicht auf das neue Speicherformat zugreifen.

Verschlüsselung ist kein Schutz vor jeder denkbaren Kompromittierung. Während du die App nutzt, werden benötigte Daten im Arbeitsspeicher entschlüsselt. Ein kompromittiertes oder gerootetes Gerät, ein entsperrtes Smartphone, Screenshots oder separat exportierte Dateien können weiterhin ein Risiko darstellen.

### Sicherungen und eigene Kontrolle

| Sicherungsart | Inhalt |
| --- | --- |
| Normale Einstellungen (JSON) | Einstellungen, Listen, Notizen, Orts- und Quelleninformationen. Ohne IMAP-Zugänge oder private iCal-Adressen; kann private RSS-URLs enthalten. Nicht passwortverschlüsselt. |
| Separate Listen und Nachrichtenquellen (CSV/JSON) | Gewählte Liste bzw. Quellen mit Namen, URLs und Filtern. Nicht passwortverschlüsselt. RSS-Adressen können Zugriffsschlüssel enthalten. |
| Verschlüsselte Komplettsicherung (.dailco) | Einstellungen, private Kalender- und RSS-Adressen, Listen, Notizen und IMAP-Konten samt Zugangsdaten. Passwort erforderlich (mindestens 12 Zeichen). Keine abgerufenen E-Mails, Systemkalendertermine oder Online-Caches. |

Die App weist beim unverschlüsselten Export von Einstellungen oder Nachrichtenquellen auf mögliche vertrauliche Daten hin. Speichere Sicherungsdateien außerhalb des Git-Repositories und teile sie nicht öffentlich. Wenn du einen Cloud-Speicher als Exportziel auswählst, kann dessen Anbieter die Datei unabhängig von DailCo übertragen.

Unter **Einstellungen → Über die App → Datenschutz → Zwischenspeicher löschen** kannst du gespeicherte Wetterdaten, Kurse, RSS-Antworten und Internetkalendertermine entfernen. Das hilft bei veralteten oder fehlerhaften Daten, entfernt nicht mehr benötigte Einträge und gibt Speicherplatz frei. Regelmäßiges Löschen ist nicht erforderlich. Einstellungen, Konten, Adressen, persönliche Listen, Notizen und Systemkalender bleiben erhalten. Bis zum Verlassen der Einstellungen pausiert DailCo die betroffenen Abrufe. Danach werden aktive Quellen neu geladen und belegen wieder Speicherplatz; ohne Internet fehlt der Cache bis zum nächsten erfolgreichen Abruf. Entfernte oder deaktivierte Internetkalender, entfernte RSS-Quellen und nicht mehr konfigurierte Wetterstandorte werden aus dem Cache bereinigt; laufende frühere Abrufe werden beim Speichern invalidiert. Die Löschung setzt die Wetter-Abrufstatistik und Abrufpause nicht zurück; Wetterdaten können erst beim nächsten zulässigen Abruf erneut geladen werden.

Du kannst Module abschalten, Quellen entfernen, die Android-Kalenderberechtigung entziehen oder nach geeigneter Datensicherung App-Daten löschen/deinstallieren. Gesonderte Exportdateien und Daten auf den Servern der Anbieter musst du separat verwalten.

### Wetterdienst – Limits und Statistik

Open-Meteo bietet die kostenlose gehostete API unter Bedingungen für nicht kommerzielle Nutzung an. Wetterdaten unter [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) werden in DailCo aufbereitet und mit Quellen-/Lizenzlink dargestellt; Ortsdaten stammen von GeoNames.

| Zeitraum | Anbieterlimit | Lokale Grenze DailCo (90 %) |
| --- | ---: | ---: |
| 60 Sekunden | 600 | 540 |
| 60 Minuten | 5.000 | 4.500 |
| 24 Stunden | 10.000 | 9.000 |

Eine Wetterabfrage mit den derzeit 14 Variableneinträgen reserviert vorsorglich zwei Einheiten. Eine Ortssuche reserviert eine Einheit. Vor dem Netzwerkzugriff wird die Reservierung lokal gespeichert, auch fehlgeschlagene Versuche zählen. Standardmäßig werden Vorhersagen beim Öffnen bis zu 45 Minuten aus dem Cache wiederverwendet; manuelle Abrufe und erneute Abrufversuche für dieselbe Vorhersage sind frühestens nach 15 Minuten möglich. Optionaler automatischer Abruf: 30, 60 oder 120 Minuten bei sichtbarer App. HTTP 429/503 führen zu einer Pause von mindestens 15/5 Minuten, bei längerer gültiger Retry-After-Angabe entsprechend länger. Bei Überschreitung der lokalen Grenze wird nicht abgefragt; vorhandene Cache-Daten können angezeigt werden.

In **Einstellungen → Wetter und Pendeln** siehst du die Zahl versuchter HTTP-Anfragen im gleitenden Minuten-, Stunden- und 24-Stunden-Fenster. Zusätzlich werden die Rate-Limit-Header der letzten Wetter- oder Ortssuchantwort angezeigt, sofern vorhanden: X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset, Retry-After und X-RateLimit-Window. Fehlende Angaben werden nicht geschätzt. Die Anzeige liest ausschließlich lokale Daten und löst keine Anfrage aus. Abfragezeitpunkte, Einheiten, ein SHA-256-Schlüssel der Vorhersage-URL mit letztem Abrufzeitpunkt (für die Abrufpause) und die Antwort-Header-Metadaten liegen im app-privaten Speicher, nicht im verschlüsselten Nutzdaten-Cache; sie werden nicht an Dritte geschickt. Zähler und Abrufpausen bleiben beim Neustart und bei Cache-Löschung erhalten.

Open-Meteo bestätigte am 31.12.2026 die grundsätzliche Eignung des beschriebenen Projekts für die kostenlose nichtkommerzielle API und die anwendungsweite Begrenzung neben IP-basierten Grenzen (auch 300.000 Aufrufe/Monat). Lokale Zähler und eine einzelne Serverantwort garantieren keinen gemeinsamen Restverbrauch aller Installationen. Siehe [Nutzungsbedingungen](https://open-meteo.com/en/terms) und [Preise](https://open-meteo.com/en/pricing).

## Privacy – in plain language

“Agree and continue” stores your choice locally until you clear app data or uninstall DailCo. “Close app” exits. Automatic requests start only after confirmation. The Bitcoin module is enabled on a fresh install and may contact Kraken immediately. Disable individual modules in Settings. Collapsing a tile does not stop requests. Weather and commute share the first weather source. This version has no separate reset for the combined choice.

DailCo is designed to provide useful daily information without unnecessary personal-data collection. No DailCo/Google/OpenAI account is required, no integrated advertising, analytics or crash reporting, and no DailCo relay server. ChatGPT assists development; it is not integrated into the running application.

### What leaves my device?

| Function | Direct recipient and data |
| --- | --- |
| Weather and place search | Open-Meteo receives place search terms, selected coordinates and forecast parameters. No GPS permission. Commute times, duration and preferences are evaluated locally using the same first-location forecast. |
| Bitcoin | Kraken receives the public market pair and candle interval; no exchange login or trading. |
| Internet calendars | The selected HTTPS calendar subscription URL, potentially containing an access token, goes to its provider. |
| RSS/news | Configured feed URLs go to their providers. Tapping an article retrieves its linked HTTPS page for a temporary text-only preview, without automatically loading images or executing scripts. The original article can be opened in an external browser. |
| Email | Configured IMAP login over TLS and inbox/text-preview requests go directly to the configured mail server. Only explicit user action changes read/unread flags. |
| System calendars and local lists | Android calendars, notes, tasks and shopping lists are processed locally; DailCo does not upload them to its own server. Other installed sync apps may operate independently. |

Providers also see IP addresses and other connection data. External sites and browser links are subject to their own practices. HTTPS requests reject HTTP downgrade redirects; IMAP requires TLS with server identity verification. No scheduled periodic background polling; a request already in progress may finish after leaving the foreground.

### How are data protected?

Android isolates the private app storage. DailCo additionally protects settings (including notes, lists and private calendar/RSS addresses), cached online responses and separately stored IMAP accounts using AES-256-GCM. Android Keystore manages the device-bound keys; no additional password is required for daily use. Authenticated encryption helps detect changes to stored encrypted data. Data is readable in memory while needed. Encryption is not a guarantee against a compromised/rooted or unlocked device, screenshots or separately exported files.

On upgrade from 0.9.3, the old settings are migrated into the encrypted envelope, while the disposable legacy online cache is deleted and subsequently refreshed. This is not a guarantee of physical erasure of old flash-storage blocks. If protected configuration cannot be read, the app must not replace it with defaults. Make a separate encrypted full backup before updating; older app versions cannot read the migrated local settings.

Unencrypted ordinary settings JSON includes settings, local lists, notes and source/location information; not IMAP credentials or private iCal addresses, but RSS URLs may contain tokens. Separate list/feed JSON and CSV files are also unencrypted. The app warns before exporting settings or feed lists. The optional encrypted complete backup (.dailco) includes private subscriptions and IMAP credentials and uses AES-256-GCM and PBKDF2-HMAC-SHA256 with 600,000 iterations, random salt/IV and your own password (minimum 12 characters). It does not contain downloaded emails, system-calendar events or online caches. Never share backups publicly; a cloud destination can transfer files independently.

**Settings → About → Privacy → Clear cache** removes saved weather, market, RSS and internet-calendar responses without deleting settings, accounts, lists, notes or Android system calendar events. It helps troubleshoot stale or faulty data, removes unused content and reclaims storage; clearing regularly is unnecessary. Retrieves pause until leaving settings, when active sources reload and occupy storage again; offline data is unavailable until a successful request. Removed or disabled calendar sources, removed RSS sources and weather locations no longer configured are purged; earlier in-flight cache writers are invalidated. This does not reset weather usage statistics or cooldowns; weather data may have to wait for the next eligible retrieval. Users can disable modules, remove sources, revoke Android calendar access and clear app data/uninstall after making appropriate backups. Separately exported files and provider-held data require separate management.

### Weather usage

The free hosted Open-Meteo API is intended for non-commercial use; weather data are [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) and attributed with a licence link. GeoNames supplies location data via Open-Meteo. DailCo implements a local 90% safety margin for rolling 60-second, 60-minute and 24-hour windows: 540, 4,500 and 9,000 units. The current forecast (14 variable entries) reserves two units conservatively; place search reserves one. Attempts are recorded before network access, including failures. By default, opening the app reuses forecasts up to 45 minutes old; manual and repeated forecast attempts are at least 15 minutes apart per forecast. Optional foreground polling: 30, 60 or 120 minutes. HTTP 429/503 trigger at least 15/5 minutes of backoff respectively, or longer if indicated by Retry-After. Requests stop when the local budget is exhausted; cached values may still be shown.

**Settings → Weather and commute** shows attempted HTTP requests in rolling minute, hour and 24-hour windows, plus the last forecast or geocoding response's X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset, Retry-After and X-RateLimit-Window when available. Missing values are not estimated; viewing these values makes no network request. Request timestamps, units, a SHA-256 digest of the forecast URL and its last attempt time (for the cooldown), and response-header metadata are kept in app-private storage outside the encrypted payload cache; they are not sent to third parties. Counters and cooldowns survive restarts and clearing the cache.

On 31 December 2026, Open-Meteo confirmed the described project's general eligibility for the free non-commercial API, and application-wide limiting in addition to IP-based limits (including 300,000 calls/month). Local counters and an individual server response cannot guarantee the combined remaining allowance of all installations. See [terms](https://open-meteo.com/en/terms) and [pricing](https://open-meteo.com/en/pricing).

## Technical details / Technische Angaben

- Android permissions: `INTERNET` and `READ_CALENDAR` (user grant required). No location/GPS, contact or calendar write permission requested in the source manifest. Add-event opens the installed calendar editor. System document picker used for file export/import.
- Manifest: `allowBackup=false`, `usesCleartextTraffic=false`. Android platform/device behavior can vary; exported files are independent of these settings.
- Local protected settings and cache: distinct AndroidKeyStore keys, AES-256-GCM, random IV, purpose-bound authenticated envelope. IMAP accounts use their own existing AES-GCM/Keystore storage. Keys are not included in exported files. Cached online payloads are encrypted; cache lookup identifiers/timestamps and quota times/units are app-private metadata, not encrypted content.
- Local data files and backup schema: settings schema 11; no new export schema or Gradle dependencies. IMAP previews and article-reader text are transient; no persistent archive of mailbox contents.
- Kraken: the described market-data display was confirmed by the provider; “Market Data: Kraken” attribution; no raw feed, API, export or download is offered. No Kraken logo or implied endorsement. [EEA terms](https://www.kraken.com/legal/eea-terms).
- For releases: verify the actual build, migration on Android, source and cache deletion, permissions, dependencies, requests and provider conditions; complete applicable publisher/contact and privacy disclosures.

**Projektkontakt / Project contact:** dailco.project@mail.de. Bitte keine privaten URLs, Zugangsdaten, personenbezogenen Protokolle oder Sicherungen versenden. Do not send private URLs, credentials, personal logs or backups.
