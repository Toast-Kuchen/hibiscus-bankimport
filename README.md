# Hibiscus-Bankimport

Plugin für [Hibiscus](https://www.willuhn.de/products/hibiscus/) (Jameica). **Stand: Version 0.12.** Neu in 0.12: Die Reiter „Übersicht“ und „Verteilung“ sind getauscht, „Übersicht“ steht jetzt vorn und ist beim Öffnen der Seite sichtbar. In 0.11: Konten in Hibiscus, in die das Depot-Plugin (ab dessen Version 0.39, Reiter „Salden in Hibiscus“) das Cash oder den Depotwert eines Brokers als Saldo schreibt, zählen bei den Offline-Konten **nicht mehr mit**: ihr Saldo ist eine Kopie dessen, was die Seite schon aus den Tabellen des Depot-Plugins liest, und stünde sonst doppelt im Cash. Gelesen wird die Tabelle `hibdepot_spiegel` des Depot-Plugins (nur gelesen); fehlt sie, bleibt alles wie bisher. Darüber steht, wie viele Konten nicht mitgezählt sind. **Reihenfolge beim Update:** zuerst Depot 0.39, dann dieses Plugin. Nicht in einem echten Jameica gesehen. In 0.10: Im Reiter **Übersicht** heißt die Spalte jetzt „Offline-Konto“ und der Text sagt nicht mehr, der Bankimport schreibe auf diese Konten (er schreibt seit 0.7 nichts). **Doppelklick auf ein Offline-Konto** öffnet seine Umsätze in Hibiscus (die Seite „Umsätze“ mit dem Konto vorgewählt), **Doppelklick auf ein Depot-Cash** öffnet die Seite des Depot-Plugins (nicht ein einzelnes Depot: die Seite nimmt das nicht entgegen; fehlt das Plugin, kommt eine Meldung in der Statuszeile). Im Reiter **Kategorien** gibt es die Knöpfe „Neue Kategorie ...“ und „In Hibiscus öffnen“; ein Doppelklick auf eine Kategorie öffnet sie ebenfalls. Angelegt und geändert wird in der Maske von Hibiscus, nicht hier (keine eigene Eingabemaske); danach „Kategorien neu einlesen“. Nicht in einem echten Jameica gesehen. In 0.9: Der Reiter **Verteilung** hat jetzt **Häkchen und Drill-Down** wie im Depot-Plugin: oben links die Torte, rechts die Liste, darunter der Verlauf des Depot-Cash. Die Liste zeigt zuerst die Gruppen „Depot-Cash“ und „Bankkonten“; Doppelklick auf eine Zeile oder Scheibe öffnet sie, „Zurück“ geht hinaus, „Alle einzeln“ zeigt alle Depots und Konten zusammen. Die Häkchen bestimmen, was die Torte und das Diagramm zeigen (die Anteile beziehen sich auf das Angehakte); ein Klick wählt eine Zeile (Scheibe herausgerückt, Linie dicker). Für Offline-Konten gibt es nur den aktuellen Saldo, keinen Verlauf (der steht im Cockpit). Die Legende neben der Torte ist durch die Liste ersetzt. In 0.8: Reiter **Kategorien** mit dem Kategoriebaum aus Hibiscus (Name, Art, Zahl der Unterkategorien), nur zur Ansicht und live aus Hibiscus gelesen, wie im Steuer-Plugin; Knopf „Kategorien neu einlesen“. Hibiscus führt den einen Baum für alle Plugins, dieses Plugin legt keine Kategorien an und ändert keine. Die Zuordnung von Buchungen und Händlern folgt später. In 0.7: Der **easyBank-Import (PDF)**, der in 0.5 und 0.6 hier stand, ist ins Plugin [hibiscus-depot](https://github.com/Toast-Kuchen/hibiscus-depot) umgezogen (ab dessen Version 0.32: Menüpunkt „Depot und Kontoimporte“ → „Importe“, Reiter „easyBank (PDF)“). Alle Importe liegen künftig dort; dieses Plugin zeigt das Cash an (die Zuordnung der Kategorien und die Händler-Merkliste folgen hier, noch nicht gebaut), auch das Cash der Karte (Saldo ihres Offline-Kontos). **Reihenfolge beim Update:** zuerst Depot 0.32, dann dieses Plugin. Die Tabelle `hibbankimport_auszug` (Merkliste schon eingetragener Auszüge aus 0.6) bleibt in der Datenbank liegen und wird vom Depot-Plugin mitgelesen. Der Menüpunkt heißt **"Banken und Depot-Cash"** und zeigt das Cash aller Depots und die Offline-Konten von Hibiscus an einer Stelle. Oben steht das **gesamte Cash** (Depot-Cash plus Offline-Konten, davon **Konten im Minus** wie eine Kreditkarte abgezogen, mit der Aufteilung darunter). Neu in 0.4: Eine Kreditkarte im Minus **bleibt im Cash** und zieht von der Summe ab; sie steht nicht in der Torte, weil eine Torte nichts Negatives zeigen kann, und die Anteile der Torte beziehen sich auf das positive Cash. Im Cockpit bleibt sie ein eigenes Konto (Kreditkarte); dort ändert sich nichts. In 0.3 neu: Reiter *Verteilung* mit einer **Torte**: ein Stück je Depot-Cash und je Offline-Konto, daneben die Legende mit Anteil und Betrag (Maus auf eine Scheibe zeigt dasselbe als Tooltip, ab der neunten Scheibe "Weitere"). Nur Konten in Euro mit Plus-Saldo kommen hinein; **Konten im Minus** (zum Beispiel eine Kreditkarte), Konten **in anderer Währung** und Konten, deren Saldo **kein Cash** ist (Wertpapierdepot, Darlehen, Bausparvertrag, Versicherung), stehen als Hinweis darüber (die Konten im Minus zählen, wie gesagt, in der Summe oben mit). Reiter *Übersicht* (Cash je Depot mit Stand, Anteil und Hinweis, die Offline-Konten mit Saldo, darunter der Verlauf des Cash) und *Gespeicherte Stände* (jeder gespeicherte Stand mit Cash, Papieren und Summe). Das Cash kommt aus den Tabellen des [Depot-Plugins](https://github.com/Toast-Kuchen/hibiscus-depot) (`hibdepot_stand`, `hibdepot_depot`), es wird **nur gelesen**; Import und Daten bleiben im Depot-Plugin. Ohne Depot-Plugin zeigt die Seite nur die Offline-Konten. Konzept und Stand: [docs/KONZEPT.md](docs/KONZEPT.md).

Wofür: Alles Cash an einer Stelle, auch das von Banken ohne brauchbare Schnittstelle (FinTS/HBCI), zum Beispiel Kreditkartenkonten, die als Offline-Konto in Hibiscus geführt werden. Deren Umsatzdateien liest das Depot-Plugin (Seite „Importe“); dieses Plugin braucht nie Zugangsdaten und schreibt nichts.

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
