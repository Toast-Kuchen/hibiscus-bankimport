package hibiscus.bankimport.gui;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseAdapter;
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
import hibiscus.bankimport.cash.CashAuswahl;

/**
 * Tortendiagramm, selbst gezeichnet (kein Zusatzpaket noetig). Die Scheiben kommen fertig aus {@link CashAuswahl#torte()}, mit der Farbe
 * der Zeile in der Liste; die Torte zeichnet nur. Zeigt man mit der Maus auf eine Scheibe, steht Name, Anteil und Betrag im Tooltip. Ein
 * Klick waehlt die Scheibe (sie ist dann herausgerueckt), ein Doppelklick oeffnet sie wie ein Doppelklick auf die Zeile; beides meldet
 * die Torte dem {@link Hoerer}. "Weitere" (mehrere Zeilen zusammen) hat keine Kennung und reagiert nicht.
 */
public class Torte implements Part
{
  /** Wer wissen will, welche Scheibe angeklickt wurde. */
  public interface Hoerer
  {
    /** @param schluessel die Kennung der Zeile hinter der Scheibe, ein Klick. */
    void gewaehlt(String schluessel);

    /** @param schluessel die Kennung der Zeile hinter der Scheibe, ein Doppelklick. */
    void geoeffnet(String schluessel);
  }

  private final static RGB WEITERE = new RGB(0x87, 0x87, 0x87);
  private final static int RAND = 12;
  /** So weit (in Punkten) ist die gewaehlte Scheibe herausgerueckt. */
  private final static int HERAUS = 10;

  private Canvas canvas = null;
  private final List<Stueck> scheiben = new ArrayList<Stueck>();
  private String gewaehlt = null;
  private String leerText = "Noch kein Cash bekannt.";
  private Hoerer hoerer = null;

  // Geometrie der zuletzt gezeichneten Torte, fuer Tooltip und Klick.
  private int geoX = 0;
  private int geoY = 0;
  private int geoD = 0;

  private static class Stueck
  {
    private final CashAuswahl.Scheibe scheibe;
    private double von = 0d;
    private double bis = 0d;

    private Stueck(CashAuswahl.Scheibe scheibe)
    {
      this.scheibe = scheibe;
    }
  }

  /** @param hoerer wer die Klicks erfaehrt (null: niemand). */
  public void setHoerer(Hoerer hoerer)
  {
    this.hoerer = hoerer;
  }

