# DailCo – Ideen und Änderungsplanung

[Projektübersicht](README.de.md) · [Versionshistorie](CHANGELOG.md)

Hier sammeln wir Ideen und verfolgen die Arbeit an jeder Version bis zur Veröffentlichung. Die Reihenfolge der Vorhaben legt keine Priorität fest.

## Version 0.9.6

| Vorhaben | Status |
| --- | --- |
| [Einkaufsliste](#einkaufsliste) | 📋 Vorgemerkt |
| [Wetter](#wetter) | 📋 Vorgemerkt |
| [Rechtliche Hinweise und Erststartdialog](#rechtliche-hinweise-und-erststartdialog) | 📋 Vorgemerkt |

### Einkaufsliste

Über der Einkaufsliste lässt sich die gewünschte Kategorie mit einer Wischbewegung auswählen.

- [ ] Die horizontale Leiste zeigt die sichtbaren Gruppen in Listenreihenfolge, einschließlich „Markiert“ und „Ohne Kategorie“, sofern vorhanden.
- [ ] Beim Wischen nach links oder rechts wird die ausgewählte Kategorie hervorgehoben. Die Liste scrollt zur passenden Überschrift.
- [ ] Der Wechsel lässt alle bisherigen Einträge sichtbar und behält eine laufende Suche bei.

### Wetter

- [ ] In der Wetterkachel den Regenschirm durch eine graue Wolke mit Regentropfen ersetzen, auch bei der stündlichen Regenwahrscheinlichkeit.
- [ ] Die sichtbaren Wettersymbole beim Aufklappen, beim Wischen durch Stunden oder Standorte und bei weiteren Interaktionen in der Wetterkachel dezent animieren. Die Animation läuft jeweils drei Sekunden und stoppt dann automatisch.

| Wetter | Animation |
| --- | --- |
| Sonne | Die Sonnenstrahlen drehen sich leicht. |
| Bewölkt | Wolken ziehen langsam vorbei. |
| Regen | Drei Sekunden lang fallen Regentropfen aus der grauen Wolke. |
| Schnee | Schneeflocken fallen sanft herab. |
| Gewitter | Ein Blitz leuchtet kurz auf. |
| Nacht | Sterne funkeln. |
| Nebel | Nebelschwaden wandern langsam durchs Bild. |

Die Vorhersage für sieben Tage orientiert sich an Breezy Weather und erscheint als Karte mit geraden Ecken (Eckenradius 0 dp) im DailCo-Design.

- [ ] Die horizontale Übersicht zeigt Wochentag, Datum und Wettersymbole für Tag und Nacht. Der ausgewählte Tag ist hervorgehoben.
- [ ] Durchgehende Kurven zeigen die Tageshöchstwerte in **Gelb** und die Tagestiefstwerte in **Blau**. Die Werte stehen direkt an den Kurven. Die Flächen darunter sind dezent eingefärbt.
- [ ] Die Karte zeigt die Niederschlagswahrscheinlichkeit in Prozent und den Niederschlag als Balken.
- [ ] Die Ansicht ist im hellen und dunklen Modus lesbar. Auf kleinen Displays lässt sich horizontal durch die Tage wischen.

### Rechtliche Hinweise und Erststartdialog

Die gemeinsame Besprechung ist für den 7. Januar 2027 vorgemerkt. Eine pauschale AGB-Bestätigung ist bisher nicht vorgesehen.

- [ ] Beim ersten Start einmalig einen Willkommensdialog anzeigen.
- [ ] In verständlicher Sprache erklären, wie DailCo personenbezogene Daten verarbeitet.
- [ ] Den GPL-3.0-Lizenzhinweis beibehalten.
- [ ] Auf externe Datenanbieter hinweisen.
- [ ] Auf mögliche Ungenauigkeiten der angezeigten Informationen hinweisen.
- [ ] Prüfen, ob eine Anbieterkennzeichnung (Impressum) erforderlich ist.
- [ ] Prüfen, ob und wofür Einwilligungen erforderlich sind.

### Tests und Veröffentlichung

- [ ] Die einzelnen Vorhaben anhand der jeweiligen Checklisten prüfen und offene Fehler dokumentieren.
- [ ] Deutsche und englische Oberfläche prüfen.
- [ ] Versionsangaben, Dokumentation und [Changelog](CHANGELOG.md) mit dem tatsächlichen Funktionsumfang abgleichen.
- [ ] Release-APK bauen, Signatur und Update von 0.9.5 prüfen.
- [ ] Nach Freigabe auf GitHub veröffentlichen und die abgeschlossenen Vorhaben in der Roadmap kennzeichnen.

## Version 0.9.7

| Vorhaben | Status |
| --- | --- |
| [Gmail](#gmail) | 📋 Vorgemerkt |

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
