# DailCo – Android-Quellprojekt (0.9.0)

**Status:** Weiterentwicklung auf Basis der bestehenden 0.8.0. Quellcode und ZIP wurden statisch überprüft. In der Entwicklungsumgebung sind Android SDK, Gradle und Kotlin-Compiler nicht installiert; Build, Unit-Tests und Geräteprüfung müssen lokal ausgeführt werden.

## Installation und Update

1. Vor dem Update in DailCo die bisherigen Einstellungen sichern (bei privaten iCal-Links und IMAP-Konten die verschlüsselte Komplettsicherung verwenden). Alte APK und altes Android-Studio-Projekt behalten.
2. ZIP separat entpacken und den neuen Ordner DailCo_0.9.0 im Terminal öffnen.
3. `bash prepare.sh` ausführen. Dies lädt das original Gradle-8.13-Wrapper-JAR, prüft dessen SHA-256 und installiert nur die Wrapper-Datei. Internet ist auf dem eigenen Rechner für Gradle und Bibliotheken erforderlich.
4. Android Studio → Open → DailCo_0.9.0 auswählen. Gradle-Sync vollständig abschließen. Gradle-JDK 17 oder 21 und SDK Platform / Build Tools 36.0.0 verwenden.
5. Build → Make Project bzw. Run. Für eine APK: Build → Generate App Bundles or APKs → Generate APKs.
6. Bei unveränderter Signatur lässt sich die neue Version über die bisherige installieren. Nicht deinstallieren. Anwendungs-ID: de.dailco.app, versionCode 10, versionName 0.9.0. Bei Signaturabweichung abbrechen.
7. Die Tests finden sich in app/src/test/java/de/dailco/app. In Android Studio ausführen, alternativ nach dem Sync: `./gradlew testDebugUnitTest`. Falls Buildfehler auftreten, bitte die erste Fehlermeldung weitergeben.

## Neu in 0.9.0

- **Kalender:** Die eigenständige Abfallkachel entfällt. Alte Abfall-Kalenderzuordnungen erscheinen im normalen Kalender, ohne die Android-Kalender zu ändern oder zu löschen. Ist nur der Abfallkalender aktiv gewesen, wird die allgemeine Kalenderkachel beim Upgrade aktiviert. Unter Einstellungen → Kalender vorhandene Android-Systemkalender auswählen (mit Leseberechtigung) oder eigene Internetkalender mit Namen, privater HTTPS-/webcal-Adresse und Farbe hinzufügen. Mehrere Quellen können kombiniert werden; einzelne Internetkalender deaktivieren, bearbeiten oder entfernen. Android-Kalender behalten ihre Systemfarbe. „+ Termin“ öffnet wie zuvor die lokale Kalender-App; reine iCal-Abonnements sind schreibgeschützt.
- **Internetkalender:** Abruf beim Öffnen, manuell über Aktualisieren und bei geöffneter App gemäß Kalender-Aktualisierungsintervall. Der vollständige letzte gültige Kalenderstand bleibt lokal für die Offline-Anzeige erhalten; bei erfolgreichem Abruf werden geänderte und gelöschte Ereignisse durch den aktuellen Stand ersetzt. Es werden bis zu 20 Abonnements mit jeweils maximal 2 MB ICS-Dateigröße angenommen. Nur HTTPS (webcal wird zu HTTPS umgeschrieben). Keine separate Benutzeranmeldung.
- **Unterstützung von iCal:** Ganztagstermine, Zeitangaben in UTC, lokale und IANA-Zeitzonen, DTEND / DURATION, häufige tägliche, wöchentliche, monatliche und jährliche Wiederholungen, EXDATE, RDATE und einzelne abweichende Wiederholungstermine einschließlich Stornierungen. Komplexe Regeln (z. B. BYSETPOS, unbekannte TZID oder RANGE-Änderungen) sind nicht vollständig unterstützt und werden als unvollständig markiert. Nicht alle Kalenderanbieter und Zeitzonen sind getestet; wichtige Termine mit der Originalquelle abgleichen.
- **Datenschutz:** Private iCal-Adressen können Zugriffstoken enthalten. Sie werden bei normaler JSON-Sicherung nicht exportiert und bei einem normalen JSON-Import auf demselben Gerät nicht ersetzt. Auf ein anderes Gerät über die verschlüsselte .dailco-Komplettsicherung übertragen oder manuell neu eintragen. Kalenderdaten werden nicht als eigene Sicherungsdatei exportiert. Android-Berechtigungen müssen bei Bedarf erneut gewährt werden.
- **Listen:** Einstellungen → Listen. Automatisches Nach-oben-Springen beim Markieren von Einkaufsartikeln und Erledigen von Aufgaben jeweils optional (standardmäßig aus); Such- und Sortierwechsel führen weiterhin bewusst zum Listenanfang. Höhe des scrollbaren Einkaufslistenbereichs zwischen 180 und 720 dp einstellbar. To-do-Einträge werden ohne Bestätigungsdialog gelöscht; eine zeitlich begrenzte Rückgängig-Funktion steht bereit. Löschbestätigungen bei Einkaufsartikeln und Notizen bleiben bestehen.
- **Kacheln:** Eingeklappte sichtbare Kacheln zeigen kompakte Primärinformationen: Wetter, Pendlerregenrisiko, Terminzahl, Bitcoinpreis, ungelesene E-Mails, Meldungen, offene Aufgaben, markierte Einkaufsartikel und Notizen. Komplett ausgeblendete Module bleiben unsichtbar.
- **Wetter:** Horizontal scrollbar ab der laufenden Ortsstunde bis 36 Stunden, mit Wochentag und Uhrzeit. Darstellungsoptionen und der zweite Standort bleiben. Wettercode für Regen heißt „Regen“ statt „Niederschlag“; Gesamt-Niederschlagswahrscheinlichkeit behält die bisherige meteorologische Bedeutung.
- **Über die App:** Nur als Einstellungskategorie. Sachliche Projektbeschreibung in Deutsch und Englisch mit Hinweis auf die Unterstützung durch ChatGPT (OpenAI), ohne private Namen und Familienbezug. Text zentral bearbeitbar in `app/src/main/java/de/dailco/app/AboutText.kt`; Versionshinweise in MainActivity.kt. 
- **Datenmigration:** Schema 9 liest bisherige Schemas 1–8; die bisherige Modulreihenfolge und Daten bleiben erhalten (die alte Abfall-Modulkennung wird intern für Backup-Kompatibilität beibehalten, nicht angezeigt). Benutzereinstellungen für die Listen und iCal-Abonnements sind neu. Schema-9-Sicherungen können nicht von älteren App-Versionen gelesen werden.

