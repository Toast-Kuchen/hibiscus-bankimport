package hibiscus.bankimport.easybank;

import java.util.List;

/** Der kleine Zugriff auf die Datenbank von Hibiscus, den das Plugin braucht (im Test eine H2-Datenbank). */
public interface Sql
{
  /**
   * Fuehrt eine Anweisung aus, die nichts zurueckgibt.
   * @param sql die Anweisung mit ? fuer Werte.
   * @param params die Werte.
   * @throws Exception wenn die Datenbank die Anweisung ablehnt.
   */
  void update(String sql, String... params) throws Exception;

  /**
   * Liest Zeilen.
   * @param sql die Abfrage mit ? fuer Werte.
   * @param params die Werte.
   * @return die Zeilen, jede als Feldliste.
   * @throws Exception wenn die Datenbank die Abfrage ablehnt.
   */
  List<Object[]> abfrage(String sql, String... params) throws Exception;
}
