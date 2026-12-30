# DailCo

**Der Alltag im Überblick – in einem Android-Dashboard.**

[English](README.md) · [Versionshistorie](CHANGELOG.md) · [Build-Anleitung](BUILDING.md) · [Datenschutz](PRIVACY.md)

DailCo ist eine native Android-Anwendung, die häufig benötigte Informationen und Werkzeuge zur persönlichen Organisation in einem individuell konfigurierbaren Dashboard vereint. Ziel des Projekts ist es, den Alltag mit möglichst wenigen Bedienungsschritten übersichtlich zu gestalten und persönliche Daten nach Möglichkeit auf dem Gerät zu halten.

**Aktuelle Entwicklungsversion:** 0.9.3 · **Android:** ab 8.0 (API 26) · **Sprachen:** Deutsch und Englisch

## Funktionsumfang

| Modul | Funktionen |
| --- | --- |
| Wetter | Aktuelles Wetter, Sonnenaufgang und Sonnenuntergang, 36-Stunden-Verlauf und Sieben-Tage-Übersicht; optional zweiter Standort. |
| Pendlerwetter | Wetter und Niederschlagsinformationen für individuell eingestellte Abfahrtszeiten und Fahrtdauern; Smiley nach selbst gewählten Wetterarten und Mindesttemperatur. |
| Kalender | Ausgewählte Android-Systemkalender und HTTPS-iCalendar-Abonnements in einer gemeinsamen Übersicht. |
| To-do-Liste | Lokale Aufgaben, Erledigt-Status, Bearbeiten, Suche und Rückgängig-Funktion beim Löschen. |
| Einkaufsliste | Kategorien, Mengen, Prioritäten, Sortierung, Suche und einstellbare Listenhöhe. |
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

DailCo benötigt weder ein eigenes Benutzerkonto noch ein Google-Konto. Die aktuelle Implementierung enthält keine Werbe- oder Analyseintegrationen. Aufgaben, Notizen, Einstellungen und unterstützte zwischengespeicherte Daten werden auf dem Gerät gespeichert. Netzwerkabfragen erfolgen direkt bei den eingerichteten Anbietern, ohne einen vermittelnden DailCo-Server.

Externe Dienste erhalten die für ihre Abfragen benötigten Daten. Wetterabfragen enthalten beispielsweise die ausgewählten Standortkoordinaten, E-Mail-Abfragen authentifizieren sich unmittelbar beim eingestellten Server. Private Kalender-URLs können Zugangstoken enthalten. Einzelheiten zu Speicherort, Berechtigungen, Sicherungen und Grenzen stehen in den [technischen Datenschutzinformationen](PRIVACY.md).

## Datenquellen

- Wetter und Ortssuche: [Open-Meteo](https://open-meteo.com/) (Wetterdaten unter [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); Darstellung und Auswertung für das Dashboard werden von DailCo aufbereitet).
- Ortsdaten für die Ortssuche: [GeoNames](https://www.geonames.org/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), über Open-Meteo.
- Bitcoin-Kursinformationen: [Kraken](https://www.kraken.com/) – öffentliche Marktdaten.
- Kalender: Android-Kalenderanbieter und individuell eingetragene HTTPS-iCalendar-Adressen.
- Nachrichten und E-Mail: die vom Nutzer ausgewählten RSS-/Atom- und IMAP-Dienste.

Für externe Dienste gelten die jeweiligen Nutzungsbedingungen, Datenschutzbestimmungen, Verfügbarkeit und Abfragelimits. Open-Meteos kostenlose gehostete API ist für nichtkommerzielle Nutzung vorgesehen. Die Datenlizenz und die Nutzungsbedingungen des gehosteten Dienstes sind zu unterscheiden. Siehe [Nutzungsbedingungen](https://open-meteo.com/en/terms) und [Lizenzinformationen](https://open-meteo.com/en/license).

Projektkontakt: **dailco.project@mail.de**. Bitte keine Zugangsdaten oder persönlichen Sicherungen senden.

## Entwicklung und Installation

DailCo wird mit Kotlin, Jetpack Compose und Gradle entwickelt. Die [Build-Anleitung](BUILDING.md) enthält Hinweise zur Kompilierung in Android Studio und per Kommandozeile, zu Tests und zur APK-Signatur.

Das Projekt befindet sich noch in der Entwicklung vor Version 1.0. Öffentliche APK-Veröffentlichungen und eine Aufnahme in F-Droid sind vorgesehen, werden aber noch nicht als verfügbar angegeben. Zu den derzeitigen Grenzen zählen fehlende periodische Hintergrundaktualisierung, kein vollständiger Mailclient und eine unvollständige Unterstützung bestimmter komplexer iCalendar-Wiederholungsregeln.

## Rückmeldungen und Projektentwicklung

DailCo wird als unabhängiges Softwareprojekt entwickelt. ChatGPT (OpenAI) unterstützt die Konzeption, Programmierung, Gestaltung und technische Dokumentation.

Nach der öffentlichen Freigabe können nicht vertrauliche Fehlermeldungen und Verbesserungsvorschläge im Issues-Bereich des GitHub-Repositories eingereicht werden. Bitte persönliche Daten, Passwörter, private Kalenderadressen und Zugangstoken aus Anhängen, Protokollen und Screenshots entfernen.

## Lizenz

Der eigene Projektquellcode, die selbst erstellten Ressourcen und die Projektdokumentation von DailCo stehen unter der **GNU General Public License, ausschließlich Version 3** (SPDX: `GPL-3.0-only`). Den vollständigen, verbindlichen Lizenztext enthält [LICENSE](LICENSE). Die Software wird ohne Gewährleistung nach Maßgabe der Lizenz bereitgestellt.

Drittanbieterkomponenten einschließlich des Gradle-Wrappers und externe Daten behalten ihre jeweiligen Lizenzen und Hinweise; sie werden durch diese Erklärung nicht umlizenziert. Siehe [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) für die vorläufige Übersicht der direkten Abhängigkeiten und die Freigabeprüfungen. Die Prüfung indirekter Abhängigkeiten, der in APKs enthaltenen Lizenzhinweise, des zugehörigen Quellcodes und der Nutzungsbedingungen externer Dienste steht noch aus. Die öffentliche Freischaltung des Repositories und die Verteilung von APKs sind separate Entscheidungen.
