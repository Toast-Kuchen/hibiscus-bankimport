package hibiscus.bankimport.gui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.willuhn.datasource.GenericObjectNode;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.rmi.UmsatzTyp;
import de.willuhn.jameica.hbci.server.UmsatzTypUtil;
import hibiscus.bankimport.kategorien.Kat;
import hibiscus.bankimport.kategorien.KategorieQuelle;

/**
 * Liest die Kategorien (Umsatzkategorien) aus Hibiscus. Es wird nur gelesen; Hibiscus fuehrt den einen Kategoriebaum fuer alle
 * Plugins (ebenso das Steuer-Plugin).
 */
public class HibiscusKategorien implements KategorieQuelle
{
  /**
   * @see hibiscus.bankimport.kategorien.KategorieQuelle#lesen()
   */
  public List<Kat> lesen() throws Exception
  {
    List<Kat> liste = new ArrayList<Kat>();
    Set<Integer> ids = new HashSet<Integer>();
    List<Object[]> roh = new ArrayList<Object[]>();

    DBIterator<UmsatzTyp> it = UmsatzTypUtil.getAll();
    while (it.hasNext())
    {
      UmsatzTyp ut = it.next();
      int id = Integer.parseInt(ut.getID());
      GenericObjectNode eltern = ut.getParent();
      Integer elternId = eltern == null ? null : Integer.valueOf(Integer.parseInt(eltern.getID()));
      ids.add(Integer.valueOf(id));
      roh.add(new Object[] {Integer.valueOf(id), ut.getName(), elternId, Integer.valueOf(ut.getTyp())});
    }

    for (Object[] r : roh)
    {
      Integer elternId = (Integer) r[2];
      // Eine Oberkategorie, die es nicht gibt, behandelt Hibiscus wie die oberste Ebene.
      if (elternId != null && !ids.contains(elternId))
        elternId = null;
      liste.add(new Kat(((Integer) r[0]).intValue(), (String) r[1], elternId, ((Integer) r[3]).intValue()));
    }
    return liste;
  }
}
