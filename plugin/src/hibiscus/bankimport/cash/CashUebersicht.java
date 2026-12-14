package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Das Cash aller Depots: eine Zeile je Depot, das Cash hat, und die Summe. Es zaehlt von jedem Depot der neueste echte Abruf oder
 * Import. Nichts wird geschaetzt: Ein Depot, bei dem sich das Cash nicht von der Summe trennen laesst, oder dessen Stand nicht in Euro
 * ist, steht mit Hinweis da und zaehlt nicht mit. Depots ohne echten Stand und Depots, deren Cash 0 ist (zum Beispiel ein Bankdepot,
 * dessen Verrechnungskonto ein eigenes Konto ist), erscheinen nicht.
 */
public class CashUebersicht
{
  /** Ein Stand, der aelter ist als so viele Tage, bekommt einen Hinweis. */
  public final static int VERALTET_TAGE = 7;

  private final static long TAG_MS = 24L * 60L * 60L * 1000L;

  /** Eine Zeile der Tabelle: das Cash eines Depots. */
  public static class Zeile
  {
    private int nummer;
    private String name;
    private String bank;
    private String quelle;
    private Date abgerufen;
    private BigDecimal bargeld;
    private String waehrung;
    private BigDecimal anteil;
    private String hinweis;
    private boolean inSumme;

    public int getNummer()
    {
      return this.nummer;
    }

    /** @return der Name des Depots. */
    public String getName()
    {
      return this.name;
    }

    public String getBank()
    {
      return this.bank;
    }

    public String getQuelle()
    {
      return this.quelle;
    }

    /** @return Zeitpunkt des Standes. */
    public Date getAbgerufen()
    {
      return this.abgerufen;
    }

    /** @return das Cash oder null, wenn es sich nicht trennen laesst. */
    public BigDecimal getBargeld()
    {
      return this.bargeld;
    }

    public String getWaehrung()
    {
      return this.waehrung;
    }

    /** @return Anteil an der Summe des Cash in Prozent; nur bei Zeilen, die in der Summe stehen. */
    public BigDecimal getAnteil()
    {
      return this.anteil;
    }

    /** @return ein Hinweis (nicht trennbar, andere Waehrung, alter Stand) oder null. */
    public String getHinweis()
    {
      return this.hinweis;
    }

    /** @return true, wenn die Zeile in der Summe enthalten ist. */
    public boolean isInSumme()
    {
      return this.inSumme;
    }
  }

  private final List<Zeile> zeilen = new ArrayList<Zeile>();
  private final List<String> hinweise = new ArrayList<String>();
  private BigDecimal summe = null;
  private int inSumme = 0;

  private CashUebersicht()
  {
  }

  /** @return der neueste echte Stand oder null. */
  static DepotCashLeser.Stand neuesterAbruf(DepotCashLeser.Depot d)
  {
    DepotCashLeser.Stand best = null;
    for (DepotCashLeser.Stand s : d.getStaende())
    {
      if (!s.istEchterAbruf())
        continue;
      if (best == null)
      {
        best = s;
        continue;
      }
      int c = s.getTag().compareTo(best.getTag());
      if (c > 0 || (c == 0 && s.getAbgerufen() != null && (best.getAbgerufen() == null || !s.getAbgerufen().before(best.getAbgerufen()))))
        best = s;
    }
    return best;
  }

  /**
   * Berechnet die Uebersicht.
   * @param depots die Depots mit ihren Staenden.
   * @param jetzt der Zeitpunkt, an dem die Uebersicht gilt, fuer die Pruefung auf alte Staende.
   * @return die Uebersicht.
   */
  public static CashUebersicht berechne(List<DepotCashLeser.Depot> depots, Date jetzt)
  {
    CashUebersicht u = new CashUebersicht();
    for (DepotCashLeser.Depot d : depots)
    {
      DepotCashLeser.Stand st = neuesterAbruf(d);
      if (st == null)
        continue;
      if (st.getBargeld() != null && st.getBargeld().signum() == 0)
        continue;
      Zeile z = new Zeile();
      z.nummer = d.getNummer();
      z.name = d.getName();
      z.bank = d.getBank();
      z.quelle = d.getQuelle();
      z.abgerufen = st.getAbgerufen();
      z.bargeld = st.getBargeld();
      z.waehrung = st.getWaehrung();
      List<String> teile = new ArrayList<String>();
      if (st.getBargeld() == null)
        teile.add("das Cash l\u00e4sst sich nicht von der Summe trennen (Bericht nur mit der Summe)");
      else if (st.getWaehrung() != null && !"EUR".equals(st.getWaehrung()))
        teile.add("W\u00e4hrung " + st.getWaehrung() + ", nicht in der Summe (Umrechnung folgt)");
      else
      {
        z.inSumme = true;
        u.summe = (u.summe == null ? BigDecimal.ZERO : u.summe).add(st.getBargeld());
        ++u.inSumme;
      }
      if (jetzt != null && st.getAbgerufen() != null && jetzt.getTime() - st.getAbgerufen().getTime() > VERALTET_TAGE * TAG_MS)
        teile.add("Stand \u00e4lter als " + VERALTET_TAGE + " Tage");
      StringBuilder sb = new StringBuilder();
      for (String t : teile)
      {
        if (sb.length() > 0)
          sb.append("; ");
        sb.append(t);
      }
      z.hinweis = sb.length() > 0 ? sb.toString() : null;
      if (z.hinweis != null)
        u.hinweise.add(z.name + ": " + z.hinweis);
      u.zeilen.add(z);
    }
    if (u.summe != null && u.summe.signum() > 0)
    {
      for (Zeile z : u.zeilen)
      {
        if (z.inSumme)
          z.anteil = z.bargeld.multiply(new BigDecimal(100)).divide(u.summe, 2, RoundingMode.HALF_UP);
      }
    }
    return u;
  }

  /** @return je Depot mit Cash eine Zeile. */
  public List<Zeile> getZeilen()
  {
    return this.zeilen;
  }

  /** @return die Hinweise zu den Zeilen. */
  public List<String> getHinweise()
  {
    return this.hinweise;
  }

  /** @return die Summe des Cash in Euro; null, wenn kein Depot zaehlt. */
  public BigDecimal getSumme()
  {
    return this.summe;
  }

  /** @return wie viele Depots in der Summe stehen. */
  public int getAnzahlInSumme()
  {
    return this.inSumme;
  }
}
