# Hibiscus-Bankimport: Konzept

Stand: Version 0.6 (Cash-Seite "Banken und Depot-Cash" mit Torte und Gesamtsumme; PDF-Leser, Kontoprüfung und Eintragen der Umsätze für die easybank-Kreditkarte sind da; Kategorien und Händler-Merkliste folgen). Dieses Dokument beschreibt, was das Plugin werden soll. Es enthält bewusst keine persönlichen Angaben, weil das Repository öffentlich ist.

## Ziel

Umsätze von Banken, die Hibiscus nicht per FinTS abrufen kann, sollen trotzdem als echte Hibiscus-Umsätze erscheinen, damit Kategorien, Auswertungen (Hibiscus-Auswertung) und Steuer (Hibiscus-Steuer) ohne Änderung funktionieren. Erster Fall ist eine Kreditkarte, deren Online-Banking nur eine Excel-Datei anbietet. Weitere Banken kommen als zusätzliche Leser (Profile) dazu.

## Banken und Depot-Cash (ab 0.2)

Der Menüpunkt zeigt alles Cash und alle Offline-Konten an einer Stelle, damit Cash zu Cash und Depots zu Depots stehen. Das Cash der Broker (Trade Republic, Bitpanda, Interactive Brokers und Depots von Banken) liest die Seite **nur lesend** aus den gespeicherten Ständen des Depot-Plugins (Tabellen `hibdepot_stand` und `hibdepot_depot`, tolerant: fehlt die Tabelle oder die Spalte `bargeld`, steht ein Hinweis statt Zahlen). Import und Berechnung bleiben im Depot-Plugin. Die Offline-Konten kommen aus Hibiscus (Konten mit dem Merker Offline, ohne die deaktivierten). Ein Stand zählt als Kontostand: im Verlauf gilt er bis zum nächsten gespeicherten Stand.


### Verteilung und Gesamtsumme (ab 0.3)

Oben steht das gesamte Cash: das Cash der Depots (je Depot der neueste echte Abruf oder Import, nur in Euro und nur wenn es sich von den Papieren trennen lässt) plus die Salden der Offline-Konten in Euro; Konten im Minus werden abgezogen. Der Reiter *Verteilung* zeigt dieselben Stücke als Torte mit Legende. Regeln, nichts wird geschätzt oder umgerechnet: Ein Konto im Minus (zum Beispiel eine Kreditkarte) hat kein Stück der Torte, denn eine Torte kann nichts Negatives zeigen; es bleibt aber im Cash (ab 0.4): Das gesamte Cash oben zieht seinen Saldo ab, in der Aufteilung darunter steht „Konten im Minus“, und ein Hinweis nennt das Konto mit Saldo und das Cash ohne diese Konten. Die Anteile der Torte beziehen sich auf das positive Cash (ohne die Konten im Minus). Im Cockpit bleibt die Kreditkarte ein eigenes Konto. Konten in anderer Währung als Euro fehlen mit Hinweis (Umrechnung folgt). Konten, deren Saldo kein Cash ist (Wertpapierdepot, Fonds-Depot, Darlehen, Bausparvertrag, Versicherung), bleiben draußen und stehen ebenfalls im Hinweis. Saldo 0 oder ohne Saldo erscheint nirgends. Depots heißen in der Torte wie im Cockpit "<Depot> Cash".

## easybank-Kreditkarte per PDF (ab 0.5)

Die Bank bietet monatlich einen PDF-Kontoauszug mit echtem Text. Das Plugin liest ihn mit dem PDF-Leser (PDFBox), den Hibiscus selbst mitbringt; es bringt keine eigene Kopie mit. Gelesen wird nur der Bereich zwischen "Alter Saldo vom" und "Neuer Saldo am"; der Abschnitt "Zahlplan" dahinter wiederholt Umsätze und bleibt draußen. Jede Zeile wird erkannt (Kartenbuchung mit Land und Kartennetz, Fremdwährung mit Originalbetrag und Kurs, Erstattung, Aufladung unter "Sonstige Umsätze"); was nicht erkannt wird, steht als Hinweis da. Sicherheitsnetz sind die Kontrollen: Alter Saldo plus Summe der Buchungen muss den Neuen Saldo ergeben, Kreditrahmen plus Neuer Saldo den Verfügungsrahmen, und mehrere Auszüge müssen lückenlos und überschneidungsfrei aneinander anschließen (Neuer Saldo gleich folgender Alter Saldo). Ein Auszug mit unstimmiger Kontrolle wird gezeigt, aber markiert.

