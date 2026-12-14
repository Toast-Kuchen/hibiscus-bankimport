package hibiscus.bankimport.gui;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;

import de.willuhn.jameica.gui.Part;
import de.willuhn.jameica.hbci.gui.chart.LineChart;
import de.willuhn.jameica.hbci.gui.chart.LineChartData;
import de.willuhn.jameica.hbci.gui.chart.LineStyle;
import de.willuhn.logging.Logger;
import hibiscus.bankimport.cash.Punkt;

/**
 * Ein Liniendiagramm mit Datum auf der waagerechten Achse, gezeichnet mit den Diagrammen von Hibiscus (die gleichen wie bei den
 * Konto-Auswertungen). Geht das nicht (zum Beispiel, weil die Klassen in dieser Hibiscus-Version fehlen), steht statt des
 * Diagramms ein Hinweistext, und der Rest des Plugins laeuft weiter.
 */
public class Diagramm implements Part
{
  /** Die Linienfarben der Reihe nach, damit mehrere Linien unterscheidbar bleiben. */
  private final static int[][] FARBEN = {
      {0x25, 0x7d, 0xe0}, {0xf4, 0x72, 0x30}, {0x00, 0xb8, 0x94}, {0xf2, 0xa6, 0x00}, {0xee, 0x7f, 0xac}, {0x00, 0x8a, 0x17},
      {0x6a, 0x4c, 0xe2}, {0xec, 0x46, 0x47}, {0x7f, 0x3c, 0x00}, {0x00, 0x7a, 0x9a}};

  private Composite comp = null;
  private LineChart chart = null;
  private String titel = "";

  /** @return wie viele verschiedene Farben es gibt. */
  public static int anzahlFarben()
  {
    return FARBEN.length;
  }

  /**
   * @param i die laufende Nummer der Linie.
   * @return die Farbe als Rot, Gruen, Blau.
   */
  public static int[] farbe(int i)
  {
    return FARBEN[Math.abs(i) % FARBEN.length];
  }

  /**
   * @param name der Name in der Legende.
   * @param punkte die Punkte (Tag und Wert), aufsteigend nach Tag.
   * @param farbe die Farbe oder null.
   * @param treppe true, wenn der Wert bis zum naechsten Punkt gilt (Kontostand); false verbindet die Punkte gerade.
   * @return die Linie.
   */
  public static LineChartData linie(final String name, final List<Punkt> punkte, final int[] farbe, final boolean treppe)
  {
    return linie(name, punkte, farbe, treppe, 2);
  }

  /**
   * @param name der Name in der Legende.
   * @param punkte die Punkte (Tag und Wert), aufsteigend nach Tag.
   * @param farbe die Farbe oder null.
   * @param treppe true, wenn der Wert bis zum naechsten Punkt gilt (Kontostand); false verbindet die Punkte gerade.
   * @param breite die Breite der Linie in Punkten (2 ist die uebliche, 4 eine hervorgehobene).
   * @return die Linie.
   */
  public static LineChartData linie(final String name, final List<Punkt> punkte, final int[] farbe, final boolean treppe, final int breite)
  {
    return new LineChartData()
    {
      public List getData() throws RemoteException
      {
        return punkte;
      }

      public String getLabel() throws RemoteException
      {
        return name;
      }

      public String getDataAttribute() throws RemoteException
      {
        return "wert";
      }

      public String getLabelAttribute() throws RemoteException
      {
        return "tag";
      }

      public boolean getCurve() throws RemoteException
      {
        return !treppe;
      }

      public boolean isLegendEnabled() throws RemoteException
      {
        return true;
      }

      public int getLineWidth() throws RemoteException
      {
        return breite;
      }

      public LineStyle getLineStyle() throws RemoteException
      {
        return LineStyle.SOLID;
      }

      public int[] getColor() throws RemoteException
      {
        return farbe;
      }

      public boolean isFilled() throws RemoteException
      {
        return false;
      }
    };
  }

  /**
   * @see de.willuhn.jameica.gui.Part#paint(org.eclipse.swt.widgets.Composite)
   */
  public void paint(Composite parent) throws RemoteException
  {
    this.comp = Geteilt.huelle(parent);
    try
    {
      this.chart = new LineChart();
      this.chart.setTitle(this.titel);
      this.chart.paint(this.comp);
    }
    catch (Throwable t)
    {
      Logger.error("hibiscus.bankimport: unable to create line chart", t);
      this.chart = null;
      Label l = new Label(this.comp, SWT.WRAP);
      l.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
      l.setText("Das Diagramm kann in dieser Hibiscus-Version nicht gezeigt werden: " + t.getClass().getSimpleName()
          + (t.getMessage() != null ? " " + t.getMessage() : "") + ". Die Zahlen stehen in den Tabellen.");
    }
  }

  /**
   * Zeigt die Linien. Muss im Oberflaechen-Thread laufen.
   * @param titel der Titel des Diagramms.
   * @param linien die Linien; leer zeigt ein leeres Diagramm mit dem Titel.
   */
  public void setze(String titel, List<LineChartData> linien)
  {
    this.titel = titel != null ? titel : "";
    if (this.chart == null || this.comp == null || this.comp.isDisposed())
      return;
    try
    {
      this.chart.removeAllData();
      if (linien.size() == 0)
        this.chart.addData(linie("", new ArrayList<Punkt>(), null, true));
      for (LineChartData l : linien)
        this.chart.addData(l);
      this.chart.setTitle(this.titel);
      this.chart.redraw();
      this.comp.layout(true, true);
    }
    catch (Throwable t)
    {
      Logger.error("hibiscus.bankimport: unable to draw line chart", t);
    }
  }
}
