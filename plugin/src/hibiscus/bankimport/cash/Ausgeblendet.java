package hibiscus.bankimport.cash;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Die Offline-Konten, die der Nutzer auf der Seite "Banken und Depot-Cash" nicht sehen will, zum Beispiel eine Bargeldkasse, die von Hand
 * gefuehrt wird und nirgends importiert wird. Sie zaehlen dort nicht in Summe, Liste und Torte; in Hibiscus und im Cockpit aendert sich nichts.
 * Gemerkt wird nur die Nummer des Kontos in Hibiscus (nie der Name), je Jameica-Umgebung, also je Mandant. Die Auswahl trifft der Nutzer
 * selbst; es wird nichts am Namen geraten.
 *
 * Die Klasse rechnet nur; wohin die Nummern geschrieben werden, sagt der {@link Speicher}. So laesst sie sich ohne Jameica pruefen.
 */
public final class Ausgeblendet
{
  /** Der Ort, an dem die Nummern der ausgeblendeten Konten als Liste von Zeichenketten liegen (in der Oberflaeche: die Einstellungen von Jameica). */
  public interface Speicher
  {
    /** @return die gemerkten Werte, nie null. */
    String[] lesen();

    /** @param werte die Werte, die ab jetzt gemerkt sind; ein leeres Feld loescht die Liste. */
    void schreiben(String[] werte);
  }

  private final Speicher speicher;

  /** @param speicher wo die Nummern liegen. */
  public Ausgeblendet(Speicher speicher)
  {
    this.speicher = speicher;
  }

  /** @return die Nummern der Konten in Hibiscus, die ausgeblendet sind; Eintraege, die keine Nummer sind, und negative Nummern zaehlen nicht. */
  public Set<Integer> nummern()
  {
    Set<Integer> result = new HashSet<Integer>();
    String[] roh = this.speicher.lesen();
    if (roh == null)
      return result;
    for (String s : roh)
    {
      if (s == null)
        continue;
      try
      {
        int n = Integer.parseInt(s.trim());
        if (n >= 0)
          result.add(Integer.valueOf(n));
      }
      catch (NumberFormatException e)
      {
        // Kein Konto: der Eintrag wird ueberlesen.
      }
    }
    return result;
  }

  /**
   * Blendet ein Konto aus und merkt es.
   * @param kontoId die Nummer des Kontos in Hibiscus; negativ heisst unbekannt.
   * @return true, wenn es neu ausgeblendet wurde; false, wenn die Nummer unbekannt ist oder das Konto schon ausgeblendet war.
   */
  public boolean ausblenden(int kontoId)
  {
    if (kontoId < 0)
      return false;
    Set<Integer> alle = nummern();
    if (!alle.add(Integer.valueOf(kontoId)))
      return false;
    schreibe(alle);
    return true;
  }

  /** Zeigt alle ausgeblendeten Konten wieder und vergisst die Liste. */
  public void alleZeigen()
  {
    this.speicher.schreiben(new String[0]);
  }

  private void schreibe(Set<Integer> nummern)
  {
    List<String> werte = new ArrayList<String>();
    for (Integer n : new TreeSet<Integer>(nummern))
      werte.add(String.valueOf(n));
    this.speicher.schreiben(werte.toArray(new String[0]));
  }

  /**
   * @param konten die Offline-Konten.
   * @param nummern die Nummern der ausgeblendeten Konten, darf null sein.
   * @return die Konten ohne die ausgeblendeten, in der Reihenfolge der Eingabe. Ein Konto ohne bekannte Nummer bleibt immer.
   */
  public static List<KontoZeile> ohne(List<KontoZeile> konten, Set<Integer> nummern)
  {
    return SpiegelKonten.ohne(konten, nummern);
  }

  /**
   * @param konten die Offline-Konten.
   * @param nummern die Nummern der ausgeblendeten Konten, darf null sein.
   * @return nur die ausgeblendeten Konten unter den gegebenen, in der Reihenfolge der Eingabe (fuer den Hinweis, welche fehlen).
   */
  public static List<KontoZeile> nur(List<KontoZeile> konten, Set<Integer> nummern)
  {
    List<KontoZeile> result = new ArrayList<KontoZeile>();
    if (nummern == null)
      return result;
    for (KontoZeile k : konten)
    {
      if (k.getKontoId() >= 0 && nummern.contains(Integer.valueOf(k.getKontoId())))
        result.add(k);
    }
    return result;
  }
}
