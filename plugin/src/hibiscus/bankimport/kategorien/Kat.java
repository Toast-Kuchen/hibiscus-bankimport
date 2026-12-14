package hibiscus.bankimport.kategorien;

/**
 * Eine Kategorie so, wie Hibiscus sie liefert: Kennung, Name, Oberkategorie und Art. Das ist nur die gelesene
 * Momentaufnahme; das Plugin legt keine Kategorien an und aendert keine. Hibiscus fuehrt den einen Kategoriebaum fuer alle
 * Plugins, das Plugin liest ihn bei jedem Aufruf neu.
 */
public class Kat
{
  private final int id;
  private final String name;
  private final Integer elternId;
  private final int typ;

  /**
   * @param id die Kennung der Kategorie in Hibiscus.
   * @param name der Name.
   * @param elternId die Kennung der Oberkategorie oder null auf oberster Ebene.
   * @param typ die Art wie in Hibiscus (0 Ausgabe, 1 Einnahme, 2 egal).
   */
  public Kat(int id, String name, Integer elternId, int typ)
  {
    this.id = id;
    this.name = name == null ? "" : name;
    this.elternId = elternId;
    this.typ = typ;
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

  /** @return die Kennung der Oberkategorie oder null. */
  public Integer getElternId()
  {
    return this.elternId;
  }

  /** @return die Art (Zahl wie in Hibiscus). */
  public int getTyp()
  {
    return this.typ;
  }
}
