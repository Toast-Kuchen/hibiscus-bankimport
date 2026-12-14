package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Test der Cash-Seite: Einlesen der Staende des Depot-Plugins aus einer Test-Datenbank (H2) mit der Form der echten Tabellen,
 * Uebersicht und Verlauf. Alle Daten sind erfunden (Beispielnamen, Beispielbetraege, Tage im Jahr 2030).
 */
public class CashTest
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

  private static int lfd = 0;

  private static void depot(Connection c, int id, String name, String bank, String quelle) throws Exception
  {
    PreparedStatement ps = c.prepareStatement("insert into hibdepot_depot (id,name,bank,quelle,waehrung) values (?,?,?,?,?)");
    ps.setInt(1, id);
    ps.setString(2, name);
    ps.setString(3, bank);
    ps.setString(4, quelle);
    ps.setString(5, "EUR");
    ps.executeUpdate();
    ps.close();
  }

  private static void stand(Connection c, int konto, String tag, String zeit, String quelle, String waehrung, String summe, String bargeld) throws Exception
  {
    PreparedStatement ps = c.prepareStatement(
        "insert into hibdepot_stand (id,konto_id,tag,abgerufen,quelle,waehrung,summe,anzahl,ohne_kurs,bargeld) values (?,?,?,?,?,?,?,?,?,?)");
    ps.setString(1, "s" + (++lfd));
    ps.setInt(2, konto);
    ps.setString(3, tag);
    ps.setString(4, zeit);
    ps.setString(5, quelle);
    ps.setString(6, waehrung);
    ps.setBigDecimal(7, summe == null ? null : new BigDecimal(summe));
    ps.setInt(8, 3);
    ps.setInt(9, 0);
    ps.setBigDecimal(10, bargeld == null ? null : new BigDecimal(bargeld));
    ps.executeUpdate();
    ps.close();
  }

  private static CashUebersicht.Zeile zeile(CashUebersicht u, String name)
  {
    for (CashUebersicht.Zeile z : u.getZeilen())
    {
      if (z.getName().equals(name))
        return z;
    }
    return null;
  }

  private static DepotCashLeser.Depot finde(List<DepotCashLeser.Depot> l, int nummer)
  {
    for (DepotCashLeser.Depot d : l)
    {
      if (d.getNummer() == nummer)
        return d;
    }
    return null;
  }

  private static Date tag(String s) throws Exception
  {
    return new SimpleDateFormat("yyyy-MM-dd").parse(s);
  }

  private static Date zeit(String s) throws Exception
  {
    return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(s);
  }

  public static void main(String[] args) throws Exception
  {
    Class.forName("org.h2.Driver");
    Connection c = DriverManager.getConnection("jdbc:h2:mem:cashtest;DB_CLOSE_DELAY=-1");
    Statement st = c.createStatement();
    st.execute("create table hibdepot_stand (id varchar(36) not null, konto_id int not null, tag varchar(10) not null, abgerufen varchar(19) not null, "
        + "bank_zeit varchar(19), quelle varchar(30), waehrung varchar(3), summe decimal(24,6), anzahl int not null, ohne_kurs int not null, "
        + "bargeld decimal(24,6), primary key (id))");
    st.execute("create table hibdepot_depot (id int not null, name varchar(100) not null, bank varchar(60), quelle varchar(20) not null, "
        + "waehrung varchar(3), erfasst varchar(19), primary key (id))");
    st.close();

    // Depot 7: FinTS-Konto mit Cash; Depot -2: CSV mit drei Staenden (Nachtrag dazwischen); Depot -1: Flex, Cash 0; Depot -3: Cash nicht trennbar;
    // Depot -4: Dollar; Depot -5: alter Stand; Depot 9: nur Nachtrag; Depot 11: nur ein Stand ohne Bargeldangabe (von Hand)
    depot(c, 7, "Beispiel Depot Bank A", "Beispielbank", "FinTS");
    depot(c, -2, "Beispiel CSV Eins", "", "CSV");
    depot(c, -1, "Beispiel Flex", "", "Flex");
    depot(c, -3, "Beispiel Bericht", "", "Flex");
    depot(c, -4, "Beispiel Dollar", "", "Manuell");
    depot(c, -5, "Beispiel Alt", "", "CSV");
    depot(c, 9, "Beispiel Nachtrag", "", "FinTS");
    depot(c, 11, "Beispiel Hand", "", "Manuell");

    stand(c, 7, "2030-05-01", "2030-05-01 10:00:00", "FinTS", "EUR", "1000.00", "100.00");
    stand(c, 7, "2030-05-10", "2030-05-10 10:00:00", "FinTS", "EUR", "1200.00", "300.00");
    stand(c, -2, "2030-05-02", "2030-05-02 09:00:00", "CSV", "EUR", "500.00", "50.00");
    stand(c, -2, "2030-05-05", "2030-05-05 09:00:00", "Nachtrag", "EUR", "700.00", "0.00");
    stand(c, -2, "2030-05-10", "2030-05-10 08:00:00", "CSV", "EUR", "800.00", "200.00");
    stand(c, -2, "2030-05-10", "2030-05-10 20:00:00", "CSV", "EUR", "900.00", "250.00");
    stand(c, -1, "2030-05-10", "2030-05-10 08:00:00", "Flex", "EUR", "2000.00", "0.00");
    stand(c, -3, "2030-05-10", "2030-05-10 08:00:00", "Flex", "EUR", "3000.00", null);
    stand(c, -4, "2030-05-10", "2030-05-10 08:00:00", "Manuell", "USD", "400.00", "40.00");
    stand(c, -5, "2030-04-01", "2030-04-01 08:00:00", "CSV", "EUR", "100.00", "25.00");
    stand(c, 9, "2030-05-09", "2030-05-09 08:00:00", "Nachtrag", "EUR", "600.00", "123.00");
    stand(c, 11, "2030-05-09", "2030-05-09 08:00:00", "Hand", "EUR", "350.00", null);

    Date jetzt = zeit("2030-05-11 12:00:00");
    List<DepotCashLeser.Depot> depots = DepotCashLeser.lese(abfrage(c), null);
    pruefe("alle acht Depots gelesen", depots.size() == 8);
    pruefe("FinTS-Konto steht zuerst", depots.get(0).getNummer() == 7 || "FinTS".equals(depots.get(0).getQuelle()));
    DepotCashLeser.Depot d7 = finde(depots, 7);
    pruefe("Name, Bank und Quelle aus der Depot-Tabelle", d7 != null && "Beispiel Depot Bank A".equals(d7.getName()) && "Beispielbank".equals(d7.getBank())
        && "FinTS".equals(d7.getQuelle()));
    pruefe("Staende aufsteigend", d7 != null && d7.getStaende().size() == 2 && d7.getStaende().get(0).getTag().equals("2030-05-01"));
    DepotCashLeser.Depot d2 = finde(depots, -2);
    DepotCashLeser.Stand nachtrag = d2.getStaende().get(1);
    pruefe("Nachtrag hat kein Cash (unbekannt, nicht 0)", "Nachtrag".equals(nachtrag.getQuelle()) && nachtrag.getBargeld() == null && !nachtrag.istEchterAbruf());
    pruefe("Papiere = Summe minus Cash", d7.getStaende().get(1).getPapiere().compareTo(new BigDecimal("900.00")) == 0);
    pruefe("hatCash", d7.hatCash() && !finde(depots, -1).hatCash() && !finde(depots, 9).hatCash() && !finde(depots, 11).hatCash());

    CashUebersicht u = CashUebersicht.berechne(depots, jetzt);
    CashUebersicht.Zeile z7 = zeile(u, "Beispiel Depot Bank A");
    CashUebersicht.Zeile z2 = zeile(u, "Beispiel CSV Eins");
    pruefe("neuester Abruf zaehlt (FinTS)", z7 != null && z7.getBargeld().compareTo(new BigDecimal("300.00")) == 0);
    pruefe("von zwei Staenden desselben Tages zaehlt der spaetere", z2 != null && z2.getBargeld().compareTo(new BigDecimal("250.00")) == 0);
    pruefe("Cash 0 steht nicht da", zeile(u, "Beispiel Flex") == null);
    pruefe("nur Nachtrag steht nicht da", zeile(u, "Beispiel Nachtrag") == null);
    pruefe("nur Stand von Hand steht nicht da", zeile(u, "Beispiel Hand") == null);
    CashUebersicht.Zeile z3 = zeile(u, "Beispiel Bericht");
    pruefe("nicht trennbar: Zeile mit Hinweis, nicht in der Summe", z3 != null && z3.getBargeld() == null && !z3.isInSumme() && z3.getHinweis().contains("nicht von der Summe"));
    CashUebersicht.Zeile z4 = zeile(u, "Beispiel Dollar");
    pruefe("Dollar: Hinweis, nicht in der Summe", z4 != null && !z4.isInSumme() && z4.getHinweis().contains("USD"));
    CashUebersicht.Zeile z5 = zeile(u, "Beispiel Alt");
    pruefe("alter Stand: Hinweis, aber in der Summe", z5 != null && z5.isInSumme() && z5.getHinweis().contains("\u00e4lter als 7 Tage"));
    pruefe("Summe der Euro-Depots", u.getSumme().compareTo(new BigDecimal("575.00")) == 0 && u.getAnzahlInSumme() == 3);
    pruefe("Anteile", z7.getAnteil().compareTo(new BigDecimal("52.17")) == 0 && z5.getAnteil().compareTo(new BigDecimal("4.35")) == 0);
    pruefe("Zeilen ohne Summe haben keinen Anteil", z3.getAnteil() == null && z4.getAnteil() == null);
    pruefe("Hinweise gesammelt", u.getHinweise().size() == 3);
    pruefe("ohne Depots keine Summe", CashUebersicht.berechne(new ArrayList<DepotCashLeser.Depot>(), jetzt).getSumme() == null);

    // Verlauf
    List<Punkt> r2 = CashVerlauf.reihe(d2);
    pruefe("Verlauf: Nachtrag fehlt, zwei Tage, spaeterer Stand des Tages gilt", r2.size() == 2 && r2.get(1).getWert().compareTo(new BigDecimal("250.00")) == 0
        && r2.get(0).getWert().compareTo(new BigDecimal("50.00")) == 0);
    pruefe("Verlauf: Dollar fehlt", CashVerlauf.reihe(finde(depots, -4)).size() == 0);
    pruefe("Verlauf: ohne Cash-Angabe leer", CashVerlauf.reihe(finde(depots, 11)).size() == 0);
    List<List<Punkt>> alle = new ArrayList<List<Punkt>>();
    alle.add(CashVerlauf.reihe(d7));
    alle.add(r2);
    List<Punkt> g = CashVerlauf.gesamt(alle);
    pruefe("Summe: Tage beider Reihen", g.size() == 3);
    pruefe("Summe: 01.05. nur Depot 7 (100), 02.05. beide (100 + 50), 10.05. beide (300 + 250)",
        g.get(0).getWert().compareTo(new BigDecimal("100.00")) == 0 && g.get(1).getWert().compareTo(new BigDecimal("150.00")) == 0
            && g.get(2).getWert().compareTo(new BigDecimal("550.00")) == 0);

    // ausgeblendete Depots
    Set<Integer> aus = new HashSet<Integer>();
    aus.add(Integer.valueOf(7));
    pruefe("ausgeblendetes Depot fehlt", finde(DepotCashLeser.lese(abfrage(c), aus), 7) == null);

    // Depot-Tabelle fehlt: Namen fallen auf "Depot <Nummer>" zurueck
    Statement s2 = c.createStatement();
    s2.execute("drop table hibdepot_depot");
    List<DepotCashLeser.Depot> ohneNamen = DepotCashLeser.lese(abfrage(c), null);
    pruefe("ohne Depot-Tabelle: Name Depot <Nummer>", finde(ohneNamen, 7) != null && "Depot 7".equals(finde(ohneNamen, 7).getName()));

    // altes Depot-Plugin: Tabelle ohne Spalte bargeld
    s2.execute("alter table hibdepot_stand drop column bargeld");
    List<DepotCashLeser.Depot> alt = DepotCashLeser.lese(abfrage(c), null);
    pruefe("ohne Spalte bargeld: gelesen, aber kein Cash", alt.size() == 8 && !finde(alt, 7).hatCash() && CashUebersicht.berechne(alt, jetzt).getZeilen().size() == 6);

    // Depot-Plugin nicht installiert
    s2.execute("drop table hibdepot_stand");
    boolean ausnahme = false;
    try
    {
      DepotCashLeser.lese(abfrage(c), null);
    }
    catch (Exception e)
    {
      ausnahme = true;
    }
    pruefe("ohne Tabelle der Staende: Ausnahme", ausnahme);
    s2.close();
    c.close();

    if (fehler > 0)
    {
      System.out.println(fehler + " Pruefung(en) fehlgeschlagen");
      System.exit(1);
    }
    System.out.println("CashTest: alles in Ordnung");
  }
}
