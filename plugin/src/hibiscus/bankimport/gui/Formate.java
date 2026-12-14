package hibiscus.bankimport.gui;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;

import de.willuhn.jameica.gui.formatter.Formatter;
import de.willuhn.jameica.system.Application;

/** Formatierung von Zahlen und Daten im Landesformat fuer die Tabellen. */
public class Formate
{
  /** Formatiert Zahlen mit zwei Nachkommastellen im Landesformat. Leer bleibt leer. */
  public static class ZahlFormatter implements Formatter
  {
    public String format(Object o)
    {
      if (!(o instanceof BigDecimal))
        return "";
      return zahl((BigDecimal) o);
    }
  }

  /** @return die Zahl im Landesformat mit zwei Nachkommastellen. */
  public static String zahl(BigDecimal b)
  {
    NumberFormat nf = NumberFormat.getNumberInstance(Application.getConfig().getLocale());
    nf.setMinimumFractionDigits(2);
    nf.setMaximumFractionDigits(2);
    return nf.format(b);
  }

  /** Zeigt den Anteil in Prozent mit einem kleinen Balken aus Blockzeichen (ein Block je fuenf Prozent, gerundet). */
  public static class AnteilFormatter implements Formatter
  {
    public String format(Object o)
    {
      if (!(o instanceof BigDecimal))
        return "";
      BigDecimal p = (BigDecimal) o;
      int blocks = Math.max(0, Math.min(20, p.divide(new BigDecimal(5), 0, java.math.RoundingMode.HALF_UP).intValue()));
      StringBuilder sb = new StringBuilder(zahl(p)).append(" %");
      if (blocks > 0)
        sb.append("  ");
      for (int i = 0; i < blocks; ++i)
        sb.append('\u2588');
      return sb.toString();
    }
  }

  /** Zeigt einen Tag im Format yyyy-MM-dd im Landesformat, z.B. 30.11.2026. */
  public static class TagTextFormatter implements Formatter
  {
    public String format(Object o)
    {
      if (o == null)
        return "";
      try
      {
        Date d = new java.text.SimpleDateFormat("yyyy-MM-dd").parse(o.toString());
        return DateFormat.getDateInstance(DateFormat.MEDIUM, Application.getConfig().getLocale()).format(d);
      }
      catch (java.text.ParseException e)
      {
        return o.toString();
      }
    }
  }

  /** Formatiert Datum und Uhrzeit. Leer bleibt leer. */
  public static class DatumZeitFormatter implements Formatter
  {
    public String format(Object o)
    {
      if (!(o instanceof Date))
        return "";
      return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Application.getConfig().getLocale()).format((Date) o);
    }
  }

  /** Formatiert ein Datum ohne Uhrzeit. Leer bleibt leer. */
  public static class DatumFormatter implements Formatter
  {
    public String format(Object o)
    {
      if (!(o instanceof Date))
        return "";
      return DateFormat.getDateInstance(DateFormat.MEDIUM, Application.getConfig().getLocale()).format((Date) o);
    }
  }
}
