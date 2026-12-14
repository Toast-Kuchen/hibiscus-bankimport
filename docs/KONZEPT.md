# Hibiscus-Bankimport: Konzept

Stand: Version 0.7 (Cash-Seite "Banken und Depot-Cash" mit Torte und Gesamtsumme; der easybank-PDF-Import ist seit Depot 0.32 im Depot-Plugin; Kategorien und Händler-Merkliste folgen hier, in diesem Plugin). Dieses Dokument beschreibt, was das Plugin werden soll. Es enthält bewusst keine persönlichen Angaben, weil das Repository öffentlich ist.

## Ziel

Umsätze von Banken, die Hibiscus nicht per FinTS abrufen kann, sollen trotzdem als echte Hibiscus-Umsätze erscheinen, damit Kategorien, Auswertungen (Hibiscus-Auswertung) und Steuer (Hibiscus-Steuer) ohne Änderung funktionieren. Erster Fall ist eine Kreditkarte, deren Online-Banking nur eine Excel-Datei anbietet. Weitere Banken kommen als zusätzliche Leser (Profile) dazu.

## Banken und Depot-Cash (ab 0.2)

Der Menüpunkt zeigt alles Cash und alle Offline-Konten an einer Stelle, damit Cash zu Cash und Depots zu Depots stehen. Das Cash der Broker (Trade Republic, Bitpanda, Interactive Brokers und Depots von Banken) liest die Seite **nur lesend** aus den gespeicherten Ständen des Depot-Plugins (Tabellen `hibdepot_stand` und `hibdepot_depot`, tolerant: fehlt die Tabelle oder die Spalte `bargeld`, steht ein Hinweis statt Zahlen). Import und Berechnung bleiben im Depot-Plugin. Die Offline-Konten kommen aus Hibiscus (Konten mit dem Merker Offline, ohne die deaktivierten). Ein Stand zählt als Kontostand: im Verlauf gilt er bis zum nächsten gespeicherten Stand.


### Verteilung und Gesamtsumme (ab 0.3)

Oben steht das gesamte Cash: das Cash der Depots (je Depot der neueste echte Abruf oder Import, nur in Euro und nur wenn es sich von den Papieren trennen lässt) plus die Salden der Offline-Konten in Euro; Konten im Minus werden abgezogen. Der Reiter *Verteilung* zeigt dieselben Stücke als Torte mit Legende. Regeln, nichts wird geschätzt oder umgerechnet: Ein Konto im Minus (zum Beispiel eine Kreditkarte) hat kein Stück der Torte, denn eine Torte kann nichts Negatives zeigen; es bleibt aber im Cash (ab 0.4): Das gesamte Cash oben zieht seinen Saldo ab, in der Aufteilung darunter steht „Konten im Minus“, und ein Hinweis nennt das Konto mit Saldo und das Cash ohne diese Konten. Die Anteile der Torte beziehen sich auf das positive Cash (ohne die Konten im Minus). Im Cockpit bleibt die Kreditkarte ein eigenes Konto. Konten in anderer Währung als Euro fehlen mit Hinweis (Umrechnung folgt). Konten, deren Saldo kein Cash ist (Wertpapierdepot, Fonds-Depot, Darlehen, Bausparvertrag, Versicherung), bleiben draußen und stehen ebenfalls im Hinweis. Saldo 0 oder ohne Saldo erscheint nirgends. Depots heißen in der Torte wie im Cockpit "<Depot> Cash".

## easybank-Kreditkarte per PDF: umgezogen

Der PDF-Import (Lesen, Kontrollen, Kontoprüfung, Konto anlegen, Umsätze eintragen, PDF ablegen) stand in 0.5 und 0.6 in diesem Plugin. Entscheidung vom 14.12.2026: Importe gehören ins Depot-Plugin („Depot und Kontoimporte“, Seite „Importe“, ein Reiter je Quelle); dieses Plugin zeigt nur das Cash an. Seit Version 0.7 ist der Import hier entfernt. Beschreibung: `docs/EASYBANK.md` im Repository hibiscus-depot. Die Tabelle `hibbankimport_auszug` bleibt liegen (nie gelöscht) und wird vom Depot-Plugin nur gelesen, damit schon eingetragene Auszüge nicht doppelt eingetragen werden.

## Aufbau (Entwurf für die Importe, jetzt im Depot-Plugin)

- **Ein Schreiber, viele Leser.** Je Bank liest ein Leser die Datei über die Spaltenüberschriften (nicht über feste Positionen) und liefert eine neutrale Buchungsliste plus Kopfdaten (Stand, Kontostand). Ein gemeinsamer Schreiber legt daraus Umsätze in einem **vom Benutzer gewählten Offline-Konto** an. Das Plugin legt keine Konten still an.
- **Offline-Konto ohne IBAN.** Hat das Offline-Konto eine IBAN und trägt ein Umsatz eines Online-Kontos genau diese IBAN als Gegenkonto, legt Hibiscus selbst eine Gegenbuchung an. Importierte Aufladungen würden dann doppelt gezählt. Deshalb Kontoart "Kreditkartenkonto" oder passend, aber ohne IBAN.
- **Wiederholbar.** Schlüssel je Buchung ist die Referenznummer der Bank. Überlappende Dateien sind unschädlich; eine vorgemerkte Buchung wird beim nächsten Import durch die abgerechnete mit gleicher Referenz ersetzt, nicht doppelt gespeichert.
- **Vorschau vor dem Schreiben.** Neu, geändert, unverändert und Hinweise werden gezeigt; geschrieben wird erst nach Bestätigung, danach folgt eine Meldung mit Zahlen.
- **Saldo.** Steht der Kontostand im Dateikopf, wird er mit der Summe der Buchungen verglichen und bei Abweichung gemeldet.

## Kategorien

Beschluss vom 14.12.2026: Die Zuordnung der Kategorien und die Händler-Merkliste gehören in dieses Plugin („Banken und Depot-Cash“), nicht in das Depot-Plugin; dort steht nur der Import, der die Buchungen ohne Kategorie schreibt. Das Plugin liest den Kategoriebaum von Hibiscus live (wie das Steuer-Plugin), merkt „Händler → Kategorie“ für alle Cash-Konten gemeinsam in einer eigenen Tabelle (Vorsilbe `hibbankimport_`) und weist die Kategorie dem Umsatz zu. Die Auswertung bleibt allein im Cockpit. Noch nicht gebaut; vor dem Bauen wird besprochen, wie die Zuordnung aussieht.

Hibiscus ordnet einen Umsatz einer Kategorie zu, wenn er fest zugeordnet ist oder das Muster der Kategorie passt. Das Plugin füllt Name des Gegenkontos und Verwendungszweck sinnvoll, damit vorhandene Muster greifen. In der Vorschau steht je Buchung eine vorgeschlagene Kategorie: aus einem passenden Muster, aus früheren Zuordnungen desselben Händlers (vom Plugin gemerkt) oder "offen" mit Auswahl aus dem Kategoriebaum. Muster in Hibiscus ändert das Plugin nur auf ausdrücklichen Wunsch.

## Grenzen

- Es liest nur lokale Dateien. Kein Netz, keine Zugangsdaten, keine Zugriffe auf Bankportale.
- Keine KI im Plugin, keine Kosten.
- Es ersetzt keine Steuersoftware und keine Buchhaltung.
- Die Oberfläche läuft nur in einem echten Jameica; die Logik hat Tests mit erfundenen Daten auf einer Speicher-Datenbank.
