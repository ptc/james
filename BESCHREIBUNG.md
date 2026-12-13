
## Beschreibung
Eine Android-Anwendung (Name: James), die auf Smartphones und Tablets läuft und dabei hilft, Ordner, wie z.B. Download, aufzuräumen. Modernes Material-UI design mit den entsprechenden Desing-Richtlinien und Material-UI Farben.  Die Anwendung kommt in den Android-Ordner weil Später noch eine ähnliche App für macOS angedacht ist.

## Features
1. Ein Root-Ordner kann ausgewählt werden, default ist Download
2. Die Anwendung scannt die Dateinamen und sammelt die Dateitypen nach Dateiendung.
3. Die Anwendung gruppiert Typ-ähnliche Endungen zusammen: z.B. MP3, MP4, FLAC, OPUS etc.
4. Man bekommt eine Übersicht der Endungen als Chips.
5. Man kann diese Chips n:1 Ordnern zuweisen. 
6. Beim Run werden die Dateien gemäß der Endungen auf die entsprechenden Ordner verschoben wobei bei Dateinamenkonflikten die Dateinamen for dem Suffix noch einen Counter bekommen dateiname_1, dateiname_2 etc. 

## Constraints
Testdriven und sicher entwickeln. Erstelle eine Umsetzungsplan in PLAN.md im Android-Ordner und trage dort in einer Tabelle ein, welches Features/Schritte geplant sind und ob diese bereits umgesetzt wurden. Wenn ich im Chat ein neues Feature beschreibe, wird es ebenfalls dort hinzugefügt. 
Mach Git-Commits wenn ein Feature fertig ist. Kommentiere den Quelltext so, dass ich es nachvollziehen kann. Frage im Zweifel statt selbst Annahmen zu treffen. 