package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Die Rechnung hinter der Seite "Verteilung" ohne Oberflaeche: welche Zeilen die Liste zeigt, was angehakt ist, was die Torte zeigt und
 * welche Linien das Diagramm darunter hat. Die Oberflaeche zeichnet nur, was hier herauskommt.
 * <p>
 * Die Liste hat zwei Ebenen. Zuerst stehen zwei Gruppen da, "Depot-Cash" und "Bankkonten" (Offline-Konten von Hibiscus), mit ihren Summen;
 * {@link #oeffne(String)} (Doppelklick) zeigt die Stuecke einer Gruppe, {@link #zurueck()} geht wieder hinaus, {@link #zeigeAlle()} zeigt alle
 * Stuecke beider Gruppen nach Betrag. Gibt es nur eine Gruppe, steht gleich die Liste ihrer Stuecke da.
 * <p>
 * Haekchen stehen immer an den einzelnen Stuecken; eine Gruppe ist angehakt, wenn alle ihre Stuecke es sind (teils, wenn nur einige). Zuerst
 * ist alles angehakt. Die Torte zeigt nur das Angehakte; die Anteile beziehen sich auf die Rest-Torte, die Farben der Zeilen bleiben. Ein
 * Haekchen, das gesetzt wurde, bleibt auch nach einem neuen Einlesen, solange das Stueck noch da ist.
 * <p>
 * Nichts wird geschaetzt: Ein Verlauf gibt es nur fuer das Cash der Depots (aus ihren gespeicherten Staenden). Ein Offline-Konto hat in
 * Hibiscus nur den aktuellen Saldo.
 */
public class CashAuswahl
{
  /** Nichts in der Zeile ist angehakt. */
  public final static int HAKEN_KEINER = 0;
  /** Nur ein Teil der Stuecke hinter der Zeile ist angehakt. */
  public final static int HAKEN_TEILS = 1;
  /** Alles in der Zeile ist angehakt. */
  public final static int HAKEN_ALLE = 2;

  /** Kennung der Gruppe der Depots. */
  public final static String GRUPPE_DEPOTS = "gruppe:depots";
  /** Kennung der Gruppe der Offline-Konten. */
  public final static String GRUPPE_KONTEN = "gruppe:konten";

  private final static int EBENE_GRUPPEN = 0;
  private final static int EBENE_GRUPPE = 1;
  private final static int EBENE_ALLE = 2;

  /** Eine Zeile der Liste: eine Gruppe oder ein Stueck. */
  public static class Zeile
  {
    private final String schluessel;
    private final String name;
    private final BigDecimal wert;
    private final BigDecimal gezaehlt;
    private final boolean gruppe;
    private final boolean depot;
    private final int anzahl;
    private int haken = HAKEN_ALLE;
    private int farbe = -1;
    private BigDecimal anteil = BigDecimal.ZERO;

    Zeile(String schluessel, String name, BigDecimal wert, BigDecimal gezaehlt, boolean gruppe, boolean depot, int anzahl)
    {
      this.schluessel = schluessel;
      this.name = name;
      this.wert = wert;
      this.gezaehlt = gezaehlt;
      this.gruppe = gruppe;
      this.depot = depot;
      this.anzahl = anzahl;
    }

    /** @return die Kennung der Zeile ({@link CashAuswahl#GRUPPE_DEPOTS}, {@link CashAuswahl#GRUPPE_KONTEN} oder die eines Stuecks). */
    public String getSchluessel()
    {
      return this.schluessel;
    }

    public String getName()
    {
      return this.name;
    }

    /** @return der ganze Betrag der Zeile in Euro, angehakt oder nicht. */
    public BigDecimal getWert()
    {
      return this.wert;
    }

    /** @return der angehakte Teil des Betrags (bei einer Gruppe die Summe ihrer angehakten Stuecke). */
    public BigDecimal getGezaehlt()
    {
      return this.gezaehlt;
    }

    public boolean isGruppe()
    {
      return this.gruppe;
    }

    /** @return true bei der Gruppe der Depots und bei dem Cash eines Depots. */
    public boolean isDepot()
    {
      return this.depot;
    }

    /** @return wie viele Stuecke hinter der Zeile stehen (bei einem Stueck 1). */
    public int getAnzahl()
    {
      return this.anzahl;
    }

    /** @return {@link CashAuswahl#HAKEN_ALLE}, {@link CashAuswahl#HAKEN_TEILS} oder {@link CashAuswahl#HAKEN_KEINER}. */
    public int getHaken()
    {
      return this.haken;
    }

    /** @return die Nummer der Farbe in Liste und Torte (Rang nach Betrag, 0 ist das Groesste); -1, wenn die Zeile keine eigene Farbe hat (grau). */
    public int getFarbe()
    {
      return this.farbe;
    }

    /** @return der Anteil des angehakten Betrags an allen angehakten Zeilen dieser Ebene in Prozent, zwei Stellen; 0, wenn nichts angehakt ist. */
    public BigDecimal getAnteil()
    {
      return this.anteil;
    }
  }

  /** Eine Scheibe der Torte. */
  public static class Scheibe
  {
    private final String schluessel;
    private final String name;
    private final BigDecimal wert;
    private final int farbe;

    Scheibe(String schluessel, String name, BigDecimal wert, int farbe)
    {
      this.schluessel = schluessel;
      this.name = name;
      this.wert = wert;
      this.farbe = farbe;
    }

    /** @return die Kennung der Zeile, aus der die Scheibe kommt; null bei "Weitere" (mehrere Zeilen zusammen). */
    public String getSchluessel()
    {
      return this.schluessel;
    }

    public String getName()
    {
      return this.name;
    }

    /** @return der angehakte Betrag in Euro, groesser 0. */
    public BigDecimal getWert()
    {
      return this.wert;
    }

    /** @return die Nummer der Farbe wie in der Zeile; -1 bei "Weitere" (grau). */
    public int getFarbe()
    {
      return this.farbe;
    }
  }

  /** Eine Linie des Diagramms. */
  public static class Linie
  {
    private final String name;
    private final List<Punkt> punkte;
    private final int farbe;
    private final boolean hervorgehoben;

    Linie(String name, List<Punkt> punkte, int farbe, boolean hervorgehoben)
    {
      this.name = name;
      this.punkte = punkte;
      this.farbe = farbe;
      this.hervorgehoben = hervorgehoben;
    }

    public String getName()
    {
      return this.name;
    }

    public List<Punkt> getPunkte()
    {
      return this.punkte;
    }

    /** @return die Nummer der Farbe (Rang des Depots nach Betrag); -1 bei der Summe (dunkel). */
    public int getFarbe()
    {
      return this.farbe;
    }

    /** @return true bei der Linie der gewaehlten Zeile (dicker gezeichnet). */
    public boolean isHervorgehoben()
    {
      return this.hervorgehoben;
    }
  }

  private final int eigeneFarben;
  private List<CashVerteilung.Stueck> stuecke = new ArrayList<CashVerteilung.Stueck>();
  private final Set<String> abgehakt = new HashSet<String>();
  private int ebene = EBENE_GRUPPEN;
  private String gruppe = null;
  private String gewaehlt = null;

  /**
   * @param v die Verteilung des Cash.
   * @param eigeneFarben so viele Zeilen (die groessten) haben eine eigene Farbe; die uebrigen sind grau und fassen die Torte zu "Weitere"
   *          zusammen.
   */
  public CashAuswahl(CashVerteilung v, int eigeneFarben)
  {
    this.eigeneFarben = Math.max(1, eigeneFarben);
    ersetze(v);
  }

  /**
   * Nimmt neu gelesene Daten. Haekchen, Ebene und gewaehlte Zeile bleiben, soweit es sie noch gibt.
   * @param v die neue Verteilung (null: nichts da).
   */
  public void ersetze(CashVerteilung v)
  {
    this.stuecke = v != null ? new ArrayList<CashVerteilung.Stueck>(v.getStuecke()) : new ArrayList<CashVerteilung.Stueck>();
    Set<String> da = new HashSet<String>();
    for (CashVerteilung.Stueck s : this.stuecke)
      da.add(s.getSchluessel());
    this.abgehakt.retainAll(da);
    pruefeEbene();
  }

  private boolean gibt(boolean depot)
  {
    for (CashVerteilung.Stueck s : this.stuecke)
    {
      if (s.isDepot() == depot)
        return true;
    }
    return false;
  }

  private int anzahlGruppen()
  {
    return (gibt(true) ? 1 : 0) + (gibt(false) ? 1 : 0);
  }

  /** Die Gruppe, wenn es nur eine gibt, sonst null. */
  private String einzigeGruppe()
  {
    if (anzahlGruppen() != 1)
      return null;
    return gibt(true) ? GRUPPE_DEPOTS : GRUPPE_KONTEN;
  }

  /** Bringt Ebene und Auswahl in einen Stand, der zu den Daten passt. */
  private void pruefeEbene()
  {
    String einzige = einzigeGruppe();
    if (einzige != null)
    {
      if (this.ebene == EBENE_GRUPPEN)
        this.ebene = EBENE_GRUPPE;
      if (this.ebene == EBENE_GRUPPE)
        this.gruppe = einzige;
    }
    else if (anzahlGruppen() == 0)
    {
      this.ebene = EBENE_GRUPPEN;
      this.gruppe = null;
    }
    else if (this.ebene == EBENE_GRUPPE && (this.gruppe == null || !gibtGruppe(this.gruppe)))
    {
      this.ebene = EBENE_GRUPPEN;
      this.gruppe = null;
    }
    if (this.gewaehlt != null)
    {
      boolean da = false;
      for (Zeile z : zeilen())
        da |= z.getSchluessel().equals(this.gewaehlt);
      if (!da)
        this.gewaehlt = null;
    }
  }

  private boolean gibtGruppe(String g)
  {
    return GRUPPE_DEPOTS.equals(g) ? gibt(true) : GRUPPE_KONTEN.equals(g) && gibt(false);
  }

  private static boolean inGruppe(CashVerteilung.Stueck s, String g)
  {
    return GRUPPE_DEPOTS.equals(g) ? s.isDepot() : GRUPPE_KONTEN.equals(g) && !s.isDepot();
  }

  private boolean istAngehakt(CashVerteilung.Stueck s)
  {
    return !this.abgehakt.contains(s.getSchluessel());
  }

  private Zeile stueckZeile(CashVerteilung.Stueck s)
  {
    boolean an = istAngehakt(s);
    Zeile z = new Zeile(s.getSchluessel(), s.getName(), s.getWert(), an ? s.getWert() : BigDecimal.ZERO, false, s.isDepot(), 1);
    z.haken = an ? HAKEN_ALLE : HAKEN_KEINER;
    return z;
  }

  private Zeile gruppenZeile(String g)
  {
    BigDecimal wert = BigDecimal.ZERO;
    BigDecimal gezaehlt = BigDecimal.ZERO;
    int n = 0;
    int an = 0;
    for (CashVerteilung.Stueck s : this.stuecke)
    {
      if (!inGruppe(s, g))
        continue;
      ++n;
      wert = wert.add(s.getWert());
      if (istAngehakt(s))
      {
        gezaehlt = gezaehlt.add(s.getWert());
        ++an;
      }
    }
    Zeile z = new Zeile(g, GRUPPE_DEPOTS.equals(g) ? "Depot-Cash" : "Bankkonten", wert, gezaehlt, true, GRUPPE_DEPOTS.equals(g), n);
    z.haken = an == 0 ? HAKEN_KEINER : (an == n ? HAKEN_ALLE : HAKEN_TEILS);
    return z;
  }

  /** @return die Zeilen der Liste in der jetzigen Ebene, das Groesste zuerst, mit Farbe und Anteil. */
  public List<Zeile> zeilen()
  {
    List<Zeile> l = new ArrayList<Zeile>();
    if (this.ebene == EBENE_GRUPPEN)
    {
      if (gibt(true))
        l.add(gruppenZeile(GRUPPE_DEPOTS));
      if (gibt(false))
        l.add(gruppenZeile(GRUPPE_KONTEN));
    }
    else
    {
      for (CashVerteilung.Stueck s : this.stuecke)
      {
        if (this.ebene == EBENE_ALLE || inGruppe(s, this.gruppe))
          l.add(stueckZeile(s));
      }
    }
    Collections.sort(l, new Comparator<Zeile>()
    {
      public int compare(Zeile a, Zeile b)
      {
        int c = b.wert.compareTo(a.wert);
        if (c != 0)
          return c;
        return a.name.compareTo(b.name);
      }
    });
    BigDecimal summe = BigDecimal.ZERO;
    for (Zeile z : l)
      summe = summe.add(z.gezaehlt);
    for (int i = 0; i < l.size(); ++i)
    {
      Zeile z = l.get(i);
      z.farbe = i < this.eigeneFarben ? i : -1;
      if (summe.signum() > 0 && z.gezaehlt.signum() > 0)
        z.anteil = z.gezaehlt.multiply(new BigDecimal(100)).divide(summe, 2, RoundingMode.HALF_UP);
    }
    return l;
  }

  /** @return die Summe des Angehakten in der jetzigen Ebene (die Basis der Anteile). */
  public BigDecimal getSummeAngehakt()
  {
    BigDecimal summe = BigDecimal.ZERO;
    for (Zeile z : zeilen())
      summe = summe.add(z.gezaehlt);
    return summe;
  }

  /** @return ob die Liste Gruppen zeigt (die oberste Ebene). */
  public boolean zeigtGruppen()
  {
    return this.ebene == EBENE_GRUPPEN;
  }

  /** @return ob es eine Ebene hoeher geht. */
  public boolean kannZurueck()
  {
    if (this.ebene == EBENE_GRUPPEN)
      return false;
    return anzahlGruppen() > 1;
  }

  /** @return ob "Alle Stuecke" etwas Neues zeigt: es gibt mehr als eine Zeile und die Liste zeigt nicht schon alle. */
  public boolean kannAlleZeigen()
  {
    return this.ebene != EBENE_ALLE && this.stuecke.size() > 1 && !(this.ebene == EBENE_GRUPPE && anzahlGruppen() <= 1);
  }

  /**
   * Oeffnet eine Gruppe (Doppelklick auf ihre Zeile).
   * @param schluessel die Kennung der Zeile.
   * @return true, wenn es eine Gruppe war und die Liste jetzt ihre Stuecke zeigt.
   */
  public boolean oeffne(String schluessel)
  {
    if (!gibtGruppe(schluessel))
      return false;
    this.ebene = EBENE_GRUPPE;
    this.gruppe = schluessel;
    pruefeEbene();
    return true;
  }

  /** Zeigt alle Stuecke beider Gruppen in einer Liste. */
  public void zeigeAlle()
  {
    this.ebene = EBENE_ALLE;
    pruefeEbene();
  }

  /** @return true, wenn die Liste dabei eine Ebene hoeher gegangen ist (zu den Gruppen, bei nur einer Gruppe geht es nicht). */
  public boolean zurueck()
  {
    if (!kannZurueck())
      return false;
    this.ebene = EBENE_GRUPPEN;
    this.gruppe = null;
    pruefeEbene();
    return true;
  }

  /** @return der Weg zur jetzigen Ebene als Text: "Gruppen", "Depot-Cash", "Bankkonten" oder "Alle einzeln". */
  public String getPfad()
  {
    if (this.ebene == EBENE_ALLE)
      return "Alle einzeln";
    if (this.ebene == EBENE_GRUPPE && this.gruppe != null)
      return GRUPPE_DEPOTS.equals(this.gruppe) ? "Depot-Cash" : "Bankkonten";
    return "Gruppen";
  }

  /**
   * Setzt oder nimmt ein Haekchen. Bei einer Gruppe gilt es fuer alle ihre Stuecke.
   * @param schluessel die Kennung der Zeile; eine unbekannte wird ignoriert.
   * @param an true: angehakt (zaehlt), false: nicht angehakt.
   */
  public void haken(String schluessel, boolean an)
  {
    for (CashVerteilung.Stueck s : this.stuecke)
    {
      if (!s.getSchluessel().equals(schluessel) && !inGruppe(s, schluessel))
        continue;
      if (an)
        this.abgehakt.remove(s.getSchluessel());
      else
        this.abgehakt.add(s.getSchluessel());
    }
  }

  /**
   * Waehlt eine Zeile (Klick auf die Zeile oder die Scheibe); sie wird im Diagramm hervorgehoben.
   * @param schluessel die Kennung der Zeile oder null fuer keine; eine Zeile, die in der Liste nicht steht, hebt die Wahl auf.
   */
  public void waehle(String schluessel)
  {
    this.gewaehlt = schluessel;
    pruefeEbene();
  }

  /** @return die Kennung der gewaehlten Zeile oder null. */
  public String getGewaehlt()
  {
    return this.gewaehlt;
  }

  /**
   * @return die Scheiben der Torte: die Zeilen der Ebene, die etwas Angehaktes haben, das Groesste zuerst; Zeilen ohne eigene Farbe sind
   *         zu "Weitere" zusammengefasst (Kennung null, Farbe -1). Leer, wenn nichts angehakt ist.
   */
  public List<Scheibe> torte()
  {
    List<Scheibe> l = new ArrayList<Scheibe>();
    BigDecimal rest = BigDecimal.ZERO;
    for (Zeile z : zeilen())
    {
      if (z.gezaehlt.signum() <= 0)
        continue;
      if (z.farbe >= 0)
        l.add(new Scheibe(z.schluessel, z.name, z.gezaehlt, z.farbe));
      else
        rest = rest.add(z.gezaehlt);
    }
    if (rest.signum() > 0)
      l.add(new Scheibe(null, "Weitere", rest, -1));
    return l;
  }

  /**
   * Die Linien fuer das Diagramm: das Cash jedes angehakten Depots an den Tagen seiner gespeicherten Staende und, bei mehr als einem,
   * ihre Summe. Die Linie der gewaehlten Zeile ist hervorgehoben (bei der Gruppe der Depots die Summe). Ein Depot ohne gespeicherte Staende
   * mit Cash hat keine Linie.
   * @param reihen die Reihen der Depots, nach Depot-Nummer (siehe {@link CashVerlauf#reihe(DepotCashLeser.Depot)}).
   * @return die Linien, die Summe zuerst.
   */
  public List<Linie> linien(Map<Integer, List<Punkt>> reihen)
  {
    List<Linie> einzel = new ArrayList<Linie>();
    List<List<Punkt>> alle = new ArrayList<List<Punkt>>();
    int rang = 0;
    boolean summeGewaehlt = GRUPPE_DEPOTS.equals(this.gewaehlt);
    for (CashVerteilung.Stueck s : this.stuecke)
    {
      if (!s.isDepot())
        continue;
      int farbe = rang++;
      if (!istAngehakt(s) || reihen == null)
        continue;
      List<Punkt> r = reihen.get(s.getDepotNummer());
      if (r == null || r.size() == 0)
        continue;
      alle.add(r);
      einzel.add(new Linie(s.getName(), r, farbe, s.getSchluessel().equals(this.gewaehlt)));
    }
    List<Linie> result = new ArrayList<Linie>();
    if (einzel.size() > 1)
      result.add(new Linie("Summe", CashVerlauf.gesamt(alle), -1, summeGewaehlt));
    else if (einzel.size() == 1 && summeGewaehlt)
      einzel.set(0, new Linie(einzel.get(0).name, einzel.get(0).punkte, einzel.get(0).farbe, true));
    result.addAll(einzel);
    return result;
  }

  /** @return ein kurzer Satz, was das Diagramm zeigt, passend zur gewaehlten Zeile. */
  public String verlaufText()
  {
    if (this.gewaehlt != null && this.gewaehlt.startsWith("konto:"))
    {
      String name = null;
      for (CashVerteilung.Stueck s : this.stuecke)
      {
        if (s.getSchluessel().equals(this.gewaehlt))
          name = s.getName();
      }
      return (name != null ? name : "Das Konto") + " ist ein Offline-Konto: Hibiscus f\u00fchrt dort nur den aktuellen Saldo, einen Verlauf gibt es hier nicht "
          + "(Verm\u00f6gensentwicklung und Zu- und Abfl\u00fcsse zeigt das Cockpit). Das Diagramm zeigt das Cash der angehakten Depots.";
    }
    if (GRUPPE_KONTEN.equals(this.gewaehlt))
      return "Bankkonten sind Offline-Konten: Hibiscus f\u00fchrt dort nur den aktuellen Saldo, einen Verlauf gibt es hier nicht "
          + "(Verm\u00f6gensentwicklung und Zu- und Abfl\u00fcsse zeigt das Cockpit). Das Diagramm zeigt das Cash der angehakten Depots.";
    return "Cash der angehakten Depots (Euro, Stand bis zum n\u00e4chsten gespeicherten Stand); eine angeklickte Zeile ist hervorgehoben.";
  }

  /** @return die Stuecke, die hinter einer Zeile stehen (eine Gruppe: ihre Stuecke; ein Stueck: es selbst), nach Betrag. */
  public List<CashVerteilung.Stueck> stuecke(String schluessel)
  {
    List<CashVerteilung.Stueck> l = new ArrayList<CashVerteilung.Stueck>();
    for (CashVerteilung.Stueck s : this.stuecke)
    {
      if (s.getSchluessel().equals(schluessel) || inGruppe(s, schluessel))
        l.add(s);
    }
    return l;
  }

  /** @return ob das Stueck angehakt ist. */
  public boolean istAngehakt(String schluessel)
  {
    for (CashVerteilung.Stueck s : this.stuecke)
    {
      if (s.getSchluessel().equals(schluessel))
        return istAngehakt(s);
    }
    return false;
  }

  /**
   * @param depots die gelesenen Depots (null: keine).
   * @return je Depot-Nummer die Reihe seines Cash (siehe {@link CashVerlauf#reihe(DepotCashLeser.Depot)}), fuer {@link #linien(Map)}.
   */
  public static Map<Integer, List<Punkt>> reihenNachNummer(List<DepotCashLeser.Depot> depots)
  {
    Map<Integer, List<Punkt>> m = new LinkedHashMap<Integer, List<Punkt>>();
    if (depots == null)
      return m;
    for (DepotCashLeser.Depot d : depots)
      m.put(Integer.valueOf(d.getNummer()), CashVerlauf.reihe(d));
    return m;
  }
}
