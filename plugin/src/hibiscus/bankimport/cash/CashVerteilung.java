package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Das Cash aller Konten auf einen Blick: das Cash der Depots (je Depot ein Stueck, aus {@link CashUebersicht}) und die Salden der
 * Offline-Konten von Hibiscus, jeweils in Euro. Daraus entsteht die Torte und die Gesamtsumme. Nichts wird geschaetzt und nichts
 * umgerechnet:
 * <ul>
 * <li>Ein Konto im Minus (zum Beispiel eine Kreditkarte mit offener Abrechnung) hat kein Stueck der Torte und zaehlt nicht in der
 * Summe; es steht mit seinem Saldo in einer eigenen Liste, und es gibt die Summe mit diesen Konten dazu.</li>
 * <li>Ein Konto in anderer Waehrung als Euro und ein Konto, dessen Saldo kein Cash ist (Wertpapierdepot, Darlehen, Bausparvertrag,
 * Versicherung), bleibt draussen und steht in einer Liste, damit man sieht, was fehlt.</li>
 * <li>Ein Konto mit Saldo 0 erscheint nirgends.</li>
 * </ul>
 */
public class CashVerteilung
{
  /** Ein Stueck der Torte: das Cash eines Depots oder der Saldo eines Offline-Kontos. */
  public static class Stueck
  {
    private final String name;
    private final BigDecimal wert;
    private final boolean depot;

    Stueck(String name, BigDecimal wert, boolean depot)
    {
      this.name = name;
      this.wert = wert;
      this.depot = depot;
    }

    /** @return der Name; bei einem Depot mit dem Zusatz "Cash", wie im Cockpit. */
    public String getName()
    {
      return this.name;
    }

    /** @return der Betrag in Euro, groesser 0. */
    public BigDecimal getWert()
    {
      return this.wert;
    }

    /** @return true bei dem Cash eines Depots, false bei einem Offline-Konto. */
    public boolean isDepot()
    {
      return this.depot;
    }
  }

  private final List<Stueck> stuecke = new ArrayList<Stueck>();
  private final List<KontoZeile> imMinus = new ArrayList<KontoZeile>();
  private final List<KontoZeile> fremdwaehrung = new ArrayList<KontoZeile>();
  private final List<KontoZeile> keinCash = new ArrayList<KontoZeile>();
  private BigDecimal summe = BigDecimal.ZERO;
  private BigDecimal summeDepots = BigDecimal.ZERO;
  private BigDecimal summeKonten = BigDecimal.ZERO;
  private BigDecimal summeImMinus = BigDecimal.ZERO;
  private int anzahlDepots = 0;
  private int anzahlKonten = 0;

  private CashVerteilung()
  {
  }

  /**
   * Berechnet die Verteilung.
   * @param depots die Uebersicht des Cash der Depots (null: kein Depot-Plugin, nur die Konten).
   * @param konten die Offline-Konten von Hibiscus.
   * @return die Verteilung, die Stuecke nach Betrag absteigend.
   */
  public static CashVerteilung berechne(CashUebersicht depots, List<KontoZeile> konten)
  {
    CashVerteilung v = new CashVerteilung();
    if (depots != null)
    {
      for (CashUebersicht.Zeile z : depots.getZeilen())
      {
        if (!z.isInSumme() || z.getBargeld() == null || z.getBargeld().signum() <= 0)
          continue;
        v.stuecke.add(new Stueck(z.getName() + " Cash", z.getBargeld(), true));
        v.summeDepots = v.summeDepots.add(z.getBargeld());
        ++v.anzahlDepots;
      }
    }
    if (konten != null)
    {
      for (KontoZeile k : konten)
      {
        if (k.getSaldo() == null || k.getSaldo().signum() == 0)
          continue;
        if (!k.isZaehltAlsCash())
        {
          v.keinCash.add(k);
          continue;
        }
        if (!"EUR".equals(k.getWaehrung()))
        {
          v.fremdwaehrung.add(k);
          continue;
        }
        if (k.getSaldo().signum() < 0)
        {
          v.imMinus.add(k);
          v.summeImMinus = v.summeImMinus.add(k.getSaldo());
          continue;
        }
        v.stuecke.add(new Stueck(k.getName() != null && k.getName().trim().length() > 0 ? k.getName() : "Konto", k.getSaldo(), false));
        v.summeKonten = v.summeKonten.add(k.getSaldo());
        ++v.anzahlKonten;
      }
    }
    v.summe = v.summeDepots.add(v.summeKonten);
    Collections.sort(v.stuecke, new Comparator<Stueck>()
    {
      public int compare(Stueck a, Stueck b)
      {
        return b.wert.compareTo(a.wert);
      }
    });
    return v;
  }

  /** @return die Stuecke der Torte, das groesste zuerst. */
  public List<Stueck> getStuecke()
  {
    return this.stuecke;
  }

  /** @return das Cash aller Stuecke zusammen (ohne Konten im Minus), in Euro; 0, wenn es keins gibt. */
  public BigDecimal getSumme()
  {
    return this.summe;
  }

  /** @return davon das Cash der Depots. */
  public BigDecimal getSummeDepots()
  {
    return this.summeDepots;
  }

  /** @return davon die Salden der Offline-Konten. */
  public BigDecimal getSummeKonten()
  {
    return this.summeKonten;
  }

  public int getAnzahlDepots()
  {
    return this.anzahlDepots;
  }

  public int getAnzahlKonten()
  {
    return this.anzahlKonten;
  }

  /** @return Konten in Euro mit negativem Saldo; sie stehen nicht in der Torte und nicht in der Summe. */
  public List<KontoZeile> getImMinus()
  {
    return this.imMinus;
  }

  /** @return die Summe der Salden der Konten im Minus (negativ oder 0). */
  public BigDecimal getSummeImMinus()
  {
    return this.summeImMinus;
  }

  /** @return die Summe, wenn die Konten im Minus mit ihrem Saldo davon abgezogen werden. */
  public BigDecimal getSummeMitMinus()
  {
    return this.summe.add(this.summeImMinus);
  }

  /** @return Konten mit Saldo in anderer Waehrung als Euro; sie fehlen in der Torte (Umrechnung folgt). */
  public List<KontoZeile> getFremdwaehrung()
  {
    return this.fremdwaehrung;
  }

  /** @return Konten, deren Saldo kein Cash ist (Wertpapierdepot, Darlehen, Bausparvertrag, Versicherung). */
  public List<KontoZeile> getKeinCash()
  {
    return this.keinCash;
  }

  /**
   * @param wert ein Betrag eines Stuecks.
   * @return sein Anteil an der Summe in Prozent, auf zwei Stellen gerundet; 0, wenn es keine Summe gibt.
   */
  public BigDecimal anteil(BigDecimal wert)
  {
    if (wert == null || this.summe.signum() <= 0)
      return BigDecimal.ZERO;
    return wert.multiply(new BigDecimal(100)).divide(this.summe, 2, RoundingMode.HALF_UP);
  }
}
