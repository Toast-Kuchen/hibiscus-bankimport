package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Liest das Cash der Depots aus den Tabellen des Depot-Plugins ("hibdepot_stand" und "hibdepot_depot"). Es wird nur gelesen,
 * nichts geschrieben; das Depot-Plugin behaelt Import und Daten. Fehlt die Tabelle der Staende (Depot-Plugin nicht installiert),
 * wirft {@link #lese(Abfrage, Set)} eine Ausnahme, und die Oberflaeche sagt das in einem Satz.
 *
 * Die Datenbankabfrage steckt hinter {@link Abfrage}, damit alles ohne laufendes Jameica geprueft werden kann.
 */
public class DepotCashLeser
{
  /** Quelle eines rechnerisch zurueckgerechneten Standes (ohne Angabe zum Cash). */
  public final static String QUELLE_NACHTRAG = "Nachtrag";
  /** Quelle eines von Hand eingetragenen Standes. */
  public final static String QUELLE_HAND = "Hand";

  private final static String ZEIT = "yyyy-MM-dd HH:mm:ss";
  private final static String TAG = "yyyy-MM-dd";

  /** Die Abfrage von Zeilen aus der Datenbank. Jede Zeile ist ein Feld je Spalte, in der Reihenfolge des Selects. */
  public interface Abfrage
  {
    /**
     * @param sql die Select-Anweisung ohne Parameter.
     * @return die Zeilen.
     * @throws Exception wenn es die Tabelle nicht gibt oder die Abfrage scheitert.
     */
    List<Object[]> zeilen(String sql) throws Exception;
  }

  /** Ein gespeicherter Stand eines Depots. */
  public static class Stand
  {
    private final String tag;
    private final Date abgerufen;
    private final String quelle;
    private final String waehrung;
    private final BigDecimal summe;
    private final BigDecimal bargeld;

    Stand(String tag, Date abgerufen, String quelle, String waehrung, BigDecimal summe, BigDecimal bargeld)
    {
      this.tag = tag;
      this.abgerufen = abgerufen;
      this.quelle = quelle;
      this.waehrung = waehrung;
      this.summe = summe;
      this.bargeld = bargeld;
    }

    /** @return der Tag des Standes (JJJJ-MM-TT). */
    public String getTag()
    {
      return this.tag;
    }

    /** @return der Zeitpunkt des Abrufs oder der Berechnung; null, wenn nicht lesbar. */
    public Date getAbgerufen()
    {
      return this.abgerufen;
    }

    public String getQuelle()
    {
      return this.quelle;
    }

    /** @return die Waehrung des Standes, ohne Angabe EUR. */
    public String getWaehrung()
    {
      return this.waehrung;
    }

    /** @return die Summe mit Cash oder null. */
    public BigDecimal getSumme()
    {
      return this.summe;
    }

    /** @return das Cash oder null, wenn es sich nicht trennen laesst (Nachtrag, Stand von Hand, Bericht nur mit Summe). */
    public BigDecimal getBargeld()
    {
      return this.bargeld;
    }

    /** @return der Teil der Summe in Papieren oder null, wenn eines von beiden fehlt. */
    public BigDecimal getPapiere()
    {
      return this.summe != null && this.bargeld != null ? this.summe.subtract(this.bargeld) : null;
    }

    /** @return true, wenn der Stand ein echter Abruf oder Import ist (weder Nachtrag noch von Hand). */
    public boolean istEchterAbruf()
    {
      return !QUELLE_NACHTRAG.equals(this.quelle) && !QUELLE_HAND.equals(this.quelle);
    }
  }

  /** Ein Depot mit seinen Staenden. */
  public static class Depot
  {
    private final int nummer;
    private String name;
    private String bank = "";
    private String quelle = "";
    private final List<Stand> staende = new ArrayList<Stand>();

    Depot(int nummer)
    {
      this.nummer = nummer;
      this.name = "Depot " + nummer;
    }

    /** @return die Nummer des Depots im Depot-Plugin (Hibiscus-Konto oder Platzhalter, dann negativ). */
    public int getNummer()
    {
      return this.nummer;
    }

    public String getName()
    {
      return this.name;
    }

    /** @return die Bank oder ein leerer Text. */
    public String getBank()
    {
      return this.bank;
    }

    /** @return die Quelle des Depots (zum Beispiel FinTS, Flex, CSV) oder ein leerer Text. */
    public String getQuelle()
    {
      return this.quelle;
    }

    /** @return die Staende, aufsteigend nach Tag und Zeitpunkt. */
    public List<Stand> getStaende()
    {
      return this.staende;
    }

    /** @return true, wenn mindestens ein Stand ein Cash ausweist, das nicht 0 ist. */
    public boolean hatCash()
    {
      for (Stand s : this.staende)
      {
        if (s.bargeld != null && s.bargeld.signum() != 0)
          return true;
      }
      return false;
    }
  }

  private DepotCashLeser()
  {
  }

  /**
   * Liest alle Depots, die mindestens einen Stand haben, ohne die ausgeblendeten.
   * @param abfrage die Datenbankabfrage.
   * @param ausgeblendet die Nummern der Depots, die nicht erscheinen sollen (deaktivierte Hibiscus-Konten); darf null sein.
   * @return die Depots (FinTS-Konten zuerst, dann die uebrigen, jeweils nach Name); leer, wenn es keine Staende gibt.
   * @throws Exception wenn die Tabelle der Staende fehlt oder nicht lesbar ist.
   */
  public static List<Depot> lese(Abfrage abfrage, Set<Integer> ausgeblendet) throws Exception
  {
    Map<Integer, Depot> depots = new LinkedHashMap<Integer, Depot>();

    // Ab Version 0.25 des Depot-Plugins hat jeder Stand eine Spalte bargeld; aeltere Tabellen haben sie nicht, dann gibt es kein getrenntes Cash.
    // Vorher nachsehen, ob es Tabelle und Spalte gibt: ein gescheiterter Befehl wird von Jameica als Fehler protokolliert und
    // verhindert die automatische Sicherung beim Beenden (siehe Tabellen).
    if (!Tabellen.tabelleDa(abfrage, "hibdepot_stand"))
      throw new Exception("Tabelle hibdepot_stand fehlt");
    List<Object[]> rows;
    boolean mitBargeld = Tabellen.spalteDa(abfrage, "hibdepot_stand", "bargeld");
    if (mitBargeld)
    {
      try
      {
        rows = abfrage.zeilen("select konto_id, tag, abgerufen, quelle, waehrung, summe, bargeld from hibdepot_stand order by konto_id, tag, abgerufen");
      }
      catch (Exception e)
      {
        mitBargeld = false;
        rows = abfrage.zeilen("select konto_id, tag, abgerufen, quelle, waehrung, summe from hibdepot_stand order by konto_id, tag, abgerufen");
      }
    }
    else
      rows = abfrage.zeilen("select konto_id, tag, abgerufen, quelle, waehrung, summe from hibdepot_stand order by konto_id, tag, abgerufen");
    for (Object[] r : rows)
    {
      if (r[0] == null || r[1] == null)
        continue;
      Integer nr = Integer.valueOf(((Number) r[0]).intValue());
      if (ausgeblendet != null && ausgeblendet.contains(nr))
        continue;
      Depot d = depots.get(nr);
      if (d == null)
      {
        d = new Depot(nr.intValue());
        depots.put(nr, d);
      }
      String quelle = r[3] == null ? null : r[3].toString();
      String w = r[4] == null || r[4].toString().trim().length() == 0 ? "EUR" : r[4].toString().trim().toUpperCase(java.util.Locale.ROOT);
      BigDecimal summe = r[5] == null ? null : new BigDecimal(r[5].toString());
      BigDecimal bargeld = mitBargeld && r.length > 6 && r[6] != null ? new BigDecimal(r[6].toString()) : null;
      // Ein Nachtrag wird rueckgerechnet und hat keine Cash-Zeilen: sein Cash ist unbekannt, nicht 0.
      if (QUELLE_NACHTRAG.equals(quelle))
        bargeld = null;
      d.staende.add(new Stand(r[1].toString().trim(), zeit(r[2]), quelle, w, summe, bargeld));
    }

    // Namen, Bank und Quelle aus der Depot-Tabelle; fehlt sie oder ein Eintrag, bleibt "Depot <Nummer>"
    try
    {
      List<Object[]> namen = Tabellen.tabelleDa(abfrage, "hibdepot_depot") ? abfrage.zeilen("select id, name, bank, quelle from hibdepot_depot") : new ArrayList<Object[]>();
      for (Object[] r : namen)
      {
        if (r[0] == null)
          continue;
        Depot d = depots.get(Integer.valueOf(((Number) r[0]).intValue()));
        if (d == null)
          continue;
        if (r[1] != null && r[1].toString().trim().length() > 0)
          d.name = r[1].toString().trim();
        if (r[2] != null)
          d.bank = r[2].toString().trim();
        if (r[3] != null)
          d.quelle = r[3].toString().trim();
      }
    }
    catch (Exception e)
    {
      // Namen sind nur Zierde
    }

    List<Depot> result = new ArrayList<Depot>();
    for (Depot d : depots.values())
    {
      if (d.staende.size() > 0)
        result.add(d);
    }
    Collections.sort(result, new Comparator<Depot>()
    {
      public int compare(Depot a, Depot b)
      {
        boolean fa = "FinTS".equals(a.quelle);
        boolean fb = "FinTS".equals(b.quelle);
        if (fa != fb)
          return fa ? -1 : 1;
        int c = a.name.compareToIgnoreCase(b.name);
        return c != 0 ? c : (a.nummer < b.nummer ? -1 : (a.nummer == b.nummer ? 0 : 1));
      }
    });
    return result;
  }

  private static Date zeit(Object o)
  {
    if (o == null)
      return null;
    try
    {
      return new SimpleDateFormat(ZEIT).parse(o.toString().trim());
    }
    catch (ParseException e)
    {
      try
      {
        return new SimpleDateFormat(TAG).parse(o.toString().trim().substring(0, 10));
      }
      catch (Exception e2)
      {
        return null;
      }
    }
  }
}
