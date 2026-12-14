package hibiscus.bankimport.kategorien;

import java.util.ArrayList;
import java.util.List;

/**
 * Ein Knoten im Kategoriebaum: eine Kategorie aus Hibiscus mit ihren Unterkategorien. Der Baum wird von {@link Kategorien}
 * aufgebaut.
 */
public class KategorieKnoten
{
  private final int id;
  private final String name;
  private final Integer elternId;
  private final int typ;
  private KategorieKnoten eltern;
  private final List<KategorieKnoten> kinder = new ArrayList<KategorieKnoten>();

  /**
   * @param kat die gelesene Kategorie.
   */
  public KategorieKnoten(Kat kat)
  {
    this.id = kat.getId();
    this.name = kat.getName();
    this.elternId = kat.getElternId();
    this.typ = kat.getTyp();
  }

  /** @return die Kennung in Hibiscus. */
  public int getId()
  {
    return this.id;
  }

  /** @return der Name. */
  public String getName()
  {
    return this.name;
  }

  /** @return die Kennung der Oberkategorie laut Hibiscus oder null. */
  public Integer getElternId()
  {
    return this.elternId;
  }

  /** @return die Oberkategorie im Baum oder null auf oberster Ebene. */
  public KategorieKnoten getEltern()
  {
    return this.eltern;
  }

  /** @return die Unterkategorien im Baum, alphabetisch. */
  public List<KategorieKnoten> getKinder()
  {
    return this.kinder;
  }

  /**
   * Haengt einen Knoten als Unterkategorie an.
   * @param kind der Knoten.
   */
  void add(KategorieKnoten kind)
  {
    kind.eltern = this;
    this.kinder.add(kind);
  }

  /** @return die Art als Text fuer die Spalte: Ausgabe, Einnahme oder egal (erbt von der Oberkategorie). */
  public String getArt()
  {
    switch (this.typ)
    {
      case 0:
        return "Ausgabe";
      case 1:
        return "Einnahme";
      default:
        return "egal";
    }
  }

  /** @return die Zahl der Unterkategorien direkt darunter, als Text; leer bei keiner. */
  public String getUnter()
  {
    return this.kinder.isEmpty() ? "" : String.valueOf(this.kinder.size());
  }

  /** @return der Weg von oben bis hierher, zum Beispiel "Wohnen > Strom"; eine Schleife in den Daten bricht ab. */
  public String getPfad()
  {
    StringBuilder sb = new StringBuilder(this.name);
    KategorieKnoten x = this.eltern;
    for (int i = 0; i < 1000 && x != null; ++i)
    {
      sb.insert(0, x.name + " > ");
      x = x.eltern;
    }
    return sb.toString();
  }
}
