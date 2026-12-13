# Umsetzungsplan: James (Android-App zum Aufräumen von Ordnern)

## Projektziel
„James" ist eine native Android-App (Smartphones und Tablets), die hilft, Ordner wie z. B. den Download-Ordner aufzuräumen: Dateien werden anhand ihrer Endungen gruppiert, Endungs-Gruppen können Ordnern zugewiesen werden, und auf „Run" werden die Dateien in die Zielordner verschoben (mit Counter-Suffix bei Namenskonflikten).

## Tech-Stack (Annahme, siehe Offene Fragen)
- **Sprache:** Kotlin
- **UI:** Jetpack Compose mit Material 3 (Farben, Komponenten, Design-Richtlinien gemäß Material Design)
- **Architektur:** MVVM (ViewModel + StateFlow), Clean-Architecture-Schichten: data / domain / presentation
- **Persistenz:** DataStore (Preferences) für den Root-Ordner und die Chip→Ordner-Zuweisungen
- **Dateizugriff:** Storage Access Framework (SAF) via `ActivityResultContracts.OpenDocumentTree` — damit funktioniert die App ohne Broad-Storage-Rechte auch unter Android 11+
- **Min SDK:** 26 (Android 8.0), Target SDK: aktuellstes Release
- **Tests:** JUnit 5 + MockK (Unit-Tests), Compose UI-Tests für Screens

## Feature-/Schritt-Tabelle

