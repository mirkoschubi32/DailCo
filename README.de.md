# DailCo

**Der Alltag im Überblick – in einem Android-Dashboard.**

[English](README.md) · [Roadmap](ROADMAP.md) · [Versionshistorie](CHANGELOG.md) · [Build-Anleitung](BUILDING.md) · [Datenschutz](PRIVACY.md) · [KI-gestützte Entwicklung](#ki-gestützte-entwicklung-mit-chatgpt)

DailCo ist eine native Android-Anwendung, die häufig benötigte Informationen und Werkzeuge zur persönlichen Organisation in einem individuell konfigurierbaren Dashboard vereint. Ziel des Projekts ist es, den Alltag mit möglichst wenigen Bedienungsschritten übersichtlich zu gestalten und persönliche Daten nach Möglichkeit auf dem Gerät zu halten.

**Aktuelle Entwicklungsversion:** 0.9.6 · **Android:** ab 8.0 (API 26) · **Sprachen:** Deutsch und Englisch

[APK-Versionen auf GitHub](https://github.com/mirkoschubi32/DailCo/releases)

## Screenshots

| Dashboard | Weather | Bitcoin |
| :---: | :---: | :---: |
| <img src="Screenshots/Dashboard.png" width="220" alt="Dashboard"> | <img src="Screenshots/Weather.png" width="220" alt="Weather"> | <img src="Screenshots/Bitcoin.png" width="220" alt="Bitcoin"> |

| Shopping list | Shopping categories | Settings |
| :---: | :---: | :---: |
| <img src="Screenshots/Shoppinglist.png" width="220" alt="Shopping list"> | <img src="Screenshots/Shoppingcategories.png" width="220" alt="Shopping categories"> | <img src="Screenshots/Settings.png" width="220" alt="Settings"> |

## Funktionsumfang

| Modul | Funktionen |
| --- | --- |
| Wetter | Aktuelles Wetter, Sonnenaufgang und Sonnenuntergang, 36-Stunden-Verlauf und Sieben-Tage-Übersicht; optional zweiter Standort; beide Standorte einzeln löschbar. |
| Pendlerwetter | Wetter und Niederschlagsinformationen für individuell eingestellte Abfahrtszeiten und Fahrtdauern; Smiley nach selbst gewählten Wetterarten und Mindesttemperatur. |
| Kalender | Ausgewählte Android-Systemkalender und HTTPS-iCalendar-Abonnements in einer gemeinsamen Übersicht. |
| To-do-Liste | Lokale Aufgaben, Erledigt-Status, Bearbeiten, Suche und Rückgängig-Funktion beim Löschen. |
| Einkaufsliste | Kategorien, Mengen, Prioritäten, wahlweise direktes Markieren neuer Artikel (standardmäßig aktiviert), Sortierung, Suche und einstellbare Listenhöhe. |
| Notizen | Lokal gespeicherte, bearbeitbare Notizen mit Suche. |
| E-Mail | Übersicht eingerichteter IMAP-Posteingänge, explizite Änderung des Gelesen-/Ungelesen-Status, ungelesene Nachrichten soweit verfügbar und Textvorschau; einstellbare, separat scrollbare Listenhöhe. |
| Nachrichten | Individuelle RSS-/Atom-Quellen mit Textlesemodus und stets verfügbarem Browserlink, Filtern, Sortierung, einstellbarer Listenhöhe und separatem CSV-/JSON-Import und -Export. |
| Bitcoin | Öffentliche Kurs- und Verlaufsdaten in EUR oder USD; keine Handelsfunktion. |
| Dashboard | Kacheln individuell sortieren, aktivieren, deaktivieren und einklappen; Design und Farben anpassen. |
| Datensicherung | Lokale JSON-Einstellungssicherungen, JSON-/CSV-Listenimport und -export sowie optionale passwortverschlüsselte Komplettsicherung. |

## Erste Einrichtung

1. Öffne die **Einstellungen** und wähle die gewünschten Module aus.
2. Lege bei Bedarf Wetterstandorte, Pendlerzeiten, Nachrichtenquellen und E-Mail-Konten fest.
3. Erteile für lokale Kalender die Android-Kalenderberechtigung und wähle die gewünschten Systemkalender aus. Ein Google-Konto ist nicht erforderlich. Mit Apps wie [Etar](https://f-droid.org/packages/ws.xsoh.etar/) lässt sich ein lokaler Android-Systemkalender erstellen. Rein appinterne Kalender, die nicht über den Android-Kalenderanbieter bereitgestellt werden, kann DailCo nicht auslesen.
4. Alternativ lässt sich eine vertrauenswürdige HTTPS-iCalendar-Adresse als Kalenderquelle hinzufügen. Solche Abonnements sind schreibgeschützt. Lokale Termine werden über die installierte Kalender-App angelegt.
5. Speichere die Einstellungen und passe das Dashboard an deine Bedürfnisse an.

## Datenschutz

DailCo soll deinen Alltag erleichtern, ohne unnötig persönliche Daten zu sammeln. Deshalb gibt es kein DailCo- oder Google-Konto, keine integrierte Werbung oder Analyse und keinen DailCo-Server. Du entscheidest, welche Module und Quellen du verwendest.

| Wenn du Folgendes nutzt | Diese Daten werden direkt an den jeweiligen Dienst gesendet |
| --- | --- |
| Wetter und Ortssuche | Ortsname bzw. ausgewählte Koordinaten und Wetterparameter (kein GPS-Zugriff) an Open-Meteo |
| Bitcoin | Öffentliches Handelspaar und gewünschte Kursauflösung an Kraken |
| Internetkalender | Eingetragene Kalenderadresse, ggf. mit Zugriffsschlüssel, an den Kalenderanbieter |
| Nachrichten | RSS-/Atom-Adresse und beim Antippen die Artikeladresse |
| E-Mail | IMAP-Anmeldung und Abfragen an den von dir eingestellten Mailserver |

Die Anbieter erhalten technisch bedingt auch IP-Adresse und Verbindungsdaten. Aufgaben, Notizen, Einkaufslisten und Systemkalender werden von DailCo nicht an einen eigenen Server übertragen. Du kannst unbenötigte Online-Module deaktivieren.

**Wie deine Daten geschützt werden:** Android schottet den App-Speicher ab. Zusätzlich verschlüsselt DailCo ab 0.9.4 Einstellungen (einschließlich Listen, Notizen, privater Kalender- und RSS-Adressen), IMAP-Zugänge und gespeicherte Online-Antworten mit AES-256-GCM. Android Keystore verwaltet die Schlüssel; kein separates Passwort für die tägliche Nutzung. Die Daten sind während der Nutzung lesbar. Normale JSON-/CSV-Dateien sind unverschlüsselt, die optionale verschlüsselte Komplettsicherung verwendet dein eigenes Passwort.

Unter **Einstellungen → Über die App → Datenschutz** findest du die Erläuterungen und kannst den Zwischenspeicher bei veralteten Daten, zur Speicherbereinigung oder zur Entfernung älterer Inhalte löschen, ohne Einstellungen oder Listen zu verlieren. Aktive Quellen werden anschließend neu geladen und belegen wieder Speicherplatz; regelmäßiges Löschen ist nicht erforderlich. Die [ausführlichen Datenschutzinformationen](PRIVACY.md) beschreiben auch die Grenzen der Verschlüsselung.

## Datenquellen

- Wetter und Ortssuche: [Open-Meteo](https://open-meteo.com/) (Wetterdaten unter [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); Darstellung und Auswertung für das Dashboard werden von DailCo aufbereitet).
- Ortsdaten für die Ortssuche: [GeoNames](https://www.geonames.org/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), über Open-Meteo.
- Bitcoin-Kursinformationen: [Kraken](https://www.kraken.com/) – öffentliche Marktdaten („Market Data: Kraken“).
- Kalender: Android-Kalenderanbieter und individuell eingetragene HTTPS-iCalendar-Adressen.
- Nachrichten und E-Mail: die vom Nutzer ausgewählten RSS-/Atom- und IMAP-Dienste.

Für externe Dienste gelten die jeweiligen Nutzungsbedingungen, Datenschutzbestimmungen, Verfügbarkeit und Abfragelimits. Open-Meteos kostenlose gehostete API ist für nichtkommerzielle Nutzung vorgesehen. Die Datenlizenz und die Nutzungsbedingungen des gehosteten Dienstes sind zu unterscheiden. Siehe [Nutzungsbedingungen](https://open-meteo.com/en/terms) und [Lizenzinformationen](https://open-meteo.com/en/license).

Wetter wird standardmäßig **Beim Öffnen / manuell** aktualisiert. Beim Öffnen wird eine gespeicherte Vorhersage bis zu 45 Minuten wiederverwendet; zwischen manuellen Abfragen und erneuten Abrufversuchen derselben Vorhersage liegen mindestens 15 Minuten. Die optionale automatische Aktualisierung läuft nur bei sichtbarer App alle 30, 60 oder 120 Minuten. Bisherige kürzere Wetterintervalle werden auf 30 Minuten angepasst. Wetter und Pendlerwetter teilen sich Vorhersagen für identische Koordinaten.

DailCo behält seinen lokalen Sicherheitsabstand von 10 % (540 Einheiten/Minute, 4.500/Stunde, 9.000/24 Stunden). Wetterabfragen reservieren zwei Einheiten, Ortssuchen eine; HTTP 429/503 führen zu einer Pause. **Einstellungen → Wetter und Pendeln** zeigt die lokal versuchten HTTP-Abfragen sowie – sofern vom Server geliefert – X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset, Retry-After und das Zeitfenster der letzten Antwort. Fehlende Werte werden gekennzeichnet; es werden keine zusätzlichen Anfragen ausgelöst. Zähler und Abrufpausen überstehen Neustart und Cache-Löschung und werden nicht an Dritte übertragen.

Open-Meteo bestätigte am 31.12.2026, dass die beschriebene kostenlose, werbefreie, nichtkommerzielle Open-Source-App grundsätzlich für die kostenlose API geeignet ist. Die genannten Grenzen (600/Minute, 5.000/Stunde, 10.000/Tag, 300.000/Monat) gelten neben IP-basierten Begrenzungen auch für die gemeinsame Nutzung aller Installationen. Lokale Zähler und einzelne Antwort-Header können das verbleibende Gesamtkontingent der App weder zuverlässig ermitteln noch durchsetzen. Der Anbieter kann bei Überschreitung die gesamte App drosseln oder sperren. Die Kraken-Anzeige folgt der vom Anbieter für das beschriebene Projekt bestätigten Nutzung; Rohdaten werden nicht als eigener Feed oder Download weitergegeben.

Projektkontakt: **dailco.project@mail.de**. Bitte keine Zugangsdaten oder persönlichen Sicherungen senden.

## Entwicklung und Installation

DailCo wird mit Kotlin, Jetpack Compose und Gradle entwickelt. Die [Build-Anleitung](BUILDING.md) enthält Hinweise zur Kompilierung in Android Studio und per Kommandozeile, zu Tests und zur APK-Signatur.

Das Projekt wird kontinuierlich weiterentwickelt. Hinweise zur APK-Erstellung und zu F-Droid stehen in der Build-Anleitung. Zu den derzeitigen Grenzen zählen fehlende periodische Hintergrundaktualisierung, kein vollständiger Mailclient und eine unvollständige Unterstützung bestimmter komplexer iCalendar-Wiederholungsregeln.

## KI-gestützte Entwicklung mit ChatGPT

DailCo ist ein unabhängiges Softwareprojekt, das gemeinsam mit [ChatGPT (OpenAI)](https://chatgpt.com/) entwickelt wird. Der Projektentwickler bringt die Ideen, Anforderungen, Praxiserfahrungen und den gewünschten Funktionsumfang ein. ChatGPT unterstützt bei Entwürfen, Kotlin-/Jetpack-Compose-Code, Refactoring, Fehleranalyse, Testfällen, Dokumentation und der Vorbereitung von Versionsupdates.

**So arbeiten wir:** Anforderungen und Lösungsvarianten besprechen, Änderungen im Quellcode vorbereiten, im Android Studio kompilieren, Unit-Tests ausführen und die Funktionen auf Emulator und Smartphone erproben. Rückmeldungen fließen in die nächste Version ein. Der Projektentwickler entscheidet über Änderungen und Freigaben; KI-generierter Code kann Fehler enthalten und muss geprüft werden.

ChatGPT ist ein Werkzeug im Entwicklungsprozess und **kein Bestandteil der laufenden Android-App**. DailCo benötigt weder ein OpenAI-Konto noch einen OpenAI-Schlüssel und sendet selbst keine Nutzerdaten an ChatGPT. Es besteht keine behauptete Partnerschaft oder Freigabe durch OpenAI. Die Projektlizenz gilt für den eigenen Projektcode.

## Rückmeldungen

Nicht vertrauliche Fehlermeldungen und Verbesserungsvorschläge können im Issues-Bereich des GitHub-Repositories eingereicht werden. Bitte persönliche Daten, Passwörter, private Kalenderadressen und Zugangstoken aus Anhängen, Protokollen und Screenshots entfernen.

## Lizenz

Der eigene Projektquellcode, die selbst erstellten Ressourcen und die Projektdokumentation von DailCo stehen unter der **GNU General Public License, ausschließlich Version 3** (SPDX: `GPL-3.0-only`). Den vollständigen, verbindlichen Lizenztext enthält [LICENSE](LICENSE). Die Software wird ohne Gewährleistung nach Maßgabe der Lizenz bereitgestellt.

Drittanbieterkomponenten einschließlich des Gradle-Wrappers und externe Daten behalten ihre jeweiligen Lizenzen und Hinweise; sie werden durch diese Erklärung nicht umlizenziert. Siehe [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) für die vorläufige Übersicht der direkten Abhängigkeiten und die Freigabeprüfungen. Bei Releases sind die tatsächlichen Abhängigkeiten, Lizenzhinweise und Anbieterbedingungen zu prüfen.
