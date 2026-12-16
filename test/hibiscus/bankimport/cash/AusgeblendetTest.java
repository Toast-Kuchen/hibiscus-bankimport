package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Test: Offline-Konten, die der Nutzer auf der Seite ausgeblendet hat, zaehlen dort nicht mit; die Auswahl bleibt gemerkt. Alle Daten sind erfunden.
 */
public class AusgeblendetTest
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

  /** Ein Speicher im Arbeitsspeicher, der mitzaehlt, wie oft geschrieben wurde. */
  private static class Ablage implements Ausgeblendet.Speicher
  {
    String[] werte = new String[0];
    int geschrieben = 0;

    public String[] lesen()
    {
      return this.werte;
    }

    public void schreiben(String[] w)
    {
      this.werte = w;
      ++this.geschrieben;
    }
  }

  private static KontoZeile konto(String name, String saldo, int id)
  {
    return new KontoZeile(name, "Girokonto", new BigDecimal(saldo), new Date(), "EUR", true, id);
  }

  private static List<KontoZeile> konten()
  {
    List<KontoZeile> l = new ArrayList<KontoZeile>();
    l.add(konto("Kasse A", "100.00", 1));
    l.add(konto("Karte B", "-40.00", 2));
    l.add(konto("Konto C", "250.51", 3));
    l.add(new KontoZeile("Ohne Nummer", "Girokonto", new BigDecimal("5.00"), new Date(), "EUR"));
    return l;
  }

  private static String namen(List<KontoZeile> l)
  {
    StringBuilder sb = new StringBuilder();
    for (KontoZeile k : l)
      sb.append(k.getName()).append('|');
    return sb.toString();
  }

  public static void main(String[] args)
  {
    // Nichts ausgeblendet: nichts faellt weg, es wird auch nichts geschrieben.
    Ablage a = new Ablage();
    Ausgeblendet aus = new Ausgeblendet(a);
    pruefe("zu Beginn keine Nummern", aus.nummern().isEmpty());
    pruefe("ohne Ausblenden bleiben alle Konten", Ausgeblendet.ohne(konten(), aus.nummern()).size() == 4);
    pruefe("ohne Ausblenden nichts geschrieben", a.geschrieben == 0);
    pruefe("ohne null als Menge: alle bleiben", Ausgeblendet.ohne(konten(), null).size() == 4);
    pruefe("nur mit null als Menge: keines", Ausgeblendet.nur(konten(), null).isEmpty());

    // Ein Konto ausblenden.
    pruefe("Konto 1 ausblenden gelingt", aus.ausblenden(1));
    pruefe("danach steht 1 in den Nummern", aus.nummern().equals(new HashSet<Integer>(java.util.Arrays.asList(Integer.valueOf(1)))));
    pruefe("es wurde gemerkt (gespeichert)", a.geschrieben == 1 && a.werte.length == 1 && "1".equals(a.werte[0]));
    List<KontoZeile> rest = Ausgeblendet.ohne(konten(), aus.nummern());
    pruefe("Kasse A fehlt, die anderen drei bleiben in ihrer Reihenfolge", namen(rest).equals("Karte B|Konto C|Ohne Nummer|"));
    pruefe("nur zeigt genau das ausgeblendete Konto", namen(Ausgeblendet.nur(konten(), aus.nummern())).equals("Kasse A|"));

    // Zweimal dasselbe: kein zweiter Eintrag, kein Schreiben.
    pruefe("dasselbe Konto noch einmal: false", !aus.ausblenden(1));
    pruefe("dann keine doppelte Zeile und kein weiteres Schreiben", a.werte.length == 1 && a.geschrieben == 1);

    // Unbekannte Nummer.
    pruefe("Nummer -1 (unbekannt) wird nicht ausgeblendet", !aus.ausblenden(-1));
    pruefe("dann nichts geschrieben", a.geschrieben == 1);
    pruefe("ein Konto ohne Nummer bleibt immer", namen(Ausgeblendet.ohne(konten(), aus.nummern())).contains("Ohne Nummer|"));

    // Mehrere, sortiert gemerkt.
    pruefe("Konto 3 ausblenden gelingt", aus.ausblenden(3));
    pruefe("beide Nummern gemerkt, sortiert", a.werte.length == 2 && "1".equals(a.werte[0]) && "3".equals(a.werte[1]));
    pruefe("nur Karte B und Ohne Nummer bleiben", namen(Ausgeblendet.ohne(konten(), aus.nummern())).equals("Karte B|Ohne Nummer|"));

    // Ein zweiter Zugriff auf denselben Speicher (neues Fenster, neuer Start) sieht dieselbe Auswahl.
    Ausgeblendet neu = new Ausgeblendet(a);
    pruefe("die Auswahl bleibt gemerkt", neu.nummern().size() == 2 && neu.nummern().contains(Integer.valueOf(1)) && neu.nummern().contains(Integer.valueOf(3)));

    // Eine Nummer, die es nicht mehr gibt, schadet nicht.
    Ausgeblendet fremd = new Ausgeblendet(new Ablage());
    fremd.ausblenden(99);
    pruefe("Nummer ohne Konto: alle Konten bleiben", Ausgeblendet.ohne(konten(), fremd.nummern()).size() == 4);
    pruefe("Nummer ohne Konto: nur liefert nichts", Ausgeblendet.nur(konten(), fremd.nummern()).isEmpty());

    // Schlechte Werte im Speicher werden uebersehen, nicht geraten.
    Ablage schlecht = new Ablage();
    schlecht.werte = new String[] {"x", "", " 3 ", "-5", null, "2.5", "7"};
    Set<Integer> n = new Ausgeblendet(schlecht).nummern();
    pruefe("nur ganze Zahlen ab 0 zaehlen (3 und 7, mit Leerzeichen gekuerzt)", n.size() == 2 && n.contains(Integer.valueOf(3)) && n.contains(Integer.valueOf(7)));
    Ablage nullAblage = new Ablage();
    nullAblage.werte = null;
    pruefe("null aus dem Speicher: keine Nummern, kein Fehler", new Ausgeblendet(nullAblage).nummern().isEmpty());

    // Alle wieder zeigen.
    aus.alleZeigen();
    pruefe("alle wieder zeigen leert die Liste im Speicher", a.werte.length == 0);
    pruefe("danach keine Nummern", aus.nummern().isEmpty());
    pruefe("danach sind wieder alle Konten da", Ausgeblendet.ohne(konten(), aus.nummern()).size() == 4);
    pruefe("danach kann man wieder ausblenden", aus.ausblenden(2) && a.werte.length == 1 && "2".equals(a.werte[0]));

    // Zusammen mit den Spiegel-Konten: beide Filter nacheinander.
    Set<Integer> spiegel = new HashSet<Integer>();
    spiegel.add(Integer.valueOf(3));
    List<KontoZeile> beide = Ausgeblendet.ohne(SpiegelKonten.ohne(konten(), spiegel), aus.nummern());
    pruefe("Spiegel-Konto 3 und ausgeblendetes Konto 2 fehlen beide", namen(beide).equals("Kasse A|Ohne Nummer|"));

    // Die Summe der Konten, die zaehlen: das Ausgeblendete fehlt darin.
    Ablage b = new Ablage();
    Ausgeblendet ab = new Ausgeblendet(b);
    ab.ausblenden(1);
    CashVerteilung v = CashVerteilung.berechne(null, Ausgeblendet.ohne(konten(), ab.nummern()));
    // Karte B (-40.00) + Konto C (250.51) + Ohne Nummer (5.00) = 215.51, ohne Kasse A (100.00).
    pruefe("Summe ohne das ausgeblendete Konto: 215.51, ist " + v.getGesamt(), v.getGesamt() != null && v.getGesamt().compareTo(new BigDecimal("215.51")) == 0);
    CashVerteilung alle = CashVerteilung.berechne(null, konten());
    pruefe("Summe mit allen Konten: 315.51", alle.getGesamt() != null && alle.getGesamt().compareTo(new BigDecimal("315.51")) == 0);

    if (fehler > 0)
    {
      System.out.println(fehler + " Pruefung(en) fehlgeschlagen.");
      System.exit(1);
    }
    System.out.println("AusgeblendetTest: alle Pruefungen bestanden.");
  }
}