### Kurzer Funktionstest am Android-Gerät

- Update ohne Deinstallation: vorhandene To-do-, Einkaufs- und Notizdaten sowie Mailkonten prüfen.
- Einstellungen → Kalender: vorhandenen Android-Kalender auswählen und erlaubte HTTPS-iCal-URL hinzufügen; Termine beider Quellen, Offline-Status, Bearbeiten/Entfernen und Aktualisieren prüfen.
- Einkaufsartikel unten markieren und To-do erledigen: bei ausgeschalteter Automatik soll der sichtbare Listenbereich nicht dem umsortierten Eintrag nach oben folgen. Beide Schalter und Listenhöhe variieren.
- To-do löschen und „Rückgängig“ bestätigen; Einkaufsliste weiterhin mit Löschbestätigung.
- Kacheln einklappen und die Werte kontrollieren; Einstellungen → Dashboard deaktiviert ganze Kacheln.
- Wetter: die laufende Stunde, Datumswechsel und die folgenden 35 Stunden prüfen; Ortswechsel und Einstellungen testen.
- Einstellungen → Über die App öffnen; Sprache wechseln und Texte prüfen.
- Verschlüsselte Sicherung erstellen und nur mit Testdaten wieder importieren. Normale JSON-Datei darf keine privaten iCal-URLs enthalten.

## Neu in 0.8.0

- **Kacheln:** Jede aktive Kachel besitzt einen Schalter, der ihren Inhalt ein-/ausklappt. Der Zustand wird gespeichert; die Einkaufsliste verwendet ihren vorhandenen Schalter. In Einstellungen → Dashboard können Module weiterhin vollständig entfernt oder sortiert werden. Der Kalender bleibt für die Termin-Erstellung sichtbar, auch wenn keine Termine vorliegen.
- **Darstellung:** Einstellungen → Darstellung → Einzelne Kartenfarben. Je Kachel Farbton, Sättigung und Helligkeit anpassen und separat zurücksetzen. Die Kartenschrift wird bei Bedarf automatisch kontrastreich gewählt. Die allgemeinen Farben bleiben unverändert.
- **Listen:** To-do, Einkauf und Notizen haben separate Suchfelder. To-do mit Stift statt Bearbeiten; Einkauf ohne permanenten 500er-Zähler. Die Grenze bleibt 500. Lange Listen scrollen innerhalb der Kachel; ausserhalb der Liste scrollt das Dashboard.
- **Notizen:** 200 voneinander unabhängige mehrzeilige Notizen mit bis zu 2500 Zeichen pro Notiz, Bearbeiten/Löschen und Suche. Lange Vorschauen können gekürzt sein; im Editor ist der gesamte Text sichtbar. Bestandteil der vollständigen Sicherungen.
- **Wetter:** Einstellungen → Wetter & Pendeln → Standort 1/2. Zweiter Ort optional, per Wisch oder Orts-Chip wechseln. Der Pendlerbereich nutzt immer Standort 1. Der horizontale Tagesverlauf und die Wochenübersicht lassen sich separat ein-/ausblenden. Der Resttageswert ist das Maximum der Stundenwahrscheinlichkeiten ab jetzt bis zur nächsten lokalen Mitternacht, nicht die Wahrscheinlichkeit mindestens eines Regenschauers. Fehlende Stunden werden als unvollständig markiert. Open-Meteo bleibt beim automatischen Modell-Mix (kein API-Schlüssel nötig); Vorhersagequalität kann je Ort und Wetterlage variieren.
- **Pendlerwetter:** Verkehrssymbol in Einstellungen wählbar: zu Fuß, Fahrrad, Motorroller, Motorrad. Die Auswahl verändert nur das Symbol, nicht die Wetterberechnung.
- **Nachrichten:** Anbieter-Gruppierung mit neuesten Nachrichten pro Quelle oder global neueste zuerst, jeweils Datum/Uhrzeit sofern der Feed sie liefert.
- **Bitcoin:** Preisachse mit Werten sowie Antippen eines Kurspunktes für Datum und exakten Schlusskurs.
- **Kalender:** + Termin öffnet den Editor einer installierten Kalender-App. Dort Kalender auswählen und Termin speichern; DailCo aktualisiert beim Zurückkehren. Keine zusätzliche Schreibberechtigung notwendig.
- **Über die App:** Versionsinfo und Änderungen in eigener Einstellungskategorie.
- **Optionale Komplettsicherung:** Einstellungen → Datensicherung → Komplettsicherung exportieren. Eigenes Sicherungspasswort (mind. 12 Zeichen, möglichst lang/zufällig) zweimal eingeben. Die .dailco-Datei enthält Einstellungen, beide Listen, Notizen und die IMAP-Konten inklusive ihrer Passwörter; AES-256-GCM mit zufälligem Salt und IV sowie PBKDF2-HMAC-SHA256 (600.000 Iterationen). Das Passwort wird nicht gespeichert und kann nicht zurückgesetzt werden. Bewahre es separat auf. Die verschlüsselte Datei wird erst nach Passwortprüfung und expliziter Bestätigung eingelesen; die enthaltenen IMAP-Konten ersetzen dabei alle aktuellen Konten. Normale JSON-/CSV-Sicherungen bleiben unverändert im Verhalten und enthalten weiterhin keine IMAP-Zugangsdaten. E-Mails selbst, Android-Berechtigungen und externe Kalenderdaten sind nie Bestandteil der Sicherung.
- Beim Upgrade von 0.7.1 bleiben die bestehenden lokalen Daten erhalten, sofern die App mit derselben Signatur aktualisiert wird. Vorher JSON-Backup exportieren, nicht deinstallieren. Neue Sicherungen mit Schema 8 sind nicht in älteren Versionen importierbar.

## Neu in 0.7.1 — CSV-Listen

Die Einkaufsliste und To-do-Liste können jetzt unter **Einstellungen → Datensicherung** jeweils als CSV oder als JSON exportiert und importiert werden. Die normale Komplettsicherung bleibt JSON; ab 0.8.0 zusätzlich verschlüsseltes Format. Für CSV gibt es bewusst keine internen IDs und keine Einstellungen, nur übersichtliche Tabellenspalten:

- Einkaufsliste: Artikel; Kategorie; Priorität (Ja/Nein)
- To-do-Liste: Aufgabe; Erledigt (Ja/Nein)