Das Plugin sucht unter den Offline-Konten das passende (gleiche Kontonummer, Endung der IBAN oder "easy" im Namen) und bewertet jedes Konto: leer, schließt der Saldo an den Alten Saldo an, stehen die Umsätze vielleicht schon drin. Findet es keines, wird der Knopf "Konto anlegen" aktiv; er fragt nach und legt ein Kreditkartenkonto ohne IBAN an, mit Kontonummer und Bankleitzahl aus dem PDF. Nichts geschieht ohne Rückfrage, und die PDFs werden nur gelesen.

### Eintragen (ab 0.6)

Der Plan (`Importplan`) rechnet vor dem Schreiben alles durch und sperrt bei jedem Zweifel: nicht bestandene Kontrollen, unbekannte Zeilen, Lücken, Überschneidungen, ein Konto, dessen Saldo nicht an den Alten Saldo des ersten neuen Auszugs anschließt (ein leeres Konto darf Saldo 0,00 oder genau diesen Alten Saldo haben; ein fremder Saldo wird nicht überschrieben), oder ein schon eingetragener Auszug nach einem noch nicht eingetragenen. Schlüssel gegen Doppelbuchungen ist der Auszug als Ganzes (Konto plus Abrechnungszeitraum) in der Tabelle `hibbankimport_auszug`; es gibt keine Referenznummern im PDF. Ein Umsatz bekommt: Datum = Belegdatum, Valuta = Buchungsdatum, Gegenkonto-Name = Händler mit Ort und Land, Verwendungszweck = Original und Kurs bei Fremdwährung (sonst Kartennetz oder "Gutschrift Überweisung"), Art = Kartenzahlung, Erstattung oder Aufladung, dazu den Saldo nach dem Umsatz. Vor dem Schreiben wird alles frisch aus Hibiscus gelesen und neu gerechnet; geschrieben wird in einer Transaktion (bei einem Fehler bleibt nichts zurück). Nach dem Schreiben wird der Kontosaldo frisch aus der Datenbank gelesen und muss der Neue Saldo des letzten Auszugs sein, sonst wird er darauf gestellt und das gemeldet. Die PDFs werden danach über die Kontoauszugs-Ablage von Hibiscus gespeichert (Format PDF, Jahr und Monat des Zeitraumsendes); ein Fehler dort macht das Eintragen nicht rückgängig. Kategorien vergibt das Plugin in 0.6 nicht; vorhandene Muster in Hibiscus greifen über Name und Verwendungszweck.

## Aufbau

- **Ein Schreiber, viele Leser.** Je Bank liest ein Leser die Datei über die Spaltenüberschriften (nicht über feste Positionen) und liefert eine neutrale Buchungsliste plus Kopfdaten (Stand, Kontostand). Ein gemeinsamer Schreiber legt daraus Umsätze in einem **vom Benutzer gewählten Offline-Konto** an. Das Plugin legt keine Konten still an.
- **Offline-Konto ohne IBAN.** Hat das Offline-Konto eine IBAN und trägt ein Umsatz eines Online-Kontos genau diese IBAN als Gegenkonto, legt Hibiscus selbst eine Gegenbuchung an. Importierte Aufladungen würden dann doppelt gezählt. Deshalb Kontoart "Kreditkartenkonto" oder passend, aber ohne IBAN.
- **Wiederholbar.** Schlüssel je Buchung ist die Referenznummer der Bank. Überlappende Dateien sind unschädlich; eine vorgemerkte Buchung wird beim nächsten Import durch die abgerechnete mit gleicher Referenz ersetzt, nicht doppelt gespeichert.
- **Vorschau vor dem Schreiben.** Neu, geändert, unverändert und Hinweise werden gezeigt; geschrieben wird erst nach Bestätigung, danach folgt eine Meldung mit Zahlen.
- **Saldo.** Steht der Kontostand im Dateikopf, wird er mit der Summe der Buchungen verglichen und bei Abweichung gemeldet.

## Kategorien

Hibiscus ordnet einen Umsatz einer Kategorie zu, wenn er fest zugeordnet ist oder das Muster der Kategorie passt. Das Plugin füllt Name des Gegenkontos und Verwendungszweck sinnvoll, damit vorhandene Muster greifen. In der Vorschau steht je Buchung eine vorgeschlagene Kategorie: aus einem passenden Muster, aus früheren Zuordnungen desselben Händlers (vom Plugin gemerkt) oder "offen" mit Auswahl aus dem Kategoriebaum. Muster in Hibiscus ändert das Plugin nur auf ausdrücklichen Wunsch.

## Grenzen

- Es liest nur lokale Dateien. Kein Netz, keine Zugangsdaten, keine Zugriffe auf Bankportale.
- Keine KI im Plugin, keine Kosten.
- Es ersetzt keine Steuersoftware und keine Buchhaltung.
- Die Oberfläche läuft nur in einem echten Jameica; die Logik hat Tests mit erfundenen Daten auf einer Speicher-Datenbank.
