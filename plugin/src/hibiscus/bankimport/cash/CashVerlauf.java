package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TreeSet;

/**
 * Das Cash der Depots im Zeitverlauf, fuer das Diagramm: je Depot die Werte an den Tagen der gespeicherten Staende und die Summe
 * aller Depots. Nichts wird geschaetzt: Zwischen zwei Staenden gilt der fruehere (das Cash ist ein Kontostand, keine Kurve).
 */
public class CashVerlauf
{
  private CashVerlauf()
  {
  }

  /**
   * Das Cash eines Depots an den Tagen seiner gespeicherten Staende, in Euro, aufsteigend nach Tag. Es zaehlen nur Staende mit einer
   * Angabe zum Cash; Nachtraege und Staende in fremder Waehrung fehlen. Von mehreren Staenden desselben Tages gilt der letzte.
   * @param d das Depot.
   * @return die Punkte.
   */
  public static List<Punkt> reihe(DepotCashLeser.Depot d)
  {
    List<Punkt> result = new ArrayList<Punkt>();
    SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd");
    for (DepotCashLeser.Stand st : d.getStaende())
    {
      if (st.getBargeld() == null || DepotCashLeser.QUELLE_NACHTRAG.equals(st.getQuelle()) || !"EUR".equals(st.getWaehrung()))
        continue;
      Date tag;
      try
      {
        tag = f.parse(st.getTag());
      }
      catch (ParseException e)
      {
        continue;
      }
      Punkt p = new Punkt(tag, st.getBargeld());
      int n = result.size();
      if (n > 0 && result.get(n - 1).getTag().equals(tag))
        result.set(n - 1, p);
      else
        result.add(p);
    }
    return result;
  }

  /**
   * Die Summe mehrerer Reihen: an jedem Tag, der in einer Reihe vorkommt, die Summe der letzten bekannten Werte aller Reihen.
   * @param proDepot die Reihen, jede aufsteigend nach Tag.
   * @return die Punkte der Summe, aufsteigend nach Tag.
   */
  public static List<Punkt> gesamt(List<List<Punkt>> proDepot)
  {
    TreeSet<Date> tage = new TreeSet<Date>();
    for (List<Punkt> l : proDepot)
    {
      for (Punkt p : l)
        tage.add(p.getTag());
    }
    List<Punkt> result = new ArrayList<Punkt>();
    for (Date tag : tage)
    {
      BigDecimal summe = BigDecimal.ZERO;
      for (List<Punkt> l : proDepot)
      {
        Punkt letzter = null;
        for (Punkt p : l)
        {
          if (!p.getTag().after(tag) && (letzter == null || !p.getTag().before(letzter.getTag())))
            letzter = p;
        }
        if (letzter != null)
          summe = summe.add(letzter.getWert());
      }
      result.add(new Punkt(tag, summe));
    }
    return result;
  }
}
