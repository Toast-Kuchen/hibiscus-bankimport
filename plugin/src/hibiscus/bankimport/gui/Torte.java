package hibiscus.bankimport.gui;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.MouseMoveListener;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.events.PaintListener;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;

import de.willuhn.jameica.gui.Part;
import de.willuhn.jameica.system.Application;
import hibiscus.bankimport.cash.CashVerteilung;

/**
 * Tortendiagramm, selbst gezeichnet (kein Zusatzpaket noetig): ein Stueck je Depot-Cash und je Offline-Konto, links die Torte, rechts
 * die Legende mit Anteil und Betrag. Ab der neunten Scheibe werden die Reste zu "Weitere" zusammengefasst. Zeigt man mit der Maus auf
 * eine Scheibe, steht Name, Anteil und Betrag im Tooltip. Nur Stuecke mit Betrag groesser 0 kommen vor.
 */
public class Torte implements Part
{
  /** So viele Scheiben mit eigener Farbe gibt es hoechstens, der Rest wird "Weitere". */
  private final static int MAX_SCHEIBEN = Diagramm.anzahlFarben() - 2;
  private final static RGB WEITERE = new RGB(0x87, 0x87, 0x87);
  private final static int RAND = 12;

  private Canvas canvas = null;
  private final List<Scheibe> scheiben = new ArrayList<Scheibe>();
  private String leerText = "Noch kein Cash bekannt.";

  // Geometrie der zuletzt gezeichneten Torte, fuer den Tooltip.
  private int geoX = 0;
  private int geoY = 0;
  private int geoD = 0;

  private static class Scheibe
  {
    private final String name;
    private final BigDecimal wert;
    private final boolean weitere;
    private double von = 0d;
    private double bis = 0d;

    private Scheibe(String name, BigDecimal wert, boolean weitere)
    {
      this.name = name;
      this.wert = wert;
      this.weitere = weitere;
    }
  }

  /**
   * @see de.willuhn.jameica.gui.Part#paint(org.eclipse.swt.widgets.Composite)
   */
  public void paint(Composite parent) throws RemoteException
  {
    this.canvas = new Canvas(parent, SWT.DOUBLE_BUFFERED);
    GridData gd = new GridData(GridData.FILL_BOTH);
    gd.minimumHeight = 260;
    this.canvas.setLayoutData(gd);
    this.canvas.addPaintListener(new PaintListener()
    {
      public void paintControl(PaintEvent e)
      {
        zeichne(e.gc);
      }
    });
    this.canvas.addMouseMoveListener(new MouseMoveListener()
    {
      public void mouseMove(MouseEvent e)
      {
        Scheibe s = scheibeBei(e.x, e.y);
        canvas.setToolTipText(s != null ? beschreibung(s) : null);
      }
    });
  }

  /**
   * Setzt die Stuecke und zeichnet neu. Muss im Oberflaechen-Thread laufen.
   * @param v die Verteilung (die Stuecke kommen nach Betrag absteigend).
   */
  public void setze(CashVerteilung v)
  {
    this.scheiben.clear();
    BigDecimal rest = BigDecimal.ZERO;
    int i = 0;
    for (CashVerteilung.Stueck s : v.getStuecke())
    {
      if (s.getWert() == null || s.getWert().signum() <= 0)
        continue;
      if (i < MAX_SCHEIBEN)
        this.scheiben.add(new Scheibe(s.getName(), s.getWert(), false));
      else
        rest = rest.add(s.getWert());
      ++i;
    }
    if (rest.signum() > 0)
      this.scheiben.add(new Scheibe("Weitere", rest, true));
    if (this.canvas != null && !this.canvas.isDisposed())
      this.canvas.redraw();
  }

  /** @param text was statt der Torte steht, solange es nichts zu zeigen gibt. */
  public void setLeerText(String text)
  {
    this.leerText = text;
    if (this.canvas != null && !this.canvas.isDisposed())
      this.canvas.redraw();
  }

  private BigDecimal summe()
  {
    BigDecimal summe = BigDecimal.ZERO;
    for (Scheibe s : this.scheiben)
      summe = summe.add(s.wert);
    return summe;
  }

  /** Rechnet die Winkel (Grad im Uhrzeigersinn ab oben) der Scheiben aus. */
  private void winkelBerechnen()
  {
    double gesamt = summe().doubleValue();
    double kumuliert = 0d;
    for (int i = 0; i < this.scheiben.size(); ++i)
    {
      Scheibe s = this.scheiben.get(i);
      s.von = Math.round(kumuliert * 360d);
      kumuliert += s.wert.doubleValue() / gesamt;
      s.bis = (i == this.scheiben.size() - 1) ? 360d : Math.round(kumuliert * 360d);
    }
  }

