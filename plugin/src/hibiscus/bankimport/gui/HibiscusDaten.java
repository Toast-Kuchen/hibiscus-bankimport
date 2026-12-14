package hibiscus.bankimport.gui;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.ResultSetExtractor;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import hibiscus.bankimport.cash.DepotCashLeser;
import hibiscus.bankimport.cash.KontoZeile;

/**
 * Was die Seite aus Hibiscus selbst braucht: die Offline-Konten mit ihrem Saldo, die deaktivierten Konten (deren Depots bleiben weg)
 * und die Datenbankabfrage fuer die Tabellen des Depot-Plugins. Es wird nur gelesen.
 */
class HibiscusDaten
{
  private HibiscusDaten()
  {
  }

  /** @return die Offline-Konten (die Konten, auf die der Import schreibt) ohne die deaktivierten, nach Bezeichnung. */
  static List<KontoZeile> offlineKonten() throws Exception
  {
    List<KontoZeile> result = new ArrayList<KontoZeile>();
    DBIterator<Konto> it = Settings.getDBService().createList(Konto.class);
    while (it.hasNext())
    {
      Konto k = it.next();
      if (!k.hasFlag(Konto.FLAG_OFFLINE) || k.hasFlag(Konto.FLAG_DISABLED))
        continue;
      String art = null;
      boolean cash = true;
      try
      {
        KontoType t = KontoType.find(k.getAccountType());
        art = t != null ? t.getName() : null;
        // Der Saldo eines Wertpapierdepots, Darlehens, Bausparvertrags oder einer Versicherung ist kein Cash.
        cash = t != KontoType.WERTPAPIERDEPOT && t != KontoType.FONDSDEPOT && t != KontoType.DARLEHEN && t != KontoType.BAUSPAR
            && t != KontoType.VERSICHERUNG;
      }
      catch (Exception e)
      {
        // Die Art ist nur Zierde; ohne sie zaehlt das Konto als Cash.
      }
      String name = k.getBezeichnung();
      if (name == null || name.trim().length() == 0)
        name = k.getName();
      result.add(new KontoZeile(name, art, BigDecimal.valueOf(k.getSaldo()).setScale(2, java.math.RoundingMode.HALF_UP), k.getSaldoDatum(), k.getWaehrung(), cash));
    }
    java.util.Collections.sort(result, new java.util.Comparator<KontoZeile>()
    {
      public int compare(KontoZeile a, KontoZeile b)
      {
        return String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName()));
      }
    });
    return result;
  }

  /** @return die Nummern der deaktivierten Konten von Hibiscus; ein Depot mit so einer Nummer erscheint nicht. */
  static Set<Integer> deaktivierte() throws Exception
  {
    Set<Integer> result = new HashSet<Integer>();
    DBIterator<Konto> it = Settings.getDBService().createList(Konto.class);
    while (it.hasNext())
    {
      Konto k = it.next();
      if (k.hasFlag(Konto.FLAG_DISABLED))
        result.add(Integer.valueOf(Integer.parseInt(k.getID())));
    }
    return result;
  }

  /** @return die Abfrage auf die Datenbank von Hibiscus. */
  static DepotCashLeser.Abfrage abfrage()
  {
    return new DepotCashLeser.Abfrage()
    {
      @SuppressWarnings("unchecked")
      public List<Object[]> zeilen(String sql) throws Exception
      {
        return (List<Object[]>) Settings.getDBService().execute(sql, new Object[0], new ResultSetExtractor()
        {
          public Object extract(ResultSet rs) throws RemoteException, SQLException
          {
            List<Object[]> rows = new ArrayList<Object[]>();
            ResultSetMetaData md = rs.getMetaData();
            int cols = md.getColumnCount();
            while (rs.next())
            {
              Object[] row = new Object[cols];
              for (int i = 0; i < cols; ++i)
                row[i] = rs.getObject(i + 1);
              rows.add(row);
            }
            return rows;
          }
        });
      }
    };
  }
}
