package hibiscus.bankimport.kategorien;

import java.util.List;

/**
 * Liefert die Kategorien. Im Plugin liest sie die Klasse HibiscusKategorien aus Hibiscus, im Test kommt eine feste Liste.
 */
public interface KategorieQuelle
{
  /**
   * @return alle Kategorien, wie sie jetzt in Hibiscus stehen.
   * @throws Exception wenn Hibiscus sie nicht liefert.
   */
  public List<Kat> lesen() throws Exception;
}