  private Scheibe scheibeBei(int x, int y)
  {
    if (this.scheiben.size() == 0 || this.geoD <= 0 || summe().signum() <= 0)
      return null;
    double cx = this.geoX + this.geoD / 2d;
    double cy = this.geoY + this.geoD / 2d;
    double dx = x - cx;
    double dy = y - cy;
    if (Math.sqrt(dx * dx + dy * dy) > this.geoD / 2d)
      return null;
    double winkel = Math.toDegrees(Math.atan2(dx, -dy)); // 0 oben, im Uhrzeigersinn
    if (winkel < 0)
      winkel += 360d;
    winkelBerechnen();
    for (Scheibe s : this.scheiben)
    {
      if (winkel >= s.von && winkel < s.bis)
        return s;
    }
    return this.scheiben.get(this.scheiben.size() - 1);
  }

  private static NumberFormat prozentFormat()
  {
    NumberFormat pf = NumberFormat.getNumberInstance(Application.getConfig().getLocale());
    pf.setMinimumFractionDigits(1);
    pf.setMaximumFractionDigits(2);
    return pf;
  }

  private String beschreibung(Scheibe s)
  {
    double prozent = s.wert.doubleValue() / summe().doubleValue() * 100d;
    return s.name + ": " + prozentFormat().format(prozent) + " % (" + Formate.zahl(s.wert) + " EUR)";
  }

  private void zeichne(GC gc)
  {
    Point size = this.canvas.getSize();
    gc.setAntialias(SWT.ON);
    gc.setBackground(this.canvas.getBackground());
    gc.fillRectangle(0, 0, size.x, size.y);

    BigDecimal summe = summe();
    this.geoD = 0;
    if (summe.signum() <= 0)
    {
      gc.setForeground(this.canvas.getForeground());
      gc.drawString(this.leerText, 12, 12, true);
      return;
    }

    int d = Math.min(size.y - 2 * RAND, Math.max(60, size.x / 2 - 2 * RAND));
    if (d < 40)
      d = 40;
    int x0 = RAND;
    int y0 = Math.max(RAND, (size.y - d) / 2);
    this.geoX = x0;
    this.geoY = y0;
    this.geoD = d;
    winkelBerechnen();

    Color[] farben = new Color[this.scheiben.size()];
    try
    {
      for (int i = 0; i < farben.length; ++i)
      {
        if (!this.scheiben.get(i).weitere)
        {
          int[] f = Diagramm.farbe(i);
          farben[i] = new Color(gc.getDevice(), f[0], f[1], f[2]);
        }
        else
          farben[i] = new Color(gc.getDevice(), WEITERE);
      }

      for (int i = 0; i < this.scheiben.size(); ++i)
      {
        Scheibe s = this.scheiben.get(i);
        int a0 = (int) s.von;
        int bogen = (int) s.bis - a0;
        if (bogen <= 0)
          continue;
        gc.setBackground(farben[i]);
        if (this.scheiben.size() == 1)
          gc.fillOval(x0, y0, d, d);
        else
        {
          // Start oben (90 Grad), im Uhrzeigersinn (negativer Bogen).
          gc.fillArc(x0, y0, d, d, 90 - a0, -bogen);
          gc.setForeground(this.canvas.getBackground());
          gc.setLineWidth(2);
          gc.drawArc(x0, y0, d, d, 90 - a0, -bogen);
        }
      }

      NumberFormat pf = prozentFormat();
      int lx = x0 + d + 2 * RAND;
      int zeile = gc.getFontMetrics().getHeight() + 8;
      int ly = Math.max(RAND, y0 + d / 2 - (this.scheiben.size() * zeile) / 2);
      gc.setLineWidth(1);
      double gesamt = summe.doubleValue();
      for (int i = 0; i < this.scheiben.size(); ++i)
      {
        Scheibe s = this.scheiben.get(i);
        gc.setBackground(farben[i]);
        gc.fillRectangle(lx, ly + 3, 12, 12);
        gc.setForeground(this.canvas.getForeground());
        String name = s.name.length() > 36 ? s.name.substring(0, 35) + "\u2026" : s.name;
        double prozent = s.wert.doubleValue() / gesamt * 100d;
        gc.drawString(name + "   " + pf.format(prozent) + " %   (" + Formate.zahl(s.wert) + " EUR)", lx + 20, ly, true);
        ly += zeile;
      }
    }
    finally
    {
      for (Color c : farben)
      {
        if (c != null)
          c.dispose();
      }
    }
  }
}
