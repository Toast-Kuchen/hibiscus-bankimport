#!/usr/bin/env bash
# Fuehrt die Tests aus, die ohne laufendes Jameica auskommen: Geruest-Pruefung (plugin.xml, Klassen, Icons, Version,
# ASCII-Quellen) und die Cash-Seite (Einlesen der Tabellen des Depot-Plugins aus einer Test-Datenbank, Uebersicht, Verlauf;
# alles mit erfundenen Daten).
#
# Benoetigt:
#   JAMEICA_SRC   Ordner mit dem Quellcode von https://github.com/willuhn/jameica (fuer die H2-Datenbank im Test)
#   HIBISCUS_SRC  Ordner mit dem Quellcode von https://github.com/willuhn/hibiscus (fuer PDFBox beim Lesen der PDF-Auszuege)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
: "${JAMEICA_SRC:?JAMEICA_SRC fehlt}"
: "${HIBISCUS_SRC:?HIBISCUS_SRC fehlt}"

H2="$(find "$JAMEICA_SRC/lib" -name 'h2-*.jar' | head -n 1)"
[ -n "$H2" ] || { echo "h2-*.jar nicht gefunden"; exit 1; }

# PDFBox (und was es braucht) liegt bei Hibiscus; das Plugin bringt keine eigene Kopie mit.
PDFBOX="$(find "$HIBISCUS_SRC/lib" \( -name 'pdfbox*.jar' -o -name 'fontbox*.jar' -o -name 'commons-logging*.jar' \) | tr '\n' ':')"
[ -n "$PDFBOX" ] || { echo "PDFBox in $HIBISCUS_SRC/lib nicht gefunden"; exit 1; }
if ! find "$HIBISCUS_SRC/lib" -name 'commons-logging*.jar' | grep -q .; then
  PDFBOX="$PDFBOX$(find "$JAMEICA_SRC/lib" -name 'commons-logging*.jar' | head -n 1 | tr '\n' ':')"
fi

OUT="$ROOT/build/test-classes"
rm -rf "$OUT"; mkdir -p "$OUT"

javac -nowarn -encoding ISO-8859-1 --release 11 -cp "$H2:$PDFBOX" -d "$OUT" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/Punkt.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/DepotCashLeser.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/CashUebersicht.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/CashVerlauf.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/KontoZeile.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/cash/CashVerteilung.java" \
  "$ROOT/test/hibiscus/bankimport/HuelleTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/CashTest.java" \
  "$ROOT/test/hibiscus/bankimport/cash/VerteilungTest.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/Buchung.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/Auszug.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/Geld.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/AuszugFehler.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/AuszugParser.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/AuszugKette.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/PdfText.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/AuszugDatei.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/KontoInhalt.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/KontoPruefung.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/KontoSuche.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/Sql.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/AuszugRegister.java" \
  "$ROOT/plugin/src/hibiscus/bankimport/easybank/Importplan.java" \
  "$ROOT/test/hibiscus/bankimport/easybank/ImportTest.java" \
  "$ROOT/test/hibiscus/bankimport/easybank/AuszugTest.java" \
  "$ROOT/test/hibiscus/bankimport/easybank/KontoTest.java" \
  "$ROOT/test/hibiscus/bankimport/gui/HilfeTest.java"

java -cp "$OUT" hibiscus.bankimport.HuelleTest "$ROOT"
java -cp "$OUT:$H2" hibiscus.bankimport.cash.CashTest
java -cp "$OUT" hibiscus.bankimport.cash.VerteilungTest
java -cp "$OUT:$PDFBOX" hibiscus.bankimport.easybank.AuszugTest
java -cp "$OUT:$PDFBOX" hibiscus.bankimport.easybank.KontoTest
java -cp "$OUT" hibiscus.bankimport.gui.HilfeTest "$ROOT/plugin/src/hibiscus/bankimport/gui"
java -cp "$OUT:$PDFBOX:$H2" hibiscus.bankimport.easybank.ImportTest
