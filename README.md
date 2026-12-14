# Hibiscus-Bankimport

Plugin für [Hibiscus](https://www.willuhn.de/products/hibiscus/) (Jameica). **Stand: Version 0.6.** Neu in 0.6: Der Knopf **"Umsätze eintragen"** auf der Seite "easyBank-Import (PDF)" schreibt die Buchungen der gewählten PDFs als Umsätze in ein Offline-Konto von Hibiscus (die gewählte Zeile im Reiter *Konten*, sonst das einzige passende Konto). Vorher rechnet das Plugin einen Plan und trägt **nichts** ein, wenn etwas nicht stimmt: ein Auszug mit falscher Kontrollsumme oder unverstandener Zeile, ein fehlender oder überlappender Monat, ein Konto, dessen Saldo nicht an den Alten Saldo anschließt oder das schon Umsätze im Zeitraum hat. Schon eingetragene Auszüge (Konto plus Abrechnungszeitraum, gemerkt in der Tabelle `hibbankimport_auszug`) werden übersprungen. Geschrieben wird in einer Transaktion; danach muss der Saldo des Kontos dem Neuen Saldo des letzten Auszugs entsprechen. Anschließend werden die PDFs wie Kontoauszüge von Hibiscus abgelegt (schlägt das fehl, bleiben die Umsätze eingetragen). Kategorien und die Händler-Merkliste folgen. In 0.5 neu: Unter dem Menüpunkt gibt es **"easyBank-Import (PDF)"**. Dort wählst du die monatlichen PDF-Kontoauszüge der easybank-Kreditkarte; das Plugin liest sie mit dem PDF-Leser von Hibiscus, rechnet die Summen nach (Alter Saldo plus Buchungen gleich Neuer Saldo, Kreditrahmen), prüft, ob die Monate lückenlos aneinander anschließen, und zeigt alle Buchungen mit Fremdwährung und Kurs. Der Reiter *Konten* zeigt die Offline-Konten von Hibiscus mit Saldo, Zahl und Zeitraum der Umsätze und sagt je Konto, ob es zu den PDFs passt. Findet das Plugin kein passendes Konto, wird der Knopf **"Konto anlegen"** aktiv; er fragt vorher nach und legt ein Kreditkartenkonto ohne IBAN an. Umsätze schreibt diese Version noch nicht (folgt in 0.6). Der Menüpunkt heißt **"Banken und Depot-Cash"** und zeigt das Cash aller Depots und die Offline-Konten von Hibiscus an einer Stelle. Oben steht das **gesamte Cash** (Depot-Cash plus Offline-Konten, davon **Konten im Minus** wie eine Kreditkarte abgezogen, mit der Aufteilung darunter). Neu in 0.4: Eine Kreditkarte im Minus **bleibt im Cash** und zieht von der Summe ab; sie steht nicht in der Torte, weil eine Torte nichts Negatives zeigen kann, und die Anteile der Torte beziehen sich auf das positive Cash. Im Cockpit bleibt sie ein eigenes Konto (Kreditkarte); dort ändert sich nichts. In 0.3 neu: Reiter *Verteilung* mit einer **Torte**: ein Stück je Depot-Cash und je Offline-Konto, daneben die Legende mit Anteil und Betrag (Maus auf eine Scheibe zeigt dasselbe als Tooltip, ab der neunten Scheibe "Weitere"). Nur Konten in Euro mit Plus-Saldo kommen hinein; **Konten im Minus** (zum Beispiel eine Kreditkarte), Konten **in anderer Währung** und Konten, deren Saldo **kein Cash** ist (Wertpapierdepot, Darlehen, Bausparvertrag, Versicherung), stehen als Hinweis darüber (die Konten im Minus zählen, wie gesagt, in der Summe oben mit). Reiter *Übersicht* (Cash je Depot mit Stand, Anteil und Hinweis, die Offline-Konten mit Saldo, darunter der Verlauf des Cash) und *Gespeicherte Stände* (jeder gespeicherte Stand mit Cash, Papieren und Summe). Das Cash kommt aus den Tabellen des [Depot-Plugins](https://github.com/Toast-Kuchen/hibiscus-depot) (`hibdepot_stand`, `hibdepot_depot`), es wird **nur gelesen**; Import und Daten bleiben im Depot-Plugin. Ohne Depot-Plugin zeigt die Seite nur die Offline-Konten. Der Import von Umsatzdateien (zuerst die easybank-Kreditkarte) folgt (siehe [docs/KONZEPT.md](docs/KONZEPT.md)).

Wofür: Banken ohne brauchbare Schnittstelle (FinTS/HBCI), zum Beispiel Kreditkartenkonten, lassen sich nicht über Hibiscus abrufen. Das Plugin liest deren Umsatzdateien (Excel, CSV) und legt die Buchungen als Umsätze auf einem Offline-Konto in Hibiscus an. Kategorien, Auswertung und Steuer behandeln sie dann wie jeden anderen Umsatz. Das Plugin braucht nie Zugangsdaten der Bank, es liest nur eine Datei.

## Installation

In Jameica unter "Datei > Einstellungen > Plugins > Repositories" diese Adresse eintragen (sie enthält auch Hibiscus-Auswertung, Hibiscus-Depot und Hibiscus-Steuer):

```
https://toast-kuchen.github.io/hibiscus-auswertung
```

Danach erscheint das Plugin unter "Verfügbare Plugins". Es gibt auch eine eigene Adresse nur für dieses Plugin: `https://toast-kuchen.github.io/hibiscus-bankimport`. Voraussetzung: Jameica 2.12 oder neuer mit Hibiscus 2.12 oder neuer.

Updates: Jameica, Plugin-Fenster, Reiter "Updates". Das Plugin ist signiert; beim ersten Mal fragt Jameica nach dem Herausgeber-Zertifikat (Fingerabdruck vergleichen), siehe [docs/SIGNIEREN.md](docs/SIGNIEREN.md).

## Bauen und testen

Das Plugin wird bei jedem Push auf `main` von einer GitHub-Aktion gebaut und über GitHub Pages veröffentlicht (einmalig nötig: Einstellungen > Pages > Source "GitHub Actions"). Lokal:

```
git clone --depth 1 https://github.com/willuhn/jameica.git
git clone --depth 1 https://github.com/willuhn/hibiscus.git
tools/run-tests.sh
JAMEICA_SRC=../jameica HIBISCUS_SRC=../hibiscus VERSION=0.1.0 tools/build-plugin.sh
```

Das Ergebnis liegt in `build/site`. Die Version ergibt sich aus `plugin/VERSION` plus der Laufnummer der Aktion.

## Regeln für dieses Repository

- Es ist öffentlich: nur Code und **erfundene** Beispieldaten, nie echte Konto-, Karten-, Betrags- oder Händlerdaten.
- Java-Quelltexte nur ASCII (Umlaute als `\uXXXX`); `tools/run-tests.sh` prüft das.
- Der private Signierschlüssel kommt nie ins Repository (`signing/*.key` steht in `.gitignore`).

Lizenz: GPL v2.
