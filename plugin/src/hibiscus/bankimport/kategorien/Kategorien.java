package hibiscus.bankimport.kategorien;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Baut aus der flachen Liste der Kategorien den Baum. Rein rechnerisch, ohne Hibiscus, damit es ohne Jameica testbar ist.
 *
 * Regeln: Eine Kategorie ohne Oberkategorie steht oben. Eine Oberkategorie, die es nicht gibt, behandelt Hibiscus wie die oberste
 * Ebene; hier ebenso. Eine Schleife in den Daten (A unter B unter A) wird an einer Stelle aufgebrochen, damit keine Kategorie
 * verloren geht. Auf jeder Ebene stehen die Kategorien alphabetisch (ohne Gross- und Kleinschreibung), bei gleichem Namen nach Kennung.
 */
public class Kategorien
{
  private Kategorien()
  {
  }

  /**
   * @param liste die gelesenen Kategorien.
   * @return die Wurzeln des Baums, alphabetisch; null in der Liste und doppelte Kennungen (die erste gilt) werden uebersprungen.
   */
  public static List<KategorieKnoten> bauen(List<Kat> liste)
  {
    Map<Integer, KategorieKnoten> knoten = new LinkedHashMap<Integer, KategorieKnoten>();
    if (liste != null)
    {
      for (Kat k : liste)
      {
        if (k != null && !knoten.containsKey(Integer.valueOf(k.getId())))
          knoten.put(Integer.valueOf(k.getId()), new KategorieKnoten(k));
      }
    }

    List<KategorieKnoten> wurzeln = new ArrayList<KategorieKnoten>();
    for (KategorieKnoten k : knoten.values())
    {
      KategorieKnoten eltern = k.getElternId() == null ? null : knoten.get(k.getElternId());
      if (eltern == null || eltern == k || fuehrtZurueck(k, eltern))
        wurzeln.add(k);
      else
        eltern.add(k);
    }

    Comparator<KategorieKnoten> nachName = new Comparator<KategorieKnoten>()
    {
      public int compare(KategorieKnoten a, KategorieKnoten b)
      {
        int c = a.getName().compareToIgnoreCase(b.getName());
        return c != 0 ? c : a.getId() - b.getId();
      }
    };
    for (KategorieKnoten k : knoten.values())
      Collections.sort(k.getKinder(), nachName);
    Collections.sort(wurzeln, nachName);
    return wurzeln;
  }

  /** Prueft, ob "kandidat" ueber seine Oberkategorien wieder zu "k" fuehrt (Schleife in den Daten). */
  private static boolean fuehrtZurueck(KategorieKnoten k, KategorieKnoten kandidat)
  {
    KategorieKnoten x = kandidat;
    for (int i = 0; i < 1000 && x != null; ++i)
    {
      if (x == k)
        return true;
      x = x.getEltern();
    }
    return false;
  }

  /**
   * @param wurzeln die Wurzeln eines Baums.
   * @return alle Knoten in Baumreihenfolge (erst die Oberkategorie, dann ihre Unterkategorien).
   */
  public static List<KategorieKnoten> alle(List<KategorieKnoten> wurzeln)
  {
    List<KategorieKnoten> result = new ArrayList<KategorieKnoten>();
    sammeln(wurzeln, result);
    return result;
  }

  private static void sammeln(List<KategorieKnoten> knoten, List<KategorieKnoten> result)
  {
    for (KategorieKnoten k : knoten)
    {
      result.add(k);
      sammeln(k.getKinder(), result);
    }
  }
}