CSV-Export: UTF-8 mit BOM, Semikolon als Feldtrenner, doppelte Anführungszeichen als Texttrenner, CRLF-Zeilenenden. Kommas, Semikolons, Umlaute, Anführungszeichen und Zeilenumbrüche innerhalb eines Felds werden korrekt maskiert. Texte, die als Formeln interpretiert werden könnten (z.B. = oder + am Anfang), erhalten einen führenden Apostroph als Schutz. Ein bereits vorhandener führender Apostroph wird ebenfalls maskiert. Beim Import wird die Schutzmaskierung zurückgenommen.

### Bearbeiten in LibreOffice Calc (Linux Mint)

1. Die aus DailCo exportierte CSV-Datei in LibreOffice Calc öffnen.
2. Im Textimport-Dialog Zeichensatz **Unicode (UTF-8)**, Trennzeichen **Semikolon**, Texttrenner **"** auswählen. Artikel-/Aufgaben- und Kategorie-Spalten als Text importieren, automatische Erkennung spezieller Zahlen und Formelauswertung deaktivieren, falls angeboten. So bleiben auch Bezeichnungen wie 00123 unverändert.
3. Kopfzeile beibehalten, darunter Zeilen hinzufügen, bearbeiten, löschen und sortieren. Status Ja/Nein verwenden; eine leere Statuszelle bedeutet Nein. Eine leere Kategorie bedeutet ohne Kategorie.
4. Über Speichern unter bzw. Speichern die Datei im Format Text CSV behalten, nicht als ODS oder XLSX. Bei den Filtereinstellungen UTF-8, Semikolon und Texttrenner " wählen.
5. In DailCo unter Einstellungen → Datensicherung im passenden Bereich CSV importieren wählen, Datei auswählen und vorgeschlagene Anzahl prüfen. Erst nach Bestätigung wird die entsprechende Liste ersetzt. Vorher JSON-Backup sichern.

Auch normale CSV mit Komma oder Tab als Trennzeichen, deutsche oder englische Kopfzeilen und CR/LF/CRLF werden akzeptiert. Spalten können umgeordnet werden, sofern alle erwarteten Überschriften vorhanden sind. Falsche Spalten, ungültige Statuswerte, zu viele Einträge (500 Artikel / 200 Aufgaben) und mehr als 50 Kategorien werden vor dem Speichern abgewiesen. Neue, nicht leere Kategorien werden automatisch angelegt; schon vorhandene Kategorien (auch leere) und A–Z bleiben bestehen. Kategorien werden unabhängig von Groß-/Kleinschreibung zugeordnet. Reine CSV-Dateien übertragen keine leeren Kategorien und keine Sortiereinstellung auf ein anderes Gerät; dafür weiter JSON verwenden. Interne IDs werden beim Import neu erzeugt.

Zwei Beispiel-CSV-Dateien liegen im Ordner `examples` (zusätzlich zu den bisherigen JSON-Beispielen). Beim Import eines Beispiels ersetzt es die gewählte Liste.

## Neu in 0.7.0

- **Einkaufsartikel:** Beim Öffnen des Editors wird das Eingabefeld automatisch fokussiert und die Softwaretastatur angefordert. Der Stift ersetzt „Bearbeiten“. Der Schalter, 500-Artikel-Grenze und Löschbestätigungen bleiben.
- **Priorität und Scrollen:** Markierte Artikel befinden sich in einem eigenen Abschnitt ganz oben, mit ursprünglicher Kategorie als Zusatz. Markieren und Abwählen fordert die Position 0 der nächsten Listenmessung an, damit der umsortierte Artikel nicht den sichtbaren Bereich nach unten zieht. Die Liste konsumiert überschüssige vertikale Scroll-/Fling-Bewegungen an ihren Rändern; außerhalb der Liste das Dashboard normal scrollen. Ein lokaler „↑ Oben“-Knopf bleibt verfügbar.
- **Kategorien:** Über „Kategorien“ bis zu 50 eigene Kategorien mit je 80 Zeichen anlegen, umbenennen oder löschen. Umbenennen aktualisiert alle zugeordneten Artikel. Löschen lässt die Artikel ohne Kategorie bestehen. Im Artikeleditor lässt sich die Kategorie per Drop-down zuweisen. Nicht markierte Artikel erscheinen kategorieweise, unzugeordnete zuletzt. Die zuletzt ausgewählte Kategorie wird beim nächsten Hinzufügen innerhalb der geöffneten Ansicht vorgeschlagen.
- **A–Z:** Der Schalter sortiert die markierte Gruppe und jede Kategorie getrennt alphabetisch (Sprach-Collator Deutsch/Englisch). Ausgeschaltet bleibt die Erstellungsreihenfolge innerhalb jeder Gruppe. Kategorien selbst stehen in ihrer Anlegereihenfolge. Markierungen haben immer Vorrang vor Kategorien.
- **Datensicherung:** Unter Einstellungen → Datensicherung stehen drei getrennte Sicherungstypen zur Verfügung: komplett, Einkaufsliste und To-do-Liste. Die Komplettsicherung umfasst weiterhin beide Listen. Einzelimporte ersetzen nach Bestätigung ausschließlich die gewählte Liste; die andere Liste, sonstige Einstellungen und IMAP-Konten bleiben bestehen. Die Einkaufsdatei umfasst auch Kategorien und A–Z. Beide Einzeldateien sind UTF-8-JSON, ohne interne IDs, von Hand in einem Texteditor bearbeitbar. IDs werden beim Import neu erzeugt. Falsches Format, unbekannte/duplizierte Kategorien, ungültige Einträge oder Überschreiten der Grenzen werden vor dem Speichern abgewiesen.
- **Informationssymbole:** Erläuternde Texte (insbesondere Wetter, Pendlerwetter, Nachrichten und Einstellungsbereiche) liegen hinter ⓘ in Dialogen. Messwerte, Zeitstempel, Fehler, relevante Warnungen und leere Zustände bleiben sichtbar.
- **Kalender:** Einstellungen → Kalender & Abfall → Kalender-Vorschau: heute, 3, 7, 14 oder 30 Tage. Termine zeigen Datum bzw. Heute/Morgen und Uhrzeit. Maximal 50 Termine werden in der Karte angezeigt.

### Einzeldateien im Texteditor bearbeiten