| # | Feature / Schritt | Beschreibung | Status |
|---|-------------------|--------------|--------|
| 1 | Projekt-Setup | Gradle-Projekt (Kotlin, Compose, Material 3, DataStore, Test-Abhängigkeiten), Package-Struktur, CI-lose Basis | Erledigt (commit) |
| 2 | Domain-Modell | Reine Kotlin-Modelle: `FileEntry`, `FolderAssignment` + Endungs-Logik (`fileExtension`, unit-getestet) | Erledigt (commit) |
| 3 | Datei-Scan (Domain + Data) | SAF-Scanner (rekursiv, Zielordner ausgenommen) + Chip-Gruppierung nach Endung (Unit-getestet) | Erledigt (commit) |
| 4 | Endungs-Chips | Ein Chip pro gefundener Endung (keine automatische Typ-Gruppierung/Kategorien); Gruppierung erfolgt manuell durch den Nutzer | Erledigt (in Schritt 3 umgesetzt: `ExtensionChip` + `groupByExtension`) |
| 5 | Persistenz der Zuweisungen | DataStore: Root-Ordner + Chip→Ordner-Mapping speichern/laden (Codec unit-getestet) | Erledigt (commit) |
| 6 | UI: Root-Ordner wählen | Default = Download (SAF-Picker startet in Download); Ordnerwahl via SAF DocumentTree | Erledigt (commit) |
| 7 | UI: Chip-Übersicht | Ein Chip pro Endung als Material-3-FilterChip mit Dateianzahl | Erledigt (commit) |
| 8 | UI: Chip → Ordner zuweisen | Multi-Select mehrerer Endungs-Chips, gemeinsame n:1-Zuweisung zu einem Zielordner; Zuweisungen löschbar | Erledigt (commit) |
| 9 | Run: Dateien verschieben | Planer mit Counter-Suffix `_1`, `_2` (unit-getestet) + SAF-Ausführung (kopieren & Quelle löschen) | Erledigt (commit) |
| 10 | UI: Fortschritt & Ergebnis | Fortschrittsbalken während des Runs, Abschlussmeldung | Erledigt (commit) |
| 11 | Direktzugriff statt SAF-Picker | „Zugriff auf alle Dateien" (MANAGE_EXTERNAL_STORAGE) mit Berechtigungs-Button; Root default = Download ohne Picker; SAF-Code entfernt, Scanner/Mover auf java.io.File (mit echten FS-Unit-Tests) | Erledigt (commit) |
| 12 | App-Icon | Eigenes Icon (lila Verlauf + „J"), alle Dichten, Generator-Skript unter .tools/make_icon.py | Erledigt (commit) |
| 13 | Bunte Chips | Farbe pro Endung (deterministisch aus Hash, Material-Palette) | Erledigt (commit) |
| 14 | Ordner-Auswahl ohne Textfeld | In-App-Ordnerbrowser (Liste, Navigation, „Diesen Ordner verwenden") statt Textfeld | Erledigt (commit) |
| 15 | Drag & Drop Chips → Ordner | Chips per Drag auf Unterordner-Zeilen ziehen (eigene Pointer-Gesten, Ghost + Highlight + Hit-Test) | Erledigt (commit) |
| 16 | Unterordner-Liste + neuer Ordner | Unterordner des Root als Drop-Ziele (werden beim App-Start geladen); „Neu"-Button legt Ordner im Root an | Erledigt (commit) |
| 17 | Zielordner frei wählbar | „Anderer Ordner…" öffnet Browser eine Ebene über dem Root – Ordner auf Download-Ebene oder ganz woanders als Drop-Ziel | Erledigt (commit) |
| 18 | Zweispalten-Layout + Auto-Scroll | Ordnerliste als eigene rechte Spalte (LazyColumn); beim Drag nahe am oberen/unteren Rand auto-scrollt die Liste | Erledigt (commit) |
| 19 | UI-Redesign | Settings-Dialog (Zahnrad: Root-Wahl + Berechtigung), Run als feste Bottom-Bar mit Fortschritt, Check-Icon auf zugewiesenen Chips, konsistentes 8/12-dp-Spacing, Ellipsis-Texte | Erledigt (commit) |
| 20 | Scroll-Fix + M3-Polish | Chip-Drag erst nach Long-Press (vertical scroll in Chip-Liste wieder möglich), Scan als FilledTonalButton, Ordnerliste mit surfaceContainer-Hintergrund abgesetzt | Erledigt (commit) |
| 21 | Datums-Präfix beim Verschieben | Zieldateien erhalten „yyyy-MM-dd_“ vom Erstellungsdatum (NIO creationTime, Fallback lastModified); Konflikt-Counter Dahinter: „2024-05-01_foto_1.jpg“ | Erledigt (commit) |
| 22 | Zuweisungs-Darstellung | Jede Zuweisung als Karte: Ordnername + Pfad, darunter die Suffixe als bunte Chips (Farbe wie Endungs-Chip) mit Check-Icon | Erledigt (commit) |
| 23 | Einkommunen-Layout | Oben Endungs-Chips volle Breite, darunter Ordnerliste volle Breite mit zugewiesenen Suffix-Chips in der Zeile unter dem Ordnernamen; Auto-Scroll am Bildschirmrand beim Drag | Erledigt (commit) |
| 24 | Datei-Anzahl pro Ordner + gestaffelter Scroll | Ordnerzeile zeigt Datei-Anzahl als Badge („12 Dateien“); Auto-Scroll mit kubischer Geschwindigkeitskennlinie | Erledigt (commit) |
| 25 | Auto-Scan + Menü | Scan automatisch beim App-Start und nach Root-Wechsel; manuell per Button (Overflow-Menü später entfernt) | Erledigt (commit) |
| 26 | Responsives Layout | Telefon: Chips oben als fixierte Horizontal-Zeile, Ordnerliste scrollt darunter; Tablet (≥600 dp): Chips links, Ordnerliste rechts scrollbar, getrennt durch VerticalDivider | Erledigt (commit) |
| 27 | Aufklappbare Ordner mit sticky Header | Klick auf Ordnernamen klappt Datei-Liste des Ordners auf/zu (Pfeil-Icon); aufgeklappter Header bleibt beim Scrollen oben sticky bis zum nächsten Ordner; eingeklappte Ordner sind nicht sticky; Dateizeilen mit Icon, Name und Größe | Erledigt (commit) |
| 28 | Sticky kompakte Chip-Zeile (Telefon) + Header-Hintergrund | Telefon: eine gemeinsame scrollbare Liste, nur die Chip-Zeile ist sticky – am Listenanfang vollständig umbrechend, beim Scrollen kompakt (eine horizontal scrollbare Zeile); sticky Ordner-Header und Chip-Zeile mit eigenem Hintergrund (keine durchscheinenden Dateien); Dateizeilen nicht eingerückt | Erledigt (commit) |
| 29 | Scan als Header-Symbol + Run-Bestätigung | „Scan starten“ als Refresh-Icon in der TopAppBar neben dem Einstellungs-Zahnrad (großer Button entfällt); vor dem Run erscheint ein Bestätigungsdialog mit Anzahl der betroffenen Dateien | Erledigt (commit) |
| 30 | Chip-Zeile: Titel nur einmal, weiches Collapse | Titel „Endungen …“ erscheint nur einmal ( kommt aus ChipsContent); Ein-/Ausklappen der Chip-Zeile beim Scrollen animiert (animateContentSize) statt abrupt | Erledigt (commit) |
| 31 | Verzögertes Collapse + kompakterer oberer Bereich | Chip-Zeile klappt erst ein, wenn das oberste Ordner-Element oben erreicht ist (Schwelle = gemessene volle Header-Höhe); leerer Info-Block (Berechtigung/Scan) wird nicht gerendert, wenn nichts anzuzeigen ist – kein Leerraum unter dem App-Header | Erledigt (commit) |
| 32 | Bilingual (EN default, DE) + Doku | Alle UI-Texte in String-Ressourcen: values = Englisch (Default), values-de = Deutsch; README mit Story-Einstieg, englischer Guide (GUIDE.md) und Build-Hinweis am Ende | Erledigt (commit) |
| 33 | Ordner im Dateimanager öffnen | Open-in-new-Icon im Ordner-Header öffnet den Ordner direkt im Ordner: externe Speicherpfade über DocumentsContract-URI („primary:…“), sonst FileProvider-Fallback mit Chooser | Erledigt (commit) |
| 34 | Darkmode (System/Hell/Dunkel) | ThemeMode im DataStore persistiert; Toggle-Chips in den Einstellungen; JamesTheme mit darkColorScheme, MainActivity koppelt State an Theme | Erledigt (commit) |
| 35 | Datei-Anzahl nach Run sofort aktualisieren | run() lädt nach dem Verschieben refreshRootFolders() (Badges) und die Dateilisten aller aufgeklappten Ordner neu – kein Neustart mehr nötig | Erledigt (commit) |
| 36 | `.james`-Config im Root-Ordner | Zuweisungen werden als menschenlesbare `.james`-Datei (Zeilen: `Pfad;ext1,ext2`) im Root geschrieben und beim Start/Root-Wechsel wieder eingelesen (App-Verlust → Config wieder da); Scanner überspringt die Datei | Erledigt (commit) |
| 37 | `.james`-Config per Schalter deaktivierbar | Einstellung „.james-Datei schreiben" (Switch, Default: an) im Settings-Dialog, persistiert im DataStore; beim Deaktivieren wird die Datei entfernt, beim Aktivieren sofort neu geschrieben | Erledigt (commit) |

## Teststrategie (testgetrieben)
- Jede Domain-Logik (Scan, Gruppierung, Konflikt-Counter) erhält zuerst Unit-Tests, dann Implementierung (Red → Green).
- Compose-UI-Tests für die Kernflüsse (Ordner wählen, Chips anzeigen, zuweisen, Run starten).
- Keine Dateisystem-Operationen in Unit-Tests; Datei-Repo wird gemockt bzw. über ein Interface abstrahiert.

## Offene Fragen (vor Implementierungsstart zu klären)
1. Native Kotlin/Compose ist gesetzt — oder soll es z. B. Flutter/Kotlin Multiplatform sein?
    2. Antwort: Keine Multiplatform
2. Sollen die Endungs-Gruppen (MP3+MP4+FLAC+OPUS etc.) hart kodiert oder vom Nutzer editierbar sein?
    3. Übliche Endungen werden aus dem vorhandenen Dateinamen erzeugt. Man kann aber auch selbst weche erstellen.
3. Sollen Unterordner des Root-Ordners rekursiv durchsucht oder nur die oberste Ebene gescannt werden?
    4. Antwort: ja rekursiv aber nicht in den Ordner, die einem Suffix zugewiesen sind. 
4. Sollen beim Run auch Dateien ohne zugewiesenen Chip im Root-Ordner liegen bleiben (Default-Verhalten)? Antwort: ja, sie bleiben da.

## Klärungen (nachträglich präzisiert)
- Zu Frage 2: Es gibt **keine** automatischen Kategorien (z. B. kein „Audio“-Chip für mp3/flac/opus). Es wird pro gefundener Endung ein eigener Chip angezeigt. Eine „Gruppierung“ entsteht ausschließlich manuell: Der Nutzer wählt mehrere Endungs-Chips per Multi-Select aus und weist sie gemeinsam einem Ordner zu (n:1).
