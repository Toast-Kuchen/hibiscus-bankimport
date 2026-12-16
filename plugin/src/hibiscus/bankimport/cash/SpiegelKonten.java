package hibiscus.bankimport.cash;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Die Konten in Hibiscus, in die das Depot-Plugin die Werte der Broker (Cash und Depotwert) als Saldo schreibt ("Spiegel"). Ihr Saldo ist
 * eine Kopie von Werten, die diese Seite schon aus den Tabellen des Depot-Plugins liest; wuerden die Konten bei den Offline-Konten noch
 * einmal gezaehlt, stuende das Cash doppelt in der Summe. Deshalb bleiben sie hier weg. Es wird nur gelesen, nichts geschrieben.
 *
 * Die Zuordnung steht in der Tabelle "hibdepot_spiegel" des Depot-Plugins (Spalte konto_id). Gibt es die Tabelle nicht (Depot-Plugin alt oder
 * nicht installiert), gibt es auch keine Spiegel-Konten, und nichts wird weggelassen.
 */
public final class SpiegelKonten
{
  private SpiegelKonten()
  {
  }

  /**
   * @param abfrage die Datenbankabfrage.
   * @return die Nummern der Konten in Hibiscus, die ein Spiegel sind; leer, wenn die Tabelle fehlt oder nicht lesbar ist.
   */
  public static Set<Integer> lese(DepotCashLeser.Abfrage abfrage)
  {
    Set<Integer> result = new HashSet<Integer>();
    // Die Tabelle gibt es erst, wenn die Seiten des Depot-Plugins einmal offen waren. Vorher nachsehen: ein gescheiterter Befehl
    // wird von Jameica als Fehler protokolliert und verhindert die automatische Sicherung beim Beenden.
    if (!Tabellen.tabelleDa(abfrage, "hibdepot_spiegel"))
      return result;
    try
    {
      for (Object[] z : abfrage.zeilen("select konto_id from hibdepot_spiegel"))
      {
        if (z.length > 0 && z[0] instanceof Number)
          result.add(Integer.valueOf(((Number) z[0]).intValue()));
      }
    }
    catch (Exception e)
    {
      // Keine Tabelle: dann gibt es keine Spiegel-Konten.
      return new HashSet<Integer>();
    }
    return result;
  }

  /**
   * @param konten die Offline-Konten.
   * @param spiegel die Nummern der Spiegel-Konten, darf null sein.
   * @return die Konten ohne die Spiegel-Konten, in der Reihenfolge der Eingabe.
   */
  public static List<KontoZeile> ohne(List<KontoZeile> konten, Set<Integer> spiegel)
  {
    List<KontoZeile> result = new ArrayList<KontoZeile>();
    for (KontoZeile k : konten)
    {
      if (spiegel != null && spiegel.contains(Integer.valueOf(k.getKontoId())))
        continue;
      result.add(k);
    }
    return result;
  }
}
