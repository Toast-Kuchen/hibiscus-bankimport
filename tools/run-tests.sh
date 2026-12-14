#!/usr/bin/env bash
# Fuehrt die Tests aus, die ohne laufendes Jameica auskommen. Stand "Huelle": Geruest-Pruefung (plugin.xml,
# Klassen, Icons, Version, ASCII-Quellen). Mit dem Import kommen Tests mit erfundenen Daten dazu
# (dann wird JAMEICA_SRC wegen der H2-Datenbank gebraucht).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"

OUT="$ROOT/build/test-classes"
rm -rf "$OUT"; mkdir -p "$OUT"

javac -nowarn -encoding ISO-8859-1 --release 11 -d "$OUT" \
  "$ROOT/test/hibiscus/bankimport/HuelleTest.java"

java -cp "$OUT" hibiscus.bankimport.HuelleTest "$ROOT"
