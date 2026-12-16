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
  private final boolean zaehltAlsCash;
  private final int kontoId;

  /**
   * @param name die Bezeichnung des Kontos.
   * @param art die Kontoart (zum Beispiel Kreditkartenkonto).
   * @param saldo der Saldo oder null.
   * @param saldoDatum der Tag des Saldos oder null.
   * @param waehrung die Waehrung, ohne Angabe EUR.
   */
  public KontoZeile(String name, String art, BigDecimal saldo, Date saldoDatum, String waehrung)
  {
    this(name, art, saldo, saldoDatum, waehrung, true);
  }

  /**
   * @param name die Bezeichnung des Kontos.
   * @param art die Kontoart (zum Beispiel Kreditkartenkonto).
   * @param saldo der Saldo oder null.
   * @param saldoDatum der Tag des Saldos oder null.
   * @param waehrung die Waehrung, ohne Angabe EUR.
   * @param zaehltAlsCash false bei Konten, deren Saldo kein Cash ist (Wertpapierdepot, Darlehen, Bausparvertrag, Versicherung).
   */
  public KontoZeile(String name, String art, BigDecimal saldo, Date saldoDatum, String waehrung, boolean zaehltAlsCash)
  {
    this(name, art, saldo, saldoDatum, waehrung, zaehltAlsCash, -1);
  }

  /**
   * @param name die Bezeichnung des Kontos.
   * @param art die Kontoart (zum Beispiel Kreditkartenkonto).
   * @param saldo der Saldo oder null.
   * @param saldoDatum der Tag des Saldos oder null.
   * @param waehrung die Waehrung, ohne Angabe EUR.
   * @param zaehltAlsCash false bei Konten, deren Saldo kein Cash ist (Wertpapierdepot, Darlehen, Bausparvertrag, Versicherung).
   * @param kontoId die Nummer des Kontos in Hibiscus (zum Oeffnen seiner Umsaetze) oder -1, wenn sie nicht bekannt ist.
   */
  public KontoZeile(String name, String art, BigDecimal saldo, Date saldoDatum, String waehrung, boolean zaehltAlsCash, int kontoId)
  {
    this.kontoId = kontoId;
    this.zaehltAlsCash = zaehltAlsCash;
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

  /** @return die Nummer des Kontos in Hibiscus oder -1, wenn sie nicht bekannt ist. */
  public int getKontoId()
  {
    return this.kontoId;
  }

  /** @return false bei Konten, deren Saldo kein Cash ist (Depot, Darlehen, Bausparvertrag, Versicherung); sie kommen nicht in die Torte. */
  public boolean isZaehltAlsCash()
  {
    return this.zaehltAlsCash;
  }
}
