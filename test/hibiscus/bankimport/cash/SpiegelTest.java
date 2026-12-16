package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Test: Konten, in die das Depot-Plugin Werte schreibt, zaehlen bei den Offline-Konten nicht noch einmal. Alle Daten sind erfunden.
 */
public class SpiegelTest
{
  private static int fehler = 0;

  private static void pruefe(String was, boolean ok)
  {
    if (!ok)
    {
      ++fehler;
      System.out.println("FEHLER: " + was);
    }
  }

  private static DepotCashLeser.Abfrage abfrage(final Connection c)
  {
    return new DepotCashLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        Statement st = c.createStatement();
        try
        {
          ResultSet rs = st.executeQuery(sql);
          ResultSetMetaData md = rs.getMetaData();
          List<Object[]> rows = new ArrayList<Object[]>();
          while (rs.next())
          {
            Object[] row = new Object[md.getColumnCount()];
            for (int i = 0; i < row.length; ++i)
              row[i] = rs.getObject(i + 1);
            rows.add(row);
          }
          return rows;
        }
        finally
        {
          st.close();
        }
      }
    };
  }

  private static KontoZeile konto(String name, String saldo, int id)
  {
    return new KontoZeile(name, "Girokonto", new BigDecimal(saldo), new Date(), "EUR", true, id);
  }

  public static void main(String[] args) throws Exception
  {
    Connection c = DriverManager.getConnection("jdbc:h2:mem:bispiegel;DB_CLOSE_DELAY=-1");

    // Ohne Tabelle (Depot-Plugin alt oder nicht da): keine Spiegel-Konten, nichts faellt weg.
    Set<Integer> keine = SpiegelKonten.lese(abfrage(c));
    pruefe("ohne Tabelle: keine Spiegel-Konten", keine.isEmpty());
    List<KontoZeile> alle = new ArrayList<KontoZeile>();
    alle.add(konto("Kasse A", "100.00", 1));
    alle.add(konto("Broker X Cash", "250.51", 2));
    alle.add(konto("Broker X Depot", "9000.00", 3));
    alle.add(konto("Konto B", "40.00", 4));
    pruefe("ohne Tabelle: alle Konten bleiben", SpiegelKonten.ohne(alle, keine).size() == 4);

    Statement st = c.createStatement();
    st.execute("create table hibdepot_spiegel (depot_id int not null, art varchar(5) not null, konto_id int not null, primary key (depot_id, art))");
    pruefe("leere Tabelle: keine Spiegel-Konten", SpiegelKonten.lese(abfrage(c)).isEmpty());
    st.execute("insert into hibdepot_spiegel values (-1, 'CASH', 2)");
    st.execute("insert into hibdepot_spiegel values (-1, 'DEPOT', 3)");
    st.close();

    Set<Integer> spiegel = SpiegelKonten.lese(abfrage(c));
    pruefe("zwei Spiegel-Konten gelesen", spiegel.size() == 2 && spiegel.contains(2) && spiegel.contains(3));

    List<KontoZeile> rest = SpiegelKonten.ohne(alle, spiegel);
    pruefe("zwei Konten fallen weg", rest.size() == 2);
    pruefe("die anderen bleiben in der Reihenfolge", rest.get(0).getName().equals("Kasse A") && rest.get(1).getName().equals("Konto B"));
    pruefe("Eingabeliste bleibt unveraendert", alle.size() == 4);
    pruefe("null als Menge: nichts faellt weg", SpiegelKonten.ohne(alle, null).size() == 4);

    // Cash gesamt: das Spiegel-Konto zaehlt nicht noch einmal neben dem Depot-Cash.
    CashVerteilung ohneSpiegel = CashVerteilung.berechne(null, SpiegelKonten.ohne(alle, spiegel));
    CashVerteilung mitSpiegel = CashVerteilung.berechne(null, alle);
    pruefe("Summe ohne Spiegel: 140,00", ohneSpiegel.getSummeKonten().compareTo(new BigDecimal("140.00")) == 0);
    pruefe("Summe mit Spiegel waere hoeher (Gegenprobe)", mitSpiegel.getSummeKonten().compareTo(new BigDecimal("9390.51")) == 0);

    // Eine Abfrage, die scheitert, ist wie keine Tabelle.
    DepotCashLeser.Abfrage kaputt = new DepotCashLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        throw new Exception("Tabelle nicht gefunden");
      }
    };
    pruefe("Abfrage scheitert: leer statt Fehler", SpiegelKonten.lese(kaputt).isEmpty());
    pruefe("Nullwert in der Spalte wird uebergangen", SpiegelKonten.lese(new DepotCashLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        List<Object[]> l = new ArrayList<Object[]>();
        l.add(new Object[] {null});
        l.add(new Object[] {Integer.valueOf(7)});
        return l;
      }
    }).equals(new HashSet<Integer>(java.util.Arrays.asList(7))));

    c.close();
    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler");
      System.exit(1);
    }
    System.out.println("SpiegelTest: alles in Ordnung");
  }
}
