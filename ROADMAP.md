# DailCo – Ideen und Änderungsplanung

[Projektübersicht](README.de.md) · [Versionshistorie](CHANGELOG.md)

Hier sammeln wir Ideen und verfolgen die Arbeit an jeder Version bis zur Veröffentlichung. Die Reihenfolge der Vorhaben legt keine Priorität fest.

## Version 0.9.6 – Vorabversion

[GitHub-Release v0.9.6](https://github.com/mirkoschubi32/DailCo/releases/tag/v0.9.6) · 02.01.2027 · Versionscode 16

| Vorhaben | Status |
| --- | --- |
| [Einkaufsliste](#einkaufsliste) | 🧪 In der Testphase |
| [Wetter](#wetter) | 🧪 In der Testphase |
| [Rechtliche Hinweise und Erststartdialog](#rechtliche-hinweise-und-erststartdialog) | 🧪 In der Testphase |

### Einkaufsliste

Die Kategorienleiste lässt sich unabhängig von der Einkaufsliste horizontal durchblättern.

- [x] Die horizontale Leiste zeigt die sichtbaren Gruppen in Listenreihenfolge, einschließlich „Markiert“ und „Ohne Kategorie“, sofern vorhanden.
- [x] Wischen verschiebt nur die Leiste. Antippen springt zur Überschrift. Beim vertikalen Scrollen folgt die Markierung der aktiven Gruppe.
- [x] Der Wechsel lässt alle bisherigen Einträge sichtbar und behält eine laufende Suche bei. Beim Markieren eines Artikels leert sich die Suche.

### Wetter

- [x] Regen erscheint als graue Wolke mit fallenden Tropfen. Alle anderen Wolken sind weiß und auf hellem Hintergrund dezent umrandet.
- [x] Die sichtbaren Wettersymbole beim Aufklappen, beim Wischen durch Stunden oder Standorte und bei weiteren Interaktionen in der Wetterkachel dezent animieren. Die Animation läuft jeweils drei Sekunden und stoppt dann automatisch.

| Wetter | Animation |
| --- | --- |
| Sonne | Die Sonnenstrahlen drehen sich leicht. |
| Bewölkt | Wolken ziehen langsam vorbei. |
| Regen | Drei Sekunden lang fallen Regentropfen aus der grauen Wolke. |
| Schnee | Schneeflocken fallen sanft herab. |
| Gewitter | Ein Blitz leuchtet kurz auf. |
| Nacht | Sterne funkeln. |
| Nebel | Nebelschwaden wandern langsam durchs Bild. |
| Sonnenaufgang | Eine gelbe Sonne steigt über den Horizont. |
| Sonnenuntergang | Eine orangefarbene Sonne sinkt hinter den Horizont. |

#### Nächste 36 Stunden

- [x] Über der Stundenreihe stehen Wochentag und Datum der ersten sichtbaren Stunde. Die Spalten zeigen nur die Uhrzeit. Eine senkrechte Linie markiert jeden Tageswechsel.
- [x] Drei kleine, schräge Tropfen neben der Regenwahrscheinlichkeit bleiben statisch.
- [x] Beim Wischen am Rand der Stunden- oder Wochenansicht bleibt der Standort erhalten.

#### Sieben Tage

Die Vorhersage für sieben Tage orientiert sich an Breezy Weather und erscheint als Karte mit geraden Ecken (Eckenradius 0 dp) im DailCo-Design.

- [x] Die horizontale Übersicht zeigt Wochentag, Datum und Wettersymbole für 14 und 02 Uhr Ortszeit. Der ausgewählte Tag ist hervorgehoben.
- [x] Durchgehende Kurven zeigen die Tageshöchstwerte in **Gelb** und die Tagestiefstwerte in **Blau**. Die Werte stehen direkt an den Kurven. Die Flächen darunter sind dezent eingefärbt.
- [x] Die Karte zeigt die Niederschlagswahrscheinlichkeit in Prozent und die Tagesmenge in Millimetern als Balken. Fehlende Mengen erscheinen als Strich.
- [x] Die Ansicht ist im hellen und dunklen Modus lesbar. Auf kleinen Displays lässt sich horizontal durch die Tage wischen.

#### Pendlerwetter und Einstellungen

- [x] Hin- und Rückfahrt verwenden dieselben animierten Wettersymbole wie die Wetterkachel.
- [x] Randlose Smileys (38 dp) mit kreisförmigen Mundausschnitten zeigen die Bewertung. Grün bedeutet passend, Grau bedeutet nicht passend. Bei fehlenden oder veralteten Daten erscheint ein Fragezeichen.
- [x] Die Einstellungen zeigen kleine statische Wettersymbole und die passende Smiley-Legende.
- [x] Bei den Open-Meteo-Serverinformationen bleiben die verständlichen Bezeichnungen und Werte sichtbar. Die technischen HTTP-Feldnamen sind ausgeblendet.

### Rechtliche Hinweise und Erststartdialog

Die erste Prüfung ist dokumentiert. Die rechtliche Klärung bleibt offen. Eine pauschale AGB-Bestätigung ist bisher nicht vorgesehen.

- [x] Vor dem ersten automatischen Online-Abruf erscheint der Willkommensdialog. „Einverstanden und weiter“ speichert die Entscheidung auf dem Gerät. „App schließen“ beendet den Start ohne Zustimmung.
- [x] Unter „Einstellungen → Über die App“ lassen sich die Hinweise erneut lesen.
- [x] In verständlicher Sprache erklären, wie DailCo personenbezogene Daten verarbeitet.
- [x] Den GPL-3.0-Lizenzhinweis beibehalten.
- [x] Auf externe Datenanbieter hinweisen.
- [x] Auf mögliche Ungenauigkeiten der angezeigten Informationen hinweisen.
- [ ] Die offene Anbieterkennzeichnung wird unter Version 0.9.7 weiterverfolgt.
- [ ] Prüfen, ob und wofür Einwilligungen erforderlich sind.

### Tests und Veröffentlichung

- [ ] Die einzelnen Vorhaben anhand der jeweiligen Checklisten prüfen und offene Fehler dokumentieren.
- [ ] Deutsche und englische Oberfläche prüfen.
- [x] Versionsangaben, Dokumentation und [Changelog](CHANGELOG.md) mit dem tatsächlichen Funktionsumfang abgleichen.
- [x] Release-APK signiert, Zertifikat mit 0.9.5 abgeglichen und Update auf einem separaten Emulator bis zum Startdialog geprüft. Alle 85 Unit-Tests bestanden.
- [ ] Übernahme persönlicher Daten auf einem realen Gerät überprüfen.
- [x] Signierte APK und SHA-256-Prüfsumme als Vorabversion veröffentlicht und Download bytegenau geprüft.

## Version 0.9.7

| Vorhaben | Status |
| --- | --- |
| [Gmail](#gmail) | 📋 Vorgemerkt |
| [Impressum](#impressum) | 📋 Vorgemerkt |

### Impressum

- [ ] Kennzeichnung für die öffentliche Projektseite und die App getrennt klären. Die Verschiebung der Entscheidung ändert keine bestehenden Pflichten.
- [ ] Eine geeignete Zustellanschrift prüfen, unter anderem die Konditionen und Zustellungsvollmacht von flexdienst. Es ist noch kein Dienst ausgewählt.
- [ ] Anbieterangaben nach Freigabe auf GitHub und in der App zugänglich machen.

### Gmail

Gmail-Konten lassen sich über „Mit Google anmelden“ per OAuth 2.0 verbinden.

- [ ] Google-Konto auswählen und Zugriff bestätigen. DailCo übernimmt die Serverkonfiguration ohne manuelle Eingabe eines App-Passworts.
- [ ] DailCo speichert die Token sicher und erneuert den Zugriff automatisch.
- [ ] Die manuelle IMAP-Anmeldung und bestehende Konten funktionieren weiterhin.

## Ideen ohne Zielversion

- 💡 Pakete in DailCo verfolgen.
- 💡 Die Kalenderintegration erweitern.
- 💡 Stundenpläne direkt einbinden, sofern die Daten technisch zugänglich sind.
- 💡 Das Pendlerwetter verbessern.
- 💡 Die Import- und Exportmöglichkeiten erweitern.
- 💡 Die Benutzeroberfläche weiter optimieren.
- 💡 Langfristig die Unterstützung weiterer Betriebssysteme prüfen.

Neue Vorschläge hier mit einem kurzen Titel und dem gewünschten Verhalten aufnehmen. Sobald eine Zielversion feststeht, den Eintrag in den passenden Versionsabschnitt verschieben.

## Status und Pflege

| Status | Bedeutung |
| --- | --- |
| 💡 Idee | Der Vorschlag ist gesammelt und noch keiner Version zugeordnet. |
| 📋 Vorgemerkt | Das Vorhaben ist für eine Version eingeplant. |
| 🔧 In Entwicklung | Die Umsetzung läuft. |
| 🧪 In der Testphase | Die Funktion ist umgesetzt und wird geprüft. |
| ✅ Abgeschlossen | Die vereinbarten Punkte sind umgesetzt und geprüft. |
| ⏸️ Zurückgestellt | Die Arbeit ruht. Den Grund beim Vorhaben festhalten. |

Im Chat „DailCo – Ideen & Änderungsplanung“ sammeln wir Vorschläge und ordnen sie Versionen zu. Im jeweiligen Entwicklungs-Chat, etwa „DailCo – Entwicklung 0.9.6“, bleiben Umsetzung, Fehlerbehebung, Tests und Veröffentlichung zusammen. Bei Änderungen den Status und die Checklisten hier aktualisieren.
