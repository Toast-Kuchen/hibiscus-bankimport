package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.util.Date;

/** Eine Zeile der Tabelle der Konten: ein Offline-Konto von Hibiscus mit seinem Saldo. */
public class KontoZeile
{
  private final String name;
  private final String art;
  private final BigDecimal saldo;
  private final Date saldoDatum;
  private final String waehrung;

  /**
   * @param name die Bezeichnung des Kontos.
   * @param art die Kontoart (zum Beispiel Kreditkartenkonto).
   * @param saldo der Saldo oder null.
   * @param saldoDatum der Tag des Saldos oder null.
   * @param waehrung die Waehrung, ohne Angabe EUR.
   */
  public KontoZeile(String name, String art, BigDecimal saldo, Date saldoDatum, String waehrung)
  {
    this.name = name;
    this.art = art;
    this.saldo = saldo;
    this.saldoDatum = saldoDatum;
    this.waehrung = waehrung != null && waehrung.trim().length() > 0 ? waehrung.trim() : "EUR";
  }

  public String getName()
  {
    return this.name;
  }

  public String getArt()
  {
    return this.art;
  }

  public BigDecimal getSaldo()
  {
    return this.saldo;
  }

  public Date getSaldoDatum()
  {
    return this.saldoDatum;
  }

  public String getWaehrung()
  {
    return this.waehrung;
  }
}
