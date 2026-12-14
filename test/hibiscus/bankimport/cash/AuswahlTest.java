package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Test der Rechnung hinter der Seite "Verteilung": Gruppen und Stuecke, Doppelklick und Zurueck, Haekchen (auch an Gruppen), Anteile der
 * Rest-Torte, Farben, "Weitere", Wahl einer Zeile, Linien des Diagramms. Alle Daten sind erfunden (Beispielnamen, Beispielbetraege, Tage im
 * Jahr 2030).
 */
public class AuswahlTest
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

  private static boolean gleich(BigDecimal a, String b)
  {
    return a != null && a.compareTo(new BigDecimal(b)) == 0;
  }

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

  private static Object[] stand(int nr, String tag, String quelle, String summe, String bargeld)
  {
    return new Object[] {Integer.valueOf(nr), tag, tag + " 10:00:00", quelle, "EUR", summe, bargeld};
  }

  private static Object[] depot(int nr, String name)
  {
    return new Object[] {Integer.valueOf(nr), name, "Beispielbank", "CSV"};
  }

  private static KontoZeile konto(String name, String saldo)
  {
    return new KontoZeile(name, "Beispielart", b(saldo), new Date(), "EUR", true);
  }

  private static List<Object[]> staende()
  {
    List<Object[]> st = new ArrayList<Object[]>();
    st.add(stand(1, "2030-05-01", "CSV", "987.65", "100.00"));
    st.add(stand(1, "2030-05-02", "CSV", "1234.56", "412.34"));
    st.add(stand(2, "2030-05-02", "FinTS", "654.32", "175.55"));
    st.add(stand(3, "2030-05-02", "CSV", "321.09", "50.00"));
    st.add(stand(4, "2030-05-02", "FinTS", "222.22", "75.00"));
    return st;
  }

  private static List<Object[]> depots()
  {
    List<Object[]> dp = new ArrayList<Object[]>();
    dp.add(depot(1, "Beispiel A"));
    dp.add(depot(2, "Beispiel B"));
    dp.add(depot(3, "Beispiel F"));
    dp.add(depot(4, "Beispiel G"));
    return dp;
  }

  private static List<DepotCashLeser.Depot> gelesen() throws Exception
  {
    return DepotCashLeser.lese(abfrage(staende(), depots()), null);
  }

  private static List<KontoZeile> konten()
  {
    List<KontoZeile> k = new ArrayList<KontoZeile>();
    k.add(konto("Beispiel Karte", "96.43"));
    k.add(konto("Beispiel Sparbuch", "300.00"));
    k.add(konto("Beispiel Karte", "20.00"));
    k.add(konto("Beispiel Minus", "-31.17"));
    return k;
  }

  /** Depots A 412.34, B 175.55, F 50.00 (G wird unten gestrichen); Konten Karte 96.43, Sparbuch 300.00, zweite Karte 20.00. */
  private static CashVerteilung verteilung(boolean mitG) throws Exception
  {
    List<Object[]> st = staende();
    if (!mitG)
      st.remove(st.size() - 1);
    CashUebersicht u = CashUebersicht.berechne(DepotCashLeser.lese(abfrage(st, depots()), null), new Date());
    return CashVerteilung.berechne(u, konten());
  }

  private static String key(CashVerteilung v, String name)
  {
    for (CashVerteilung.Stueck s : v.getStuecke())
    {
      if (s.getName().equals(name))
        return s.getSchluessel();
    }
    return null;
  }

  private static CashAuswahl.Zeile zeile(CashAuswahl a, String schluessel)
  {
    for (CashAuswahl.Zeile z : a.zeilen())
    {
      if (z.getSchluessel().equals(schluessel))
        return z;
    }
    return null;
  }

  public static void main(String[] args) throws Exception
  {
    CashVerteilung v = verteilung(false);
    String keyA = key(v, "Beispiel A Cash");
    String keyB = key(v, "Beispiel B Cash");
    String keyF = key(v, "Beispiel F Cash");
    String keySpar = key(v, "Beispiel Sparbuch");

    // Schluessel der Stuecke
    pruefe("Depot-Schluessel ist depot: und die Nummer", "depot:1".equals(keyA) && "depot:2".equals(keyB) && "depot:3".equals(keyF));
    pruefe("Konto-Schluessel ist konto: und der Name", "konto:Beispiel Sparbuch".equals(keySpar));
    pruefe("zwei Konten mit gleichem Namen haben verschiedene Schluessel (#2 beim zweiten)",
        "konto:Beispiel Karte".equals(key(v, "Beispiel Karte")) && v.getStuecke().size() == 6);
    java.util.HashSet<String> alleKeys = new java.util.HashSet<String>();
    for (CashVerteilung.Stueck s : v.getStuecke())
      alleKeys.add(s.getSchluessel());
    pruefe("alle sechs Schluessel verschieden", alleKeys.size() == 6 && alleKeys.contains("konto:Beispiel Karte#2"));
    pruefe("Depot-Stueck kennt seine Nummer, Konto nicht",
        v.getStuecke().get(0).getDepotNummer() != null && v.getStuecke().get(0).getDepotNummer().intValue() == 1
            && v.getStuecke().get(1).getDepotNummer() == null);

    // oberste Ebene: zwei Gruppen
    CashAuswahl a = new CashAuswahl(v, 8);
    pruefe("zuerst stehen die Gruppen da", a.zeigtGruppen() && "Gruppen".equals(a.getPfad()) && a.zeilen().size() == 2);
    CashAuswahl.Zeile d = a.zeilen().get(0);
    CashAuswahl.Zeile k = a.zeilen().get(1);
    pruefe("Depot-Cash zuerst (637.89, drei Depots), danach Bankkonten (416.43, drei Konten)",
        CashAuswahl.GRUPPE_DEPOTS.equals(d.getSchluessel()) && "Depot-Cash".equals(d.getName()) && gleich(d.getWert(), "637.89") && d.getAnzahl() == 3
            && CashAuswahl.GRUPPE_KONTEN.equals(k.getSchluessel()) && "Bankkonten".equals(k.getName()) && gleich(k.getWert(), "416.43") && k.getAnzahl() == 3);
    pruefe("beide Gruppen sind Gruppen, nur Depot-Cash ist Depot", d.isGruppe() && k.isGruppe() && d.isDepot() && !k.isDepot());
    pruefe("zuerst ist alles angehakt", d.getHaken() == CashAuswahl.HAKEN_ALLE && k.getHaken() == CashAuswahl.HAKEN_ALLE
        && gleich(d.getGezaehlt(), "637.89"));
    pruefe("Anteile 60.50 und 39.50, Farben 0 und 1", gleich(d.getAnteil(), "60.50") && gleich(k.getAnteil(), "39.50") && d.getFarbe() == 0 && k.getFarbe() == 1);
    pruefe("Summe des Angehakten 1054.32", gleich(a.getSummeAngehakt(), "1054.32"));
    pruefe("zurueck geht auf der obersten Ebene nicht, Alle einzeln geht", !a.kannZurueck() && !a.zurueck() && a.kannAlleZeigen());
    List<CashAuswahl.Scheibe> t = a.torte();
    pruefe("Torte hat zwei Scheiben mit den Kennungen der Gruppen",
        t.size() == 2 && CashAuswahl.GRUPPE_DEPOTS.equals(t.get(0).getSchluessel()) && gleich(t.get(0).getWert(), "637.89") && t.get(1).getFarbe() == 1);

    // Doppelklick auf Depot-Cash
    pruefe("eine Stueckzeile laesst sich nicht oeffnen", !a.oeffne(keyA) && a.zeigtGruppen());
    pruefe("Doppelklick auf Depot-Cash oeffnet die Gruppe", a.oeffne(CashAuswahl.GRUPPE_DEPOTS) && !a.zeigtGruppen() && "Depot-Cash".equals(a.getPfad()));
    pruefe("drei Depots, das Groesste zuerst", a.zeilen().size() == 3 && a.zeilen().get(0).getSchluessel().equals(keyA)
        && a.zeilen().get(1).getSchluessel().equals(keyB) && a.zeilen().get(2).getSchluessel().equals(keyF));
    pruefe("Farben nach Rang 0, 1, 2; Stuecke sind keine Gruppen und haben Anzahl 1", a.zeilen().get(2).getFarbe() == 2 && !a.zeilen().get(0).isGruppe()
        && a.zeilen().get(0).getAnzahl() == 1);
    pruefe("zurueck geht, die Gruppen stehen wieder da", a.kannZurueck() && a.zurueck() && a.zeigtGruppen() && !a.kannZurueck());

    // Haekchen an einem Stueck
    a.oeffne(CashAuswahl.GRUPPE_DEPOTS);
    a.haken(keyB, false);
    CashAuswahl.Zeile b = zeile(a, keyB);
    pruefe("B abgehakt: Zeile KEINER, Betrag bleibt, gezaehlt 0, Anteil 0, Farbe bleibt", b.getHaken() == CashAuswahl.HAKEN_KEINER && gleich(b.getWert(), "175.55")
        && gleich(b.getGezaehlt(), "0") && gleich(b.getAnteil(), "0") && b.getFarbe() == 1);
    pruefe("Rest-Torte: Summe 462.34, A 89.19, F 10.81", gleich(a.getSummeAngehakt(), "462.34") && gleich(zeile(a, keyA).getAnteil(), "89.19")
        && gleich(zeile(a, keyF).getAnteil(), "10.81"));
    List<CashAuswahl.Scheibe> t2 = a.torte();
    pruefe("Torte ohne B: A und F, Farben 0 und 2", t2.size() == 2 && keyA.equals(t2.get(0).getSchluessel()) && keyF.equals(t2.get(1).getSchluessel())
        && t2.get(1).getFarbe() == 2);
    a.zurueck();
    CashAuswahl.Zeile dg = zeile(a, CashAuswahl.GRUPPE_DEPOTS);
    pruefe("Gruppe Depot-Cash ist TEILS angehakt, gezaehlt 462.34 von 637.89", dg.getHaken() == CashAuswahl.HAKEN_TEILS && gleich(dg.getGezaehlt(), "462.34")
        && gleich(dg.getWert(), "637.89"));
    pruefe("Anteile der Gruppen beziehen sich auf das Angehakte: Depot-Cash 52.61 (462.34 von 878.77), Bankkonten 47.39",
        gleich(dg.getAnteil(), "52.61") && gleich(zeile(a, CashAuswahl.GRUPPE_KONTEN).getAnteil(), "47.39"));
    pruefe("Torte der Gruppen zeigt Depot-Cash mit dem angehakten Teil 462.34", gleich(a.torte().get(0).getWert(), "462.34") && a.torte().size() == 2);

    // Haekchen an einer Gruppe
    a.haken(CashAuswahl.GRUPPE_DEPOTS, false);
    pruefe("Gruppe abgehakt: Zeile KEINER, alle drei Depots nicht angehakt", zeile(a, CashAuswahl.GRUPPE_DEPOTS).getHaken() == CashAuswahl.HAKEN_KEINER
        && !a.istAngehakt(keyA) && !a.istAngehakt(keyB) && !a.istAngehakt(keyF));
    pruefe("die Konten bleiben angehakt, die Torte hat nur noch Bankkonten (100 Prozent)", a.torte().size() == 1
        && CashAuswahl.GRUPPE_KONTEN.equals(a.torte().get(0).getSchluessel()) && gleich(zeile(a, CashAuswahl.GRUPPE_KONTEN).getAnteil(), "100.00"));
    a.haken(CashAuswahl.GRUPPE_DEPOTS, true);
    pruefe("Gruppe wieder angehakt: alles an, auch B", zeile(a, CashAuswahl.GRUPPE_DEPOTS).getHaken() == CashAuswahl.HAKEN_ALLE && a.istAngehakt(keyB));
    a.haken("gibt es nicht", false);
    pruefe("ein unbekannter Schluessel aendert nichts", gleich(a.getSummeAngehakt(), "1054.32"));
    a.haken(keyA, false);
    a.haken(keyB, false);
    a.haken(keyF, false);
    a.haken(CashAuswahl.GRUPPE_KONTEN, false);
    pruefe("nichts angehakt: keine Scheibe, Summe 0, kein Anteil", a.torte().size() == 0 && a.getSummeAngehakt().signum() == 0
        && gleich(zeile(a, CashAuswahl.GRUPPE_DEPOTS).getAnteil(), "0"));
    a.haken(CashAuswahl.GRUPPE_DEPOTS, true);
    a.haken(CashAuswahl.GRUPPE_KONTEN, true);

    // Alle einzeln
    a.zeigeAlle();
    pruefe("Alle einzeln: sechs Stuecke nach Betrag", "Alle einzeln".equals(a.getPfad()) && a.zeilen().size() == 6 && !a.zeigtGruppen()
        && a.zeilen().get(0).getSchluessel().equals(keyA) && a.zeilen().get(1).getSchluessel().equals(keySpar) && a.zeilen().get(5).getName().equals("Beispiel Karte")
        && gleich(a.zeilen().get(5).getWert(), "20.00"));
    pruefe("Alle einzeln: Anteil von A an 1054.32 ist 39.11", gleich(a.zeilen().get(0).getAnteil(), "39.11"));
    pruefe("Alle einzeln zeigt nichts Neues mehr, zurueck geht zu den Gruppen", !a.kannAlleZeigen() && a.zurueck() && a.zeigtGruppen());

    // Farben und "Weitere"
    CashAuswahl wenig = new CashAuswahl(v, 2);
    wenig.zeigeAlle();
    pruefe("bei zwei Farben haben nur die zwei groessten eine", wenig.zeilen().get(0).getFarbe() == 0 && wenig.zeilen().get(1).getFarbe() == 1
        && wenig.zeilen().get(2).getFarbe() == -1 && wenig.zeilen().get(5).getFarbe() == -1);
    List<CashAuswahl.Scheibe> tw = wenig.torte();
    pruefe("Torte: zwei Scheiben und Weitere (341.98, Kennung null, grau)", tw.size() == 3 && tw.get(2).getSchluessel() == null
        && "Weitere".equals(tw.get(2).getName()) && gleich(tw.get(2).getWert(), "341.98") && tw.get(2).getFarbe() == -1);
    wenig.haken(keyB, false);
    pruefe("ein abgehaktes Stueck unter Weitere faellt aus Weitere heraus (166.43)", gleich(wenig.torte().get(2).getWert(), "166.43"));
    for (CashVerteilung.Stueck s : v.getStuecke())
    {
      if (!s.getSchluessel().equals(keyA) && !s.getSchluessel().equals(keySpar))
        wenig.haken(s.getSchluessel(), false);
    }
    pruefe("ist alles Graue abgehakt, gibt es kein Weitere", wenig.torte().size() == 2);

    // Haekchen bleiben nach neuem Einlesen
    CashAuswahl neu = new CashAuswahl(v, 8);
    neu.oeffne(CashAuswahl.GRUPPE_DEPOTS);
    neu.haken(keyB, false);
    neu.waehle(keyF);
    neu.ersetze(verteilung(true));
    pruefe("nach dem Einlesen bleiben Ebene, Haekchen und Wahl", "Depot-Cash".equals(neu.getPfad()) && !neu.istAngehakt(keyB) && neu.istAngehakt(keyA)
        && keyF.equals(neu.getGewaehlt()) && neu.zeilen().size() == 4);
    pruefe("das neue Depot G steht angehakt dabei", neu.istAngehakt("depot:4"));
    neu.haken("depot:4", false);
    pruefe("G ist abgehakt", !neu.istAngehakt("depot:4"));
    neu.ersetze(verteilung(false));
    neu.ersetze(verteilung(true));
    pruefe("ein Haekchen eines Stuecks, das zwischendurch fehlte, ist vergessen (G ist wieder angehakt)", neu.istAngehakt("depot:4"));
    neu.ersetze(CashVerteilung.berechne(null, null));
    pruefe("ohne Daten: keine Zeilen, keine Scheiben, nichts gewaehlt", neu.zeilen().size() == 0 && neu.torte().size() == 0 && neu.getGewaehlt() == null
        && neu.zeigtGruppen() && !neu.kannZurueck() && !neu.kannAlleZeigen() && neu.getSummeAngehakt().signum() == 0);

    // Wahl einer Zeile
    CashAuswahl w = new CashAuswahl(v, 8);
    w.waehle(CashAuswahl.GRUPPE_DEPOTS);
    pruefe("Wahl einer Gruppe auf der obersten Ebene", CashAuswahl.GRUPPE_DEPOTS.equals(w.getGewaehlt()));
    w.oeffne(CashAuswahl.GRUPPE_DEPOTS);
    pruefe("beim Oeffnen faellt die Wahl weg, wenn die Zeile in der Liste nicht mehr steht", w.getGewaehlt() == null);
    w.waehle(keyB);
    w.zurueck();
    pruefe("beim Zurueckgehen faellt die Wahl eines Stuecks weg", w.getGewaehlt() == null);
    w.waehle("gibt es nicht");
    pruefe("eine unbekannte Zeile ist keine Wahl", w.getGewaehlt() == null);
    w.waehle(null);
    pruefe("null hebt die Wahl auf", w.getGewaehlt() == null);

    // nur eine Gruppe: gleich die Stuecke
    CashVerteilung nurKonten = CashVerteilung.berechne(null, konten());
    CashAuswahl ak = new CashAuswahl(nurKonten, 8);
    pruefe("nur Konten: gleich die Konten, nicht zuruck, Alle einzeln nichts Neues", !ak.zeigtGruppen() && "Bankkonten".equals(ak.getPfad()) && ak.zeilen().size() == 3
        && !ak.kannZurueck() && !ak.zurueck() && !ak.kannAlleZeigen());
    CashVerteilung nurDepots = CashVerteilung.berechne(CashUebersicht.berechne(gelesen(), new Date()), null);
    CashAuswahl ad = new CashAuswahl(nurDepots, 8);
    pruefe("nur Depots: gleich die Depots, nicht zurueck", !ad.zeigtGruppen() && "Depot-Cash".equals(ad.getPfad()) && ad.zeilen().size() == 4 && !ad.kannZurueck());
    CashAuswahl ae = new CashAuswahl(CashVerteilung.berechne(null, null), 8);
    pruefe("nichts da: keine Zeile, Pfad Gruppen", ae.zeilen().size() == 0 && "Gruppen".equals(ae.getPfad()) && ae.torte().size() == 0);
    // eine Gruppe verschwindet beim Einlesen
    CashAuswahl wech = new CashAuswahl(v, 8);
    wech.oeffne(CashAuswahl.GRUPPE_KONTEN);
    wech.ersetze(nurDepots);
    pruefe("verschwindet die geoeffnete Gruppe, steht die einzige uebrige da", "Depot-Cash".equals(wech.getPfad()) && !wech.kannZurueck());
    wech.ersetze(v);
    pruefe("kommt die zweite Gruppe wieder, bleibt die Liste auf Depot-Cash", "Depot-Cash".equals(wech.getPfad()) && wech.kannZurueck());

    // Linien des Diagramms
    CashAuswahl l = new CashAuswahl(verteilung(true), 8);
    Map<Integer, List<Punkt>> reihen = CashAuswahl.reihenNachNummer(gelesen());
    pruefe("Reihen je Depot-Nummer: Depot 1 hat zwei Punkte, Depot 2 einen", reihen.get(Integer.valueOf(1)).size() == 2 && reihen.get(Integer.valueOf(2)).size() == 1);
    List<CashAuswahl.Linie> li = l.linien(reihen);
    pruefe("vier Depots mit Reihe: Summe zuerst, dann die vier Linien", li.size() == 5 && "Summe".equals(li.get(0).getName()) && li.get(0).getFarbe() == -1);
    pruefe("Summe: am ersten Tag 100.00 (nur A), am zweiten 712.89 (412.34 + 175.55 + 50.00 + 75.00)", li.get(0).getPunkte().size() == 2
        && gleich(li.get(0).getPunkte().get(0).getWert(), "100.00") && gleich(li.get(0).getPunkte().get(1).getWert(), "712.89"));
    pruefe("Linien tragen die Farbe ihres Rangs unter den Depots (A 0, B 1)", "Beispiel A Cash".equals(li.get(1).getName()) && li.get(1).getFarbe() == 0
        && "Beispiel B Cash".equals(li.get(2).getName()) && li.get(2).getFarbe() == 1);
    boolean keineFett = true;
    for (CashAuswahl.Linie x : li)
      keineFett &= !x.isHervorgehoben();
    pruefe("ohne Wahl ist keine Linie hervorgehoben", keineFett);
    l.oeffne(CashAuswahl.GRUPPE_DEPOTS);
    l.waehle("depot:2");
    li = l.linien(reihen);
    pruefe("gewaehltes Depot B ist hervorgehoben, sonst keine", !li.get(0).isHervorgehoben() && !li.get(1).isHervorgehoben() && li.get(2).isHervorgehoben());
    l.zurueck();
    l.waehle(CashAuswahl.GRUPPE_DEPOTS);
    li = l.linien(reihen);
    pruefe("gewaehlte Gruppe Depot-Cash hebt die Summe hervor", li.get(0).isHervorgehoben() && !li.get(1).isHervorgehoben());
    l.haken("depot:2", false);
    l.haken("depot:3", false);
    l.haken("depot:4", false);
    li = l.linien(reihen);
    pruefe("nur A angehakt: eine Linie ohne Summe, bei gewaehlter Gruppe hervorgehoben", li.size() == 1 && "Beispiel A Cash".equals(li.get(0).getName()) && li.get(0).isHervorgehoben());
    l.haken("depot:1", false);
    pruefe("nichts angehakt: keine Linie", l.linien(reihen).size() == 0);
    pruefe("ohne Reihen keine Linien", l.linien(null).size() == 0 && l.linien(new java.util.HashMap<Integer, List<Punkt>>()).size() == 0);
    l.haken("depot:1", true);
    l.haken("depot:2", true);
    l.haken("depot:3", true);
    l.haken("depot:4", true);
    Map<Integer, List<Punkt>> ohneF = new java.util.HashMap<Integer, List<Punkt>>(reihen);
    ohneF.remove(Integer.valueOf(3));
    pruefe("ein Depot ohne Reihe hat keine Linie (F ohne Reihe: Summe und drei Linien)", l.linien(ohneF).size() == 4);

    // Text zum Diagramm
    CashAuswahl tx = new CashAuswahl(v, 8);
    pruefe("Text ohne Wahl sagt, was das Diagramm zeigt", tx.verlaufText().contains("Cash der angehakten Depots"));
    tx.zeigeAlle();
    tx.waehle(keySpar);
    pruefe("Text bei einem Konto: nur der aktuelle Saldo, kein Verlauf, Verweis aufs Cockpit", tx.verlaufText().contains("Beispiel Sparbuch")
        && tx.verlaufText().contains("nur den aktuellen Saldo") && tx.verlaufText().contains("Cockpit"));
    tx.waehle(keyA);
    pruefe("Text bei einem Depot ist der allgemeine", !tx.verlaufText().contains("nur den aktuellen Saldo"));
    tx.zurueck();
    tx.waehle(CashAuswahl.GRUPPE_KONTEN);
    pruefe("Text bei der Gruppe Bankkonten: kein Verlauf", tx.verlaufText().contains("Bankkonten") && tx.verlaufText().contains("nur den aktuellen Saldo"));

    // die alte Torte (CashVerteilung) bleibt, wie sie war
    pruefe("CashVerteilung: Stuecke weiter nach Betrag, Summe 1054.32", gleich(v.getSumme(), "1054.32") && v.getStuecke().get(0).getSchluessel().equals(keyA));

    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler");
      System.exit(1);
    }
    System.out.println("AuswahlTest: alles in Ordnung");
  }
}