Im Ordner `examples` liegen zwei gültige Beispieldateien. Beim Export werden die eigenen Daten in derselben Struktur geschrieben. JSON-Dateien können z.B. mit Xed unter Linux Mint bearbeitet werden. Format und schema beibehalten, Titel und Kategorien als Text in Anführungszeichen, Boolean-Werte als `true` oder `false` ohne Anführungszeichen. Neue Zeilen als weitere Objekte im Array `items` einfügen, durch Kommas trennen (kein abschließendes Komma). Kategorie muss zuvor im Array `categories` angegeben sein; `""` bedeutet ohne Kategorie. Maximal 500 Einkaufsartikel, 50 Kategorien oder 200 Aufgaben. UTF-8 verwenden. Import ersetzt die gewählte Liste, nicht nur einzelne Einträge. Vorher sichern.

Einkaufsliste: `{"format":"DailCo-shopping","schema":1,"categories":["Gemüse/Obst"],"alphabetical":true,"items":[{"title":"Äpfel","category":"Gemüse/Obst","prioritized":true}]}`

To-do-Liste: `{"format":"DailCo-todo","schema":1,"items":[{"title":"Autowaschen","completed":false}]}`

## Neu in 0.6.0

- **Freie Farbwahl:** Einstellungen → Darstellung → Eigene Farben. Vier unabhängige Farben (Hintergrund, Karten, Hintergrundschrift, Kartenschrift). Je Farbe drei stufenlose HSL-Regler: Farbton (0–360°), Sättigung (0–100 %) und Helligkeit (0–100 %). Live-Vorschau, Hell-/Dunkel-Vorlagen und getrennte Kontrastwarnungen (mind. 4,5:1 für normale Schrift). HEX-Eingabe entfällt; intern werden RGB-Farbwerte gespeichert.
- **Einkaufsliste:** maximal 500 Artikel (je bis zu 200 Zeichen), separat von der To-do-Liste. Schalter in der Kartenüberschrift zum Ein-/Ausklappen; komplette Karte kann wie jedes andere Modul in den Dashboard-Einstellungen deaktiviert/verschoben werden. Artikel hinzufügen, bearbeiten, löschen. Checkbox markiert Priorität, hebt den Eintrag farblich und fett hervor und sortiert ihn in die obere Gruppe; sie streicht nichts durch. Innerhalb beider Gruppen bleibt die ursprüngliche Reihenfolge erhalten. Eine eigenständig scrollbare, auf 360 dp begrenzte LazyColumn rendert nur die sichtbaren Einträge. Markierungen, Liste und Sichtbarkeit werden sofort lokal gespeichert und exportiert.
- **Pendlerwetter:** Einstellungen → Wetter & Pendeln: individuelle Hin- und Rückfahrtdauer von 1–180 min. Die App zeigt Abfahrt und Ankunft; Niederschlagswahrscheinlichkeit ist das Maximum der Stundenintervalle, die die Fahrt berühren (Open-Meteo: vorangegangene Stunde, z. B. 08:00 steht für 07:00–08:00). Eine Fahrt über Mitternacht berücksichtigt den Folgetag. Fehlende/mehrdeutige Daten werden als unvollständig markiert. Temperatur/Wind sind weiterhin Werte der Abfahrtsstunde; keine Streckenprognose. Die Fahrtdauer basiert auf Ortszeit, bei nächtlichem Sommerzeitwechsel können lokale Stunden fehlen oder mehrdeutig sein. Das Tagesmaximum der Wochenprognose und die Wahrscheinlichkeit für den Fahrtzeitraum können sich zu Recht unterscheiden; es handelt sich nicht um aufsummierte Wahrscheinlichkeiten.
- **Navigation:** Die App-eigene untere Schnellnavigation (Anfang/Aufgaben/Ende) wurde vollständig entfernt. Die Android-Systemnavigation bleibt unverändert. Nachrichten und Einkaufsartikel sind weiterhin intern scrollbar.

## Neu in 0.5.0