  /**
   * @see de.willuhn.jameica.gui.Part#paint(org.eclipse.swt.widgets.Composite)
   */
  public void paint(Composite parent) throws RemoteException
  {
    this.canvas = new Canvas(parent, SWT.DOUBLE_BUFFERED);
    GridData gd = new GridData(GridData.FILL_BOTH);
    gd.minimumHeight = 220;
    gd.minimumWidth = 220;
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
        Stueck s = scheibeBei(e.x, e.y);
        canvas.setToolTipText(s != null ? beschreibung(s) : null);
      }
    });
    this.canvas.addMouseListener(new MouseAdapter()
    {
      public void mouseDown(MouseEvent e)
      {
        Stueck s = scheibeBei(e.x, e.y);
        if (s != null && s.scheibe.getSchluessel() != null && hoerer != null)
          hoerer.gewaehlt(s.scheibe.getSchluessel());
      }

      public void mouseDoubleClick(MouseEvent e)
      {
        Stueck s = scheibeBei(e.x, e.y);
        if (s != null && s.scheibe.getSchluessel() != null && hoerer != null)
          hoerer.geoeffnet(s.scheibe.getSchluessel());
      }
    });
  }

  /**
   * Setzt die Scheiben und zeichnet neu. Muss im Oberflaechen-Thread laufen.
   * @param liste die Scheiben aus {@link CashAuswahl#torte()}.
   */
  public void setze(List<CashAuswahl.Scheibe> liste)
  {
    this.scheiben.clear();
    for (CashAuswahl.Scheibe s : liste)
    {
      if (s.getWert() != null && s.getWert().signum() > 0)
        this.scheiben.add(new Stueck(s));
    }
    neuZeichnen();
  }

  /**
   * Rueckt die Scheibe einer Zeile heraus. Muss im Oberflaechen-Thread laufen.
   * @param schluessel die Kennung der Zeile oder null fuer keine.
   */
  public void setGewaehlt(String schluessel)
  {
    this.gewaehlt = schluessel;
    neuZeichnen();
  }

  /** @param text was statt der Torte steht, solange es nichts zu zeigen gibt. */
  public void setLeerText(String text)
  {
    this.leerText = text;
    neuZeichnen();
  }

  private void neuZeichnen()
  {
    if (this.canvas != null && !this.canvas.isDisposed())
      this.canvas.redraw();
  }

  private BigDecimal summe()
  {
    BigDecimal summe = BigDecimal.ZERO;
    for (Stueck s : this.scheiben)
      summe = summe.add(s.scheibe.getWert());
    return summe;
  }

  /** Rechnet die Winkel (Grad im Uhrzeigersinn ab oben) der Scheiben aus. */
  private void winkelBerechnen()
  {
    double gesamt = summe().doubleValue();
    double kumuliert = 0d;
    for (int i = 0; i < this.scheiben.size(); ++i)
    {
      Stueck s = this.scheiben.get(i);
      s.von = Math.round(kumuliert * 360d);
      kumuliert += s.scheibe.getWert().doubleValue() / gesamt;
      s.bis = (i == this.scheiben.size() - 1) ? 360d : Math.round(kumuliert * 360d);
    }
  }

  private Stueck scheibeBei(int x, int y)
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
    for (Stueck s : this.scheiben)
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

  private String beschreibung(Stueck s)
  {
    double prozent = s.scheibe.getWert().doubleValue() / summe().doubleValue() * 100d;
    return s.scheibe.getName() + ": " + prozentFormat().format(prozent) + " % (" + Formate.zahl(s.scheibe.getWert()) + " EUR)";
  }

  private static RGB farbeVon(CashAuswahl.Scheibe s)
  {
    if (s.getFarbe() < 0)
      return WEITERE;
    int[] f = Diagramm.farbe(s.getFarbe());
    return new RGB(f[0], f[1], f[2]);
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

    int d = Math.min(size.x, size.y) - 2 * RAND - 2 * HERAUS;
    if (d < 40)
      d = 40;
    int x0 = Math.max(RAND + HERAUS, (size.x - d) / 2);
    int y0 = Math.max(RAND + HERAUS, (size.y - d) / 2);
    this.geoX = x0;
    this.geoY = y0;
    this.geoD = d;
    winkelBerechnen();

    Color[] farben = new Color[this.scheiben.size()];
    try
    {
      for (int i = 0; i < farben.length; ++i)
        farben[i] = new Color(gc.getDevice(), farbeVon(this.scheiben.get(i).scheibe));

      for (int i = 0; i < this.scheiben.size(); ++i)
      {
        Stueck s = this.scheiben.get(i);
        int a0 = (int) s.von;
        int bogen = (int) s.bis - a0;
        if (bogen <= 0)
          continue;
        int ox = 0;
        int oy = 0;
        if (this.gewaehlt != null && this.gewaehlt.equals(s.scheibe.getSchluessel()) && this.scheiben.size() > 1)
        {
          double mitte = Math.toRadians((s.von + s.bis) / 2d);
          ox = (int) Math.round(Math.sin(mitte) * HERAUS);
          oy = (int) Math.round(-Math.cos(mitte) * HERAUS);
        }
        gc.setBackground(farben[i]);
        if (this.scheiben.size() == 1)
          gc.fillOval(x0, y0, d, d);
        else
        {
          // Start oben (90 Grad), im Uhrzeigersinn (negativer Bogen).
          gc.fillArc(x0 + ox, y0 + oy, d, d, 90 - a0, -bogen);
          gc.setForeground(this.canvas.getBackground());
          gc.setLineWidth(2);
          gc.drawArc(x0 + ox, y0 + oy, d, d, 90 - a0, -bogen);
        }
        if (bogen >= 28)
          beschrifte(gc, s, bogen, x0 + ox, y0 + oy, d, summe, farben[i]);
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

  /** Schreibt den Anteil in eine grosse Scheibe, hell oder dunkel, je nach Farbe. */
  private void beschrifte(GC gc, Stueck s, int bogen, int x0, int y0, int d, BigDecimal summe, Color farbe)
  {
    double mitte = Math.toRadians((s.von + s.bis) / 2d);
    double r = d / 2d * 0.62d;
    int cx = (int) Math.round(x0 + d / 2d + Math.sin(mitte) * r);
    int cy = (int) Math.round(y0 + d / 2d - Math.cos(mitte) * r);
    double prozent = s.scheibe.getWert().doubleValue() / summe.doubleValue() * 100d;
    NumberFormat pf = NumberFormat.getNumberInstance(Application.getConfig().getLocale());
    pf.setMinimumFractionDigits(0);
    pf.setMaximumFractionDigits(1);
    String text = pf.format(prozent) + " %";
    Point ext = gc.textExtent(text);
    double hell = 0.299d * farbe.getRed() + 0.587d * farbe.getGreen() + 0.114d * farbe.getBlue();
    gc.setForeground(gc.getDevice().getSystemColor(hell > 150d ? SWT.COLOR_BLACK : SWT.COLOR_WHITE));
    gc.drawString(text, cx - ext.x / 2, cy - ext.y / 2, true);
  }
}
