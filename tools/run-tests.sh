#!/usr/bin/env bash
# Fuehrt die Tests aus, die ohne laufendes Jameica auskommen: Geruest-Pruefung (plugin.xml, Klassen, Icons, Version,
# ASCII-Quellen) und die Cash-Seite (Einlesen der Tabellen des Depot-Plugins aus einer Test-Datenbank, Uebersicht, Verlauf;
# alles mit erfundenen Daten), den Kategoriebaum.
#
# Benoetigt:
#   JAMEICA_SRC   Ordner mit dem Quellcode von https://github.com/willuhn/jameica (fuer die H2-Datenbank im Test)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
: "${JAMEICA_SRC:?JAMEICA_SRC fehlt}"

H2="$(find "$JAMEICA_SRC/lib" -name 'h2-*.jar' | head -n 1)"
[ -n "$H2" ] || { echo "h2-*.jar nicht gefunden"; exit 1; }

OUT="$ROOT/build/test-classes"
rm -rf "$OUT"; mkdir -p "$OUT"

javac -nowarn -encoding ISO-8859-1 --release 11 -cp "$H2" -d "$OUT" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/Punkt.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/DepotCashLeser.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/CashUebersicht.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/CashVerlauf.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/KontoZeile.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/CashVerteilung.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/CashAuswahl.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/SpiegelKonten.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/Ausgeblendet.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/Tabellen.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/kategorien/Kat.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/kategorien/KategorieKnoten.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/kategorien/KategorieQuelle.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/kategorien/Kategorien.java" \
  "$ROOT/test/hibiscus/bankimport/HuelleTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/CashTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/VerteilungTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/AuswahlTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/SpiegelTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/AusgeblendetTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/TabellenTest.java" \
  "$ROOT/test/hibiscus/bankimport/kategorien/KategorienTest.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/gui/HilfeText.java" \
  "$ROOT/test/hibiscus/bankimport/gui/HilfeTest.java" \
  "$ROOT/test/hibiscus/bankimport/gui/HilfeTextTest.java"

java -cp "$OUT" hibiscus.bankimport.HuelleTest "$ROOT"
java -cp "$OUT:$H2" hibiscus.bankimport.cash.CashTest
java -cp "$OUT" hibiscus.bankimport.cash.VerteilungTest
java -cp "$OUT" hibiscus.bankimport.cash.AuswahlTest
java -cp "$OUT:$H2" hibiscus.bankimport.cash.SpiegelTest
java -cp "$OUT" hibiscus.bankimport.cash.AusgeblendetTest
java -cp "$OUT:$H2" hibiscus.bankimport.cash.TabellenTest
java -cp "$OUT" hibiscus.bankimport.kategorien.KategorienTest
java -cp "$OUT" hibiscus.bankimport.gui.HilfeTextTest
java -cp "$OUT" hibiscus.bankimport.gui.HilfeTest "$ROOT/plugin/src/hibiscus/bankimport/gui"
