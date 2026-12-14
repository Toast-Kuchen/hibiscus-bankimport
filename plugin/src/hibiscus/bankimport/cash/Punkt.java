package hibiscus.bankimport.cash;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Ein Punkt einer Linie im Diagramm: ein Tag und ein Wert. Die Diagramme von Hibiscus lesen ihn ueber die
 * Eigenschaften {@link #getTag()} und {@link #getWert()}.
 */
public class Punkt
{
  private final Date tag;
  private final BigDecimal wert;

  public Punkt(Date tag, BigDecimal wert)
  {
    this.tag = tag;
    this.wert = wert;
  }

  public Date getTag()
  {
    return this.tag;
  }

  public BigDecimal getWert()
  {
    return this.wert;
  }
}
