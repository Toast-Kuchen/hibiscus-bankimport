package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Test der Verteilung des Cash (Torte und Gesamtsumme): Depot-Cash je Depot plus Salden der Offline-Konten, Konten im Minus, in
 * anderer Waehrung und ohne Cash, ohne Depot-Plugin. Alle Daten sind erfunden (Beispielnamen, Beispielbetraege, Tage im Jahr 2030).
 */
public class VerteilungTest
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

  private static BigDecimal b(String s)
  {
    return new BigDecimal(s);
  }

  /** Eine Abfrage ohne Datenbank: Staende und Namen der Depots aus der Liste. */
  private static DepotCashLeser.Abfrage abfrage(final List<Object[]> staende, final List<Object[]> depots)
  {
    return new DepotCashLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        return sql.contains("hibdepot_stand") ? staende : depots;
      }
    };
  }

  private static Object[] stand(int nr, String tag, String quelle, String waehrung, String summe, String bargeld)
  {
    return new Object[] {Integer.valueOf(nr), tag, tag + " 10:00:00", quelle, waehrung, summe, bargeld};
  }

  private static Object[] depot(int nr, String name)
  {
    return new Object[] {Integer.valueOf(nr), name, "Beispielbank", "CSV"};
  }

  private static List<KontoZeile> nurDollar()
  {
    List<KontoZeile> l = new ArrayList<KontoZeile>();
    l.add(konto("Beispiel Dollar", "52.52", "USD", true));
    l.add(konto("Beispiel Wertpapierdepot", "1088.88", "EUR", false));
    return l;
  }

  private static KontoZeile konto(String name, String saldo, String waehrung, boolean cash)
  {
    return new KontoZeile(name, "Beispielart", saldo == null ? null : b(saldo), new Date(), waehrung, cash);
  }

  private static CashUebersicht uebersicht(List<Object[]> staende, List<Object[]> depots) throws Exception
  {
    return CashUebersicht.berechne(DepotCashLeser.lese(abfrage(staende, depots), null), new Date());
  }

  public static void main(String[] args) throws Exception
  {
    // Die Nummer des Kontos in Hibiscus (fuer den Doppelklick auf ein Offline-Konto): ohne Angabe -1, sonst die gegebene
    pruefe("KontoZeile ohne Nummer: -1", new KontoZeile("Beispielkonto", "Girokonto", new BigDecimal("1.00"), new Date(), "EUR", true).getKontoId() == -1);
    pruefe("KontoZeile mit Nummer", new KontoZeile("Beispielkonto", "Girokonto", new BigDecimal("1.00"), new Date(), "EUR", true, 4711).getKontoId() == 4711);
    List<Object[]> st = new ArrayList<Object[]>();
    List<Object[]> dp = new ArrayList<Object[]>();
    // Depot A: 412.34 Cash; Depot B: 175.55 Cash (neuester Abruf zaehlt); Depot C: Cash 0; Depot D: Cash nicht trennbar; Depot E: Dollar
    st.add(stand(1, "2030-05-01", "CSV", "EUR", "987.65", "123.45"));
    st.add(stand(1, "2030-05-02", "CSV", "EUR", "1234.56", "412.34"));
    st.add(stand(2, "2030-05-02", "FinTS", "EUR", "654.32", "175.55"));
    st.add(stand(3, "2030-05-02", "CSV", "EUR", "321.09", "0.00"));
    st.add(stand(4, "2030-05-02", "FinTS", "EUR", "222.22", null));
    st.add(stand(5, "2030-05-02", "CSV", "USD", "333.33", "81.81"));
    dp.add(depot(1, "Beispiel A"));
    dp.add(depot(2, "Beispiel B"));
    dp.add(depot(3, "Beispiel C"));
    dp.add(depot(4, "Beispiel D"));
    dp.add(depot(5, "Beispiel E"));
    CashUebersicht u = uebersicht(st, dp);

    List<KontoZeile> konten = new ArrayList<KontoZeile>();
    konten.add(konto("Beispiel Karte", "96.43", "EUR", true));
    konten.add(konto("Beispiel Minus", "-31.17", "EUR", true));
    konten.add(konto("Beispiel Dollar", "52.52", "USD", true));
    konten.add(konto("Beispiel Wertpapierdepot", "1088.88", "EUR", false));
    konten.add(konto("Beispiel Null", "0.00", "EUR", true));
    konten.add(konto("Beispiel Ohne Saldo", null, "EUR", true));
    konten.add(konto("Beispiel Darlehen", "-5123.45", "EUR", false));

    CashVerteilung v = CashVerteilung.berechne(u, konten);
    pruefe("drei Stuecke: zwei Depots mit Cash und ein Konto", v.getStuecke().size() == 3);
    pruefe("das groesste zuerst (Depot A mit 412.34)", "Beispiel A Cash".equals(v.getStuecke().get(0).getName()) && v.getStuecke().get(0).getWert().compareTo(b("412.34")) == 0);
    pruefe("danach Depot B mit 175.55, zuletzt das Konto mit 96.43", "Beispiel B Cash".equals(v.getStuecke().get(1).getName()) && "Beispiel Karte".equals(v.getStuecke().get(2).getName()));
    pruefe("Depot-Stuecke tragen den Zusatz Cash und sind Depots, das Konto nicht", v.getStuecke().get(0).isDepot() && !v.getStuecke().get(2).isDepot());
    pruefe("Summe 684.32", v.getSumme().compareTo(b("684.32")) == 0);
    pruefe("davon Depots 587.89 (zwei Depots), Konten 96.43 (ein Konto)", v.getSummeDepots().compareTo(b("587.89")) == 0 && v.getAnzahlDepots() == 2
        && v.getSummeKonten().compareTo(b("96.43")) == 0 && v.getAnzahlKonten() == 1);
    pruefe("Konto im Minus steht nicht in der Torte, aber in der Liste", v.getImMinus().size() == 1 && "Beispiel Minus".equals(v.getImMinus().get(0).getName()));
    pruefe("Summe der Konten im Minus -31.17, Summe mit Minus 653.15", v.getSummeImMinus().compareTo(b("-31.17")) == 0 && v.getSummeMitMinus().compareTo(b("653.15")) == 0);
    pruefe("gesamtes Cash 653.15: die Kreditkarte im Minus bleibt im Cash und zieht ab, die Torte-Summe bleibt 684.32",
        v.getGesamt().compareTo(b("653.15")) == 0 && v.getSumme().compareTo(b("684.32")) == 0 && v.isGesamtBekannt());
    pruefe("Anteil bezieht sich auf das Positive, nicht auf das gesamte Cash (60.26, nicht 63.12)",
        v.anteil(b("412.34")).compareTo(b("60.26")) == 0 && v.anteil(b("412.34")).compareTo(b("63.12")) != 0);
    pruefe("Dollar-Konto steht in der Liste der Fremdwaehrung, nicht in der Summe", v.getFremdwaehrung().size() == 1 && "Beispiel Dollar".equals(v.getFremdwaehrung().get(0).getName()));
    pruefe("Wertpapierdepot und Darlehen sind kein Cash: beide in der Liste, das Darlehen nicht als Konto im Minus",
        v.getKeinCash().size() == 2 && v.getImMinus().size() == 1);
    pruefe("Konto mit Saldo 0 und ohne Saldo erscheinen nirgends", v.getStuecke().size() == 3 && v.getFremdwaehrung().size() == 1);
    pruefe("Anteil von 412.34 an 684.32 ist 60.26 (aufgerundet)", v.anteil(b("412.34")).compareTo(b("60.26")) == 0);
    pruefe("Anteil ohne Summe ist 0", CashVerteilung.berechne(null, null).anteil(b("1.00")).signum() == 0);

    // Depot C (Cash 0), Depot D (nicht trennbar) und Depot E (Dollar) haben kein Stueck.
    boolean keinC = true;
    for (CashVerteilung.Stueck s : v.getStuecke())
      keinC &= !s.getName().contains("Beispiel C") && !s.getName().contains("Beispiel D") && !s.getName().contains("Beispiel E");
    pruefe("Depots mit Cash 0, nicht trennbar oder in Dollar haben kein Stueck", keinC);

    // ohne Depot-Plugin: nur die Konten
    CashVerteilung nurKonten = CashVerteilung.berechne(null, konten);
    pruefe("ohne Depot-Plugin zaehlen nur die Konten (96.43)", nurKonten.getStuecke().size() == 1 && nurKonten.getSumme().compareTo(b("96.43")) == 0
        && nurKonten.getAnzahlDepots() == 0 && nurKonten.getSummeDepots().signum() == 0);

    // nichts da
    CashVerteilung leer = CashVerteilung.berechne(u, new ArrayList<KontoZeile>());
    pruefe("ohne Konten zaehlen nur die Depots (587.89)", leer.getStuecke().size() == 2 && leer.getSumme().compareTo(b("587.89")) == 0 && leer.getAnzahlKonten() == 0);
    CashVerteilung nichts = CashVerteilung.berechne(null, null);
    pruefe("ohne alles: keine Stuecke, Summe 0", nichts.getStuecke().size() == 0 && nichts.getSumme().signum() == 0 && nichts.getSummeMitMinus().signum() == 0);

    // nur ein Konto im Minus: keine Torte, Summe 0, mit Minus negativ
    List<KontoZeile> nurMinus = new ArrayList<KontoZeile>();
    nurMinus.add(konto("Beispiel Minus", "-12.51", "EUR", true));
    CashVerteilung m = CashVerteilung.berechne(null, nurMinus);
    pruefe("nur ein Konto im Minus: keine Torte, Summe 0, mit Minus -12.51", m.getStuecke().size() == 0 && m.getSumme().signum() == 0
        && m.getSummeMitMinus().compareTo(b("-12.51")) == 0);
    pruefe("nur ein Konto im Minus: gesamtes Cash -12.51 und bekannt", m.getGesamt().compareTo(b("-12.51")) == 0 && m.isGesamtBekannt());
    pruefe("nur Depots ohne Konto im Minus: gesamtes Cash 587.89 und bekannt", leer.isGesamtBekannt() && leer.getGesamt().compareTo(b("587.89")) == 0);
    pruefe("ohne alles ist das gesamte Cash nicht bekannt", !nichts.isGesamtBekannt() && nichts.getGesamt().signum() == 0);
    pruefe("Konten in Dollar oder ohne Cash machen das gesamte Cash nicht bekannt", !CashVerteilung.berechne(null, nurDollar()).isGesamtBekannt());

    // der Standardkonstruktor von KontoZeile zaehlt als Cash
    pruefe("KontoZeile ohne Angabe zaehlt als Cash", new KontoZeile("X", null, b("1.00"), null, null).isZaehltAlsCash());

    // zwei Konten gleichen Namens bleiben zwei Stuecke
    List<KontoZeile> gleich = new ArrayList<KontoZeile>();
    gleich.add(konto("Beispiel Gleich", "10.21", "EUR", true));
    gleich.add(konto("Beispiel Gleich", "20.42", "EUR", true));
    CashVerteilung g = CashVerteilung.berechne(null, gleich);
    pruefe("zwei Konten gleichen Namens bleiben zwei Stuecke (20.42 vor 10.21)", g.getStuecke().size() == 2 && g.getStuecke().get(0).getWert().compareTo(b("20.42")) == 0
        && g.getSumme().compareTo(b("30.63")) == 0);

    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler in VerteilungTest");
      System.exit(1);
    }
    System.out.println("VerteilungTest: alles in Ordnung");
  }
}
