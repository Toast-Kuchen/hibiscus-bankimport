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
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.jameica.hbci.gui.action.KontoauszugList;
import de.willuhn.jameica.hbci.gui.action.UmsatzTypNew;
import de.willuhn.jameica.hbci.rmi.UmsatzTyp;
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

  /** @return die Offline-Konten von Hibiscus (Konten mit der Kennzeichnung "Offline") ohne die deaktivierten, nach Bezeichnung. */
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
      result.add(new KontoZeile(name, art, BigDecimal.valueOf(k.getSaldo()).setScale(2, java.math.RoundingMode.HALF_UP), k.getSaldoDatum(), k.getWaehrung(), cash,
          Integer.parseInt(k.getID())));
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

  /**
   * Oeffnet die Umsaetze eines Kontos in Hibiscus (die Seite "Umsaetze" mit dem Konto vorgewaehlt). Fehler erscheinen in der
   * Statuszeile.
   * @param kontoId die Nummer des Kontos in Hibiscus.
   * @throws ApplicationException wenn die Seite nicht geoeffnet werden kann.
   */
  static void umsaetzeOeffnen(int kontoId) throws ApplicationException
  {
    if (kontoId < 0)
      throw new ApplicationException("Zu diesem Konto ist keine Nummer in Hibiscus bekannt, die Ums\u00e4tze lassen sich nicht \u00f6ffnen.");
    try
    {
      Konto k = (Konto) Settings.getDBService().createObject(Konto.class, String.valueOf(kontoId));
      new KontoauszugList().handleAction(k);
    }
    catch (ApplicationException e)
    {
      throw e;
    }
    catch (Throwable t)
    {
      Logger.error("hibiscus.bankimport: unable to open account entries", t);
      throw new ApplicationException("Die Ums\u00e4tze des Kontos konnten nicht ge\u00f6ffnet werden (" + t.getClass().getSimpleName()
          + (t.getMessage() != null ? ": " + t.getMessage() : "") + ").");
    }
  }

  /**
   * Oeffnet die Eingabemaske von Hibiscus fuer eine Kategorie (Umsatzkategorie); Anlegen und Aendern geschehen dort, nicht hier.
   * @param kategorieId die Nummer der Kategorie in Hibiscus oder null fuer eine neue.
   * @throws ApplicationException wenn die Maske nicht geoeffnet werden kann.
   */
  static void kategorieOeffnen(Integer kategorieId) throws ApplicationException
  {
    try
    {
      UmsatzTyp ut = null;
      if (kategorieId != null)
        ut = (UmsatzTyp) Settings.getDBService().createObject(UmsatzTyp.class, String.valueOf(kategorieId));
      new UmsatzTypNew().handleAction(ut);
    }
    catch (ApplicationException e)
    {
      throw e;
    }
    catch (Throwable t)
    {
      Logger.error("hibiscus.bankimport: unable to open category form", t);
      throw new ApplicationException("Die Maske der Kategorie konnte nicht ge\u00f6ffnet werden (" + t.getClass().getSimpleName()
          + (t.getMessage() != null ? ": " + t.getMessage() : "") + ").");
    }
  }

  /**
   * Oeffnet die Seite des Depot-Plugins ("Wertpapiere aller Depots"). Das Depot-Plugin wird nur ueber den Klassennamen der Seite
   * angesprochen; ist es nicht installiert, kommt eine Meldung in die Statuszeile statt einer Fehlerseite.
   * @throws ApplicationException wenn das Depot-Plugin fehlt.
   */
  static void depotOeffnen() throws ApplicationException
  {
    final String seite = "hibiscus.depot.gui.DepotView";
    try
    {
      Application.getClassLoader().load(seite);
    }
    catch (Throwable t)
    {
      throw new ApplicationException("Das Depot-Plugin ist nicht installiert oder nicht geladen, seine Seite l\u00e4sst sich nicht \u00f6ffnen.");
    }
    GUI.startView(seite, null);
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