- **Wetter:** Schalter rechts neben „7-Tage-Vorhersage“. Ein-/Ausblenden wirkt sofort und bleibt nach Neustart erhalten. Aktuelles Wetter, Sonnenzeiten und Pendlerwetter bleiben unverändert. Auch in Einstellungen → Wetter & Pendeln lässt sich die Wochenvorschau ein- und ausschalten.
- **Nachrichten:** Je Anbieter ein eigener fett beschrifteter Bereich mit Trennlinie und Anzahl der Artikel. Die Reihenfolge entspricht den eingerichteten Quellen. Innerhalb jedes Anbieters stehen die neueren Artikel oben. Quellen mit gleichem Namen werden zusammengefasst. Individuelle RSS-Obergrenzen, Filter und globale Deduplizierung bleiben erhalten.
- **Nachrichten scrollen:** Eine eigenständig scrollbare Liste mit maximal 360 dp Höhe und einem sichtbaren Scrollindikator bei langen Listen. Bei kurzer Liste wächst die Karte nur so weit, wie nötig. Außerhalb dieser Liste lässt sich das Dashboard normal scrollen. Die Anzeige bleibt in der vorhandenen Modulreihenfolge.
- **Schnellnavigation:** Am unteren Bildschirmrand stehen im Dashboard die Schaltflächen ↑ Anfang, ✓ Aufgaben und ↓ Ende fest zur Verfügung. „Aufgaben“ springt zur To-do-Liste, auch wenn sie in der Modulreihenfolge nicht ganz unten steht; bei deaktivierter To-do-Liste ist diese Schaltfläche ausgeblendet. „Ende“ springt zum Ende des Dashboards, nicht nur zum Ende der Nachrichtenliste.
- **Einstellungskategorien:** Übersicht mit Allgemein, Darstellung, Aktualisierung, Dashboard, Wetter & Pendeln, Kalender & Abfall, Bitcoin, Nachrichten, E-Mail und Datensicherung. Antippen öffnet nur die jeweilige Einstellungsseite. „← Kategorien“ bzw. Android-Zurück führt zur Übersicht und behält die übernommenen Entwurfsänderungen. Ein nicht übernommener Feed-Entwurf wird nur nach Rückfrage verworfen. „Speichern und zurück“ speichert alle allgemeinen Änderungen zusammen. IMAP-Konten behalten ihr eigenes sofortiges Speichern im Kontodialog.
- **Darstellung:** Einstellungen → Darstellung. System/Hell/Dunkel wie bisher, plus „Eigene Farben“. Hintergrund, Karten und normale Schrift sind unabhängig per Farbfeld oder HEX-Code (#RRGGBB) einstellbar. Hell-/Dunkel-Vorlagen, Vorschau und Standard wiederherstellen. Sobald die Farben ausreichend kontrastreich sind, erscheint die Farbgebung live in den Einstellungen; gespeichert wird mit „Speichern und zurück“. Zu kontrastarme Textkombinationen (unter 4,5:1 auf Hintergrund oder Karten) können nicht als benutzerdefiniertes Design gespeichert werden. Schaltflächen, Akzente und Warnfarben werden für die Lesbarkeit automatisch abgeleitet.

## Neu in 0.4.0

- **RSS/Atom:** Einstellungen → Nachrichtenquellen. Für jede bestehende Quelle kann direkt unter dem Eintrag die maximale Nachrichtenanzahl von 1 bis 20 geändert werden. Neue Feeds haben zunächst den Standardwert 6; der Wert lässt sich beim Anlegen oder Bearbeiten ändern. Einstellungen anschließend speichern. Schlagwort- und Ausschlussfilter bleiben erhalten. Je Feed werden zuerst passende Artikel nach Datum sortiert und auf das ausgewählte Maximum begrenzt. Identische Artikel werden nur einmal angezeigt. In 0.4.0 wurde die gemeinsame Liste nach Datum sortiert; seit 0.5.0 werden die Artikel nach Anbieter gruppiert. Eine zusätzliche gemeinsame Mengenbegrenzung gibt es nicht mehr.
- **Pendlerwetter:** vier auswählbare Tage – Heute, Morgen, Übermorgen und In 3 Tagen. Bei jedem Tag werden die konfigurierten Hin- und Rückfahrtzeiten mit Temperatur, Niederschlagswahrscheinlichkeit, Wind und Wettersymbol dargestellt. Die Stunde der eingestellten Fahrzeit wird verwendet (z. B. 06:30 → 06:00-Stundenwert). Das Datum ist sichtbar.
- **Wetter:** zusätzlich zur aktuellen Temperatur, Sonnenaufgang und Sonnenuntergang eine rollierende 7-Tage-Vorhersage (heute plus sechs weitere Tage) mit Wettersymbol/Beschreibung, Tiefst-/Höchsttemperatur sowie höchster stündlicher Niederschlagswahrscheinlichkeit pro Tag. Je nach Datenlage können Werte fehlen; fehlende Werte werden nicht geschätzt.
- **Datenabruf:** beide Wetterkarten verwenden die gleiche öffentliche Open-Meteo-Abfrage mit sieben Tagen. Die Zeitzone des gewählten Ortes wird berücksichtigt, und gespeicherte Vorhersagen werden anhand ihres tatsächlichen Datums zugeordnet. Damit wird nach Mitternacht kein alter Tag fälschlich als heute angezeigt. Beim ersten Online-Abruf nach dem Update wird der neue 7-Tage-Cache aufgebaut. Die Pendler-Tagwahl benötigt keinen separaten Abruf.
- IMAP-Konten, E-Mail-Ansicht und Aktualisierungsintervalle aus Version 0.3.0 bleiben unverändert.

## Neu in 0.3.0

- **To-do-Liste:** Ein kleines × neben jeder Aufgabe öffnet unmittelbar die bisherige Löschbestätigung. Bearbeiten und Abhaken bleiben unverändert.
- **Tageszeitabhängiger Gruß:** 05:00–09:59 Guten Morgen, 10:00–13:59 Guten Mittag, 14:00–18:59 Guten Nachmittag, 19:00–22:59 Guten Abend, 23:00–04:59 Gute Nacht. Die Uhrzeit des Geräts wird bei geöffneter App minütlich und beim Wiederaufnehmen aktualisiert.
- **Aktualisierungsintervalle:** getrennt für Wetter/Pendeln, Kalender/Abfall, Bitcoin, RSS/Atom und E-Mail. Wahlweise 1, 5, 10, 15, 30, 60, 120 Minuten oder nur beim Öffnen/manuell. Standard: 15/5/5/15/5 Minuten. Die Intervalle laufen nach Abschluss des jeweiligen Abrufs. Beim Öffnen, manuellem Aktualisieren und bei relevanten Einstellungsänderungen wird ebenfalls geladen. Ausgeschaltete Module werden nicht abgefragt. Keine periodischen Hintergrundabrufe; ein bereits gestarteter Netzwerkabruf kann beim Schließen noch kurz bis zum Timeout laufen.
- **E-Mail-Posteingang:** neues sortierbares Dashboard-Modul für bis zu zehn IMAP-Konten. Ungelesene Zahl (sofern vom Server geliefert), Absender, Betreff, Datum und bis zu 15 zuletzt eingegangene Nachrichten je Konto. Zunächst werden je Konto drei angezeigt; weitere können eingeblendet werden. Antippen öffnet eine reine Textvorschau, ohne HTML-WebView, externe Bilder oder Anhänge darzustellen. Nachrichten über 2 MB bzw. ohne unterstützte Textteile werden nicht als Textvorschau geöffnet; lange Texte werden gekürzt. Ein Konto kann ausfallen, ohne die anderen zu blockieren (nach Abschluss aller parallel gestarteten Abfragen); ältere Daten bleiben bis zum App-Neustart ggf. als nicht aktuell gekennzeichnet.
- **Nur lesender Zugriff:** der INBOX-Ordner wird mit READ_ONLY geöffnet; PEEK ist aktiv. DailCo löscht, verschiebt, versendet oder markiert keine Nachrichten. OAuth2/SMTP und STARTTLS werden noch nicht angeboten.

### IMAP-Konto einrichten

1. Einstellungen → E-Mail-Konten (IMAP) → Konto hinzufügen.
2. Optionalen Kontonamen (z. B. Privat), Server-Hostname des Anbieters, TLS-Port (normalerweise 993), Benutzernamen und Passwort beziehungsweise App-Passwort eintragen. Angaben beim eigenen Anbieter prüfen.
3. Verbindung testen. DailCo verbindet sich unmittelbar mit dem eingetragenen IMAP-Server.
4. Konto speichern. Das Konto wird sofort getrennt von den allgemeinen Einstellungen verschlüsselt gespeichert (Android Keystore, AES-256/GCM). Bei Bearbeitung kann das alte Passwort nur bei unveränderten Server- und Anmeldedaten beibehalten werden. Weitere Konten genauso hinzufügen.
5. Das Modul E-Mail-Posteingang ggf. aktivieren und nach Wunsch sortieren; Einstellungen speichern und zurück. Über Aktualisieren jederzeit erneut abrufen.
6. Das Entfernen eines Kontos löscht nur die lokale Konfiguration, keine Servernachrichten. Das JSON-Backup enthält keine Konten, Passwörter oder E-Mails. Bei einer Neuinstallation oder einem Gerätewechsel die Konten erneut einrichten oder ab 0.8.0 die verschlüsselte Komplettsicherung verwenden.

Für den IMAP-Zugriff werden die Android-kompatiblen Jakarta-Mail-Bibliotheken android-mail und android-activation 1.6.8 verwendet (Maven Central). TLS einschließlich Hostnamenprüfung ist zwingend; es gibt keine Option zum Akzeptieren ungültiger Zertifikate. Keine Cloud-Vermittlung durch DailCo; Passwörter werden nicht protokolliert. E-Mail-Inhalte werden nur im Arbeitsspeicher angezeigt, nicht in der öffentlichen Datencache-Datei gehalten.

## Neu in 0.2.0

- Abfallkalender: neutrale Bezeichnung in Anzeige und Einstellungen.
- Wetter: Sonnenaufgang und Sonnenuntergang am gewählten Ort in Ortszeit; Datenstand und Vorhersagedatum sind sichtbar.
- Bitcoin: per Auswahl 1 Tag, 3 Tage, 7 Tage, 1 Monat, 3 Monate und 1 Jahr. Automatisch gewählte 15-, 30-, 60-, 240- oder 1440-Minuten-Kerzen. Kursänderung über ungefähr den gewählten Zeitraum; bei zu kurzer Historie wird der Hinweis „Nur ein Teil des Zeitraums ist verfügbar“ angezeigt. Max./Min. beziehen sich auf die angezeigten Schlusskurse, nicht auf Intraperioden-Hoch/-Tief.
- To-do-Liste: bis zu 200 Aufgaben lokal erstellen, bearbeiten, abhaken, wieder öffnen und nach Bestätigung löschen. Sie ist wie andere Module frei sortier- und deaktivierbar. Änderungen werden sofort gespeichert und in Backups aufgenommen.
- Keine neue Berechtigung und kein Konto nötig.

## Erste Einrichtung in DailCo

- Einstellungen (oben) öffnen, "Wetter und Pendeln": Stadt suchen, einen konkreten Ort aus den Ergebnissen wählen, beide Pendlerzeiten im Format HH:MM hinterlegen. Die Vorhersage bezieht sich auf den Ort, nicht auf den Straßenverlauf.
- Optional Vorname, Deutsch/Englisch, System/Hell/Dunkel auswählen.
- Kalenderzugriff erteilen; im Bereich Kalender und Abfall die normalen Kalender und den vorhandenen Abfallkalender auswählen. Der Abfallkalender kann separat oder gemeinsam mit normalen Terminen angezeigt werden. Die App schreibt nicht in Kalender.
- Bitcoin ist zunächst in EUR konfiguriert; USD kann gewählt werden. Den Zeitraum direkt in der Bitcoin-Karte wählen. Kein Konto, keine Handelsfunktion.
- RSS/Atom: eigene HTTPS-Adresse, Name, optional Suchwörter und Ausschlusswörter eingeben. "Feed hinzufügen" drücken. Feed-Adressen müssen direkt auf XML/RSS/Atom verweisen, nicht nur auf die Startseite der Nachrichtenwebsite. Für jede Quelle die gewünschte maximale Nachrichtenanzahl einstellen. Nur sicher per HTTPS erreichbare Quellen werden unterstützt.
- Module mit Pfeilen sortieren und individuell aktivieren.
- Speichern und zurück. Daten werden beim Start, gemäß den eingestellten Intervallen bei geöffneter App und über Aktualisieren geladen. Beim ersten Start ist Bitcoin aktiv und ruft öffentliche Daten von Kraken ab; abschaltbar. Wetter und RSS werden erst nach Auswahl einer Quelle abgefragt.
- Nachrichten werden aus den Feeds gefiltert, je Quelle begrenzt und anschließend gemeinsam sortiert. Der Prototyp verfolgt noch keine individuellen Lesezeitpunkte.

## Datensicherung

Einstellungen → Datensicherung → Einstellungen exportieren. Zuvor geänderte Einstellungen speichern. Die JSON-Datei enthält die Dashboard-Konfiguration (Modulreihenfolge, Aktivierung, Standort, Fahrzeiten und Fahrtdauern, Kalenderzuordnung, RSS-Feeds/Filter/Artikellimits, Währung, Bitcoin-Zeitraum, To-do-Aufgaben, Einkaufsartikel und Prioritäten, Sprache, Design, Aktualisierungsintervalle). IMAP-Konten sind nicht enthalten und bleiben bei einem Import unverändert. Der Systemdateidialog bestimmt den Speicherort. Die Datei enthält persönliche Kalender-, Aufgaben- und Ortsdaten und muss entsprechend geschützt aufbewahrt werden.

Beim Import wird die Datei begrenzt, geprüft und nach expliziter Bestätigung ersetzt. Bei unbekannter Version oder ungültiger Datei ändert sich nichts. Android-Kalenderberechtigungen und externe Kalenderkonten können nicht übernommen werden. Auf einem neuen Telefon werden identisch benannte Kalender mit demselben Konto/Kontotyp automatisch wiedergefunden, andere müssen neu zugeordnet werden. Externe Termine werden nicht exportiert. IMAP-Passwörter und Kontodaten werden getrennt verschlüsselt auf dem Gerät gespeichert und nur in der optionalen passwortverschlüsselten Komplettsicherung exportiert.

## Datenquellen und Datenschutz

- Open-Meteo: https://open-meteo.com/en/docs (Wetter und Ortsuche). Die kostenlose API ist für den nichtkommerziellen Gebrauch gedacht; vor öffentlicher Verteilung/Nutzung Bedingungen prüfen.
- Kraken: https://docs.kraken.com/exchange/guides/general/historical-data (öffentliche Stundenkerzen, letzter Preis und ca. 24-Stunden-Änderung; Börsenkurs, keine Anlageempfehlung).
- IMAP: ausschließlich direkte abgerufene Posteingänge der eingerichteten Server über TLS. Keine Nachrichten an einen DailCo-Dienst.
- Android Calendar Provider: vorhandene Kalender, nur nach Nutzerfreigabe. Daten bleiben im Gerät.
- RSS/Atom: nur die vom Anwender gewählten Quellen. Kein Tracking, kein DailCo-Konto.
- Quellenabhängige Netzabfragen können IP-Adresse und gewählte Standortkoordinaten offenlegen. Erfolgreich abgerufene öffentliche Daten werden lokal gepuffert. Cached-Daten werden bei Netzfehler ausdrücklich gekennzeichnet.
- Android systemweite Cloud-Sicherung ist ausgeschaltet; eigener Datei-Export ist möglich.
- Quellen öffnen den installierten Browser. HTTPS-only; Weiterleitungen auf HTTP werden abgewiesen.

## Prototyp-Grenzen

Eine native Kotlin/Jetpack-Compose-App mit minSdk 26, compile/targetSdk 36. Für 0.8.0 noch keine APK und kein Test auf echtem Gerät. Keine periodische Hintergrundaktualisierung, keine Push-/Morgenbenachrichtigungen, kein Widget, kein eingebauter ICS-Datei-Importer und kein Paket-Modul. E-Mail ist ein lesendes Dashboard-Modul, kein vollständiger Mailclient. Der Abfallkalender muss in den lokalen Android-Kalender importiert/synchronisiert sein. Das Wetter verwendet eine stündliche Ortsprognose und Tageswerte für sieben Tage. Normale Termine sind für einen Zeitraum bis 30 Tage einstellbar, Abfalltermine werden für die nächsten 30 Tage gelesen. Die Bitcoin-Diagramme basieren auf OHLC-Kerzen passender Zeitauflösung und sind nicht tickgenau. Online-Datenquellen wurden in dieser Umgebung nicht aufgerufen. Es ist ein erster Entwicklungsstand, kein produktionsreifes Release.

## Abnahmetest (erster Schuss)

1. App startet ohne Login, keine unerwarteten Berechtigungsdialoge.
2. Eberdingen über Ortssuche einstellen; Temperatur, Regenrisiko, Wind und Fahrzeiten plausibel.
3. Einen normalen Android-Kalender und Abfallkalender auswählen, Abfallmodul separat/integriert umschalten; ganztägige Termine und Terminserien prüfen.
4. Bitcoin-Kurs EUR anzeigen; alle sechs Zeiträume auswählen, Kurve und Achsenbeschriftungen kontrollieren. Danach App neu starten: Zeitraum muss gespeichert sein.
5. Zwei persönliche RSS/Atom-Feeds hinzufügen, einen Schlagwortfilter und einen Ausschluss setzen; Artikel öffnen.
6. Die Modulreihenfolge verändern, einzelne Module ausblenden; App schließen und neu starten; alle Einstellungen müssen erhalten bleiben.
7. Exportieren, Einstellungen absichtlich ändern, gesicherte JSON importieren, Wiederherstellung bestätigen. Vergleich: Reihenfolge, Ort, Fahrzeiten, beide Kalenderzuordnungen, Feeds, Filter, Sprache, Theme, Währung.
8. Beschädigte/inkompatible JSON-Datei wählen: keine Einstellungen dürfen überschrieben werden.
9. Flugmodus aktivieren und aktualisieren: öffentliche Daten bleiben soweit vorhanden sichtbar, Cache-Hinweis erscheint; Kalender bleibt nutzbar.
10. Gerät neu starten, DailCo öffnen, Daten aktualisieren. In den Systemeinstellungen Kalenderberechtigung entziehen: App soll kontrolliert erneut um Zugriff bitten.

11. Sonnenaufgang und -untergang für den gewählten Ort prüfen.
12. Zwei Aufgaben erstellen; eine abhaken, die andere umbenennen. App neu starten; beide müssen erhalten bleiben. Abgehakte Aufgabe wieder öffnen. Eine Aufgabe löschen und bestätigen.
13. To-do-Liste, Aufgabenstatus, Bitcoin-Zeitraum und Aktualisierungsintervalle mit Schema-7-Backup sichern, Einstellungen ändern, importieren und prüfen.
14. Ein vorher exportiertes Schema-1-, Schema-2- bzw. Schema-3- oder Schema-4-Backup importieren. In Schema 1 aktuelle Aufgaben erhalten; in Schema 2 gesicherte Aufgaben übernehmen; alte Modulreihenfolge wiederherstellen und fehlende Module ergänzen.
15. In der To-do-Ansicht das × neben einer Aufgabe verwenden. Einmal abbrechen, anschließend löschen und bestätigen.
16. Mit Testkonten zwei verschiedene IMAP-Konten einrichten, Verbindung testen, beide im Dashboard prüfen. Auf dem Server kontrollieren, dass auch nach Antippen einer ungelesenen Nachricht der Gelesen-Status unverändert ist. Ein falsches Passwort bzw. eine ungültige TLS-Verbindung testen; Fehler dürfen nicht das andere Konto löschen. Konto entfernen; E-Mails am Server müssen erhalten bleiben.
17. Intervall für Bitcoin oder E-Mail auf eine Minute setzen, App geöffnet lassen und Zeitstempel beobachten. Dann auf Beim Öffnen/manuell stellen und prüfen, dass keine periodische Abfrage mehr stattfindet. App neu starten: gespeicherte Intervalle bleiben erhalten.
18. Grußtext bei jeder der fünf Umschaltzeiten einschließlich Mitternacht prüfen (Gerätezeit bzw. Emulator; automatische Zeiteinstellung nach dem Test wiederherstellen).
19. E-Mail-Konten speichern, App schließen und neu öffnen. Konten müssen erhalten bleiben; ein JSON-Export darf weder Passwörter noch IMAP-Konten enthalten.
20. Zwei RSS-Quellen mit ausreichend Nachrichten einrichten. Für eine Quelle 2, für die andere 5 Artikel wählen. Prüfen, dass jede ihre eigene Obergrenze hat (bis zu 7 eindeutige Treffer zusammen) und die Werte einen Neustart sowie Backup/Import überstehen. Schlagwörter und Ausschlussfilter müssen weiter funktionieren.
21. Pendlerwetter zwischen allen vier Tagen umschalten; Datum und beide Fahrzeiten prüfen. Die Anzeige muss ohne neuen Netzwerkabruf wechseln.
22. Wetterkarte prüfen: sieben aufeinanderfolgende Kalendertage mit Minimum, Maximum, Wetterlage und Niederschlag. Über einen Tageswechsel, ggf. im Emulator, kontrollieren, dass die Datumszuordnung stimmt. Bei fehlenden Werten muss „—“ bzw. „Keine Daten“ erscheinen.
23. Das Update über die funktionierende Version 0.3.0 installieren (nicht deinstallieren). Bestehende IMAP-Konten, Aufgaben, Feeds, Modulreihenfolge und Aktualisierungsintervalle prüfen. Der vorherige RSS-Gesamtwert muss je vorhandener Quelle übernommen werden.
24. Update über 0.4.0 installieren. Wetter-Schalter ausschalten, App schließen und neu starten; Wochenprognose muss verborgen bleiben. Wieder einschalten; Pendlerwetter und Sonnenzeiten müssen unverändert sein.
25. Mehrere Nachrichtenanbieter konfigurieren und die klare Gruppierung, individuelle Limits, Scrollindikator und die unabhängigen Scrollflächen testen. Die untere Schnellnavigation darf nicht mehr erscheinen.
26. Jede Einstellungskategorie einzeln öffnen. Zur Übersicht zurückkehren: bereits übernommene Entwürfe müssen erhalten bleiben. Nicht übernommene Feed-Änderungen bestätigen oder abbrechen; Speichern und Verwerfen kontrollieren.
27. Eigene Farbwerte ausprobieren, Vorschau und beide Vorlagen prüfen, anschließend speichern und neu starten. Alle drei Regler für jede der vier Farben prüfen; zu geringer Kontrast darf nicht gespeichert werden. Standardmodus wiederherstellen. Schema-7-Export/Import und ältere Schema-4-/Schema-5-/Schema-6-Sicherungen testen.

28. Einkaufsliste öffnen, mehrere Artikel hinzufügen, einen markieren, einen bearbeiten, einen löschen. Markierten Artikel wieder abwählen: ursprüngliche Reihenfolge prüfen. Ein-/Ausklappen und Neustart prüfen, anschließend Schema-6-Sicherung exportieren und importieren. Bei einer Testliste mit 500 Artikeln muss die Liste scrollen, der 501. Eintrag ist gesperrt.
29. Fahrtdauer getrennt ändern; Uhrzeitgrenzen, Mitternacht und unvollständige Wetterdaten prüfen. Bei 07:30–08:00 muss der Niederschlagswert für das Intervall bis 08:00 verwendet werden, bei 07:30–08:01 zusätzlich der Wert bis 09:00.
30. Mehrere Kategorien anlegen, Artikel zuordnen, Kategorie umbenennen und löschen. Markierten Artikel am Anfang abwählen: erste sichtbare Zeile bleibt oben. A–Z getrennt in allen Gruppen prüfen. Mit vielen Artikeln bis ans Listenende wischen: Dashboard darf nicht mitwandern; außerhalb der Liste muss es weiter scrollbar sein.
31. Neuen Artikel öffnen: Cursor und Tastatur automatisch prüfen. Stift antippen und Artikel ändern.
32. Beide Listen separat exportieren, Datei im Texteditor ändern, genau passende Datei importieren und bestätigen. Andere Liste und Einstellungen vergleichen. Ungültige Kategorien, falschen Sicherungstyp, Überschreitung der Limits und Abbruch testen. Komplettbackup muss weiterhin beide Listen sichern.
34. CSV beider Listen öffnen, bearbeiten und wieder importieren. Umlaute, Anführungszeichen, Semikolon im Namen, führende Nullen, leere Kategorien und Status sowie neue Kategorien prüfen. Falsche Datei, falsche Kopfzeile und Import-Abbruch testen. Andere Liste und Einstellungen müssen erhalten bleiben. JSON-Import/Export weiterhin prüfen.
33. Info-Symbole in beiden Wetterkarten und Einstellungen prüfen. Kalender-Vorschau auf 7/14/30 Tage setzen und Datum kontrollieren.

Zusätzlich enthält das Projekt JVM-Tests für Backup-Roundtrip, Schema-1- bis Schema-7-Migration, Schema-8-Roundtrip, Resttages-Niederschlag, verschlüsselte Sicherung mit falschem Passwort und Manipulationstest, kategorieweise Sortierung, getrennte JSON- und CSV-Listensicherungen, 500 Einkaufsartikel, Priorisierung, HSL-Rundreise, Pendler-Zeitintervalle, Farbvalidierung und Kontrast, Nachrichten-Gruppierung, unabhängige RSS-Obergrenzen, 7-Tage-Wetterparser, Pendlerdatumszuordnung, fehlende Wetterwerte, Grußtexte für alle 24 Stunden, ungültige Intervalle, IMAP-Eingabevalidierung, doppelte Aufgaben-IDs und alle sechs Bitcoin-Zeitfenster mit synthetischen Testdaten. Sie können aus dem Projektordner ausgeführt werden: `./gradlew testDebugUnitTest`. Diese Tests wurden hier noch nicht ausgeführt, weil die Android-Toolchain fehlt.

## Entwicklungsdaten
- Gradle 8.13, AGP 8.13.2 (API 36/36.1), Kotlin 2.2.21.
- Compose UI/Foundation 1.8.2, Material3 1.3.2, Activity Compose 1.10.1.
- Gradle Wrapper Prüfsummen: https://gradle.org/release-checksums/
- Build-Kompatibilität: https://developer.android.com/build/releases/agp-8-13-0-release-notes

### Zusätzliche Abnahmetests für 0.8.0

35. Update über 0.7.1 installieren, bestehende Konten und Listen überprüfen. Neue Notizkachel am Ende. Schalter, Farben und Reihenfolge nach Neustart kontrollieren.
36. Liste öffnen, mehrere Notizen erstellen und bearbeiten, Suchbegriffe und Löschen prüfen. To-do und Einkauf separat suchen; Markierungen und Kategorien dürfen nicht verloren gehen.
37. Zwei Wetterorte einstellen; Ortswechsel durch Wischen und Chips, Tagesverlauf horizontal, separate Schalter, Resttag inkl. Mitternacht und Pendler-Symbol prüfen. Der Pendlerort bleibt Standort 1.
38. Nachrichten nach Anbieter und global nach Datum sortieren; unbekannte Zeiten als solche kennzeichnen. Bitcoin-Kurspunkte antippen.
39. + Termin antippen und einen Testtermin im ausgewählten lokalen Kalender anlegen; nach Rückkehr in DailCo prüfen.
40. Mit Test-IMAP-Konto verschlüsselt exportieren, Datei auf Nichtlesbarkeit sensibler Daten prüfen. Falsches Passwort / Dateimanipulation / Abbruch: Einstellungen und Konten bleiben unverändert. Korrektes Passwort: Zusammenfassung und Bestätigung prüfen, auf Testgerät Einstellungen, Notizen und Konten wiederherstellen. Normales JSON darf keine IMAP-Anmeldedaten enthalten. CSV wie bisher testen.
41. Unabhängige Sicherung der bestehenden 0.7.1 behalten. Die neuen Tests in Android Studio ausführen, da die Android-Toolchain hier nicht verfügbar ist.
