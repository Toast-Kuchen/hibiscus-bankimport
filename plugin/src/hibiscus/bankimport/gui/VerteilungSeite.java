package hibiscus.bankimport.gui;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.Part;
import de.willuhn.jameica.gui.parts.Button;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.hbci.gui.chart.LineChartData;
import de.willuhn.util.ApplicationException;
import hibiscus.bankimport.cash.CashAuswahl;
import hibiscus.bankimport.cash.CashVerteilung;
import hibiscus.bankimport.cash.DepotCashLeser;
import hibiscus.bankimport.cash.Punkt;

/**
 * Der Reiter "Verteilung": oben links die Torte, oben rechts die Liste mit Haekchen, darunter das Diagramm mit dem Verlauf des Cash der
 * Depots. Die Rechnung steht in {@link CashAuswahl}; diese Klasse zeigt nur.
 * <p>
 * Die Liste zeigt zuerst die Gruppen "Depot-Cash" und "Bankkonten"; ein Doppelklick auf eine Zeile (oder eine Scheibe) oeffnet sie, "Zurueck"
 * geht wieder hinaus, "Alle einzeln" zeigt alle Depots und Konten zusammen. Die Haekchen bestimmen, was die Torte zeigt (die Anteile
 * beziehen sich auf das Angehakte, die Farben der Zeilen bleiben) und welche Depots das Diagramm zeichnet. Ein Klick auf eine Zeile oder
 * Scheibe waehlt sie: die Zeile ist markiert, die Scheibe herausgerueckt, die Linie des Depots dicker. Ein Offline-Konto hat in Hibiscus
 * nur den aktuellen Saldo, deshalb gibt es fuer Konten keinen Verlauf; ein Satz ueber dem Diagramm sagt das.
 */
public class VerteilungSeite implements Part
{
  private final CashAuswahl auswahl = new CashAuswahl(CashVerteilung.berechne(null, null), Diagramm.anzahlFarben() - 2);
  private Map<Integer, List<Punkt>> reihen = new HashMap<Integer, List<Punkt>>();
  private final Torte torte = new Torte();
  private final Diagramm diagramm = new Diagramm();
  private final Button zurueckKnopf;
  private final Button alleKnopf;

  private Composite comp = null;
  private Label pfadText = null;
  private Label summeText = null;
  private Label verlaufText = null;
  private Table tabelle = null;
  /** true, solange die Tabelle gefuellt wird: dann melden ihre Ereignisse nichts. */
  private boolean fuellt = false;
  private double maxAnteil = 0d;

  public VerteilungSeite()
  {
    this.zurueckKnopf = new HilfeButton("Zur\u00fcck", "Geht von der Liste der Depots oder Konten zur\u00fcck zu den beiden Gruppen Depot-Cash und Bankkonten.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            if (auswahl.zurueck())
              neuAnsicht();
          }
        });
    this.alleKnopf = new HilfeButton("Alle einzeln", "Zeigt alle Depots und Konten zusammen in einer Liste, das Gr\u00f6\u00dfte zuerst, ohne die Gruppen.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            auswahl.zeigeAlle();
            neuAnsicht();
          }
        });
  }

  /**
   * @see de.willuhn.jameica.gui.Part#paint(org.eclipse.swt.widgets.Composite)
   */
  public void paint(Composite parent) throws RemoteException
  {
    this.comp = Geteilt.huelle(parent);
    this.pfadText = new Label(this.comp, SWT.WRAP);
    GridData pd = new GridData(GridData.FILL_HORIZONTAL);
    pd.widthHint = 400;
    this.pfadText.setLayoutData(pd);

    SashForm senkrecht = new SashForm(this.comp, SWT.VERTICAL);
    senkrecht.setLayoutData(new GridData(GridData.FILL_BOTH));
    SashForm oben = new SashForm(senkrecht, SWT.HORIZONTAL);

    this.torte.setHoerer(new Torte.Hoerer()
    {
      public void gewaehlt(String schluessel)
      {
        auswahl.waehle(schluessel);
        markiereZeile();
        ohneTabelle();
      }

      public void geoeffnet(String schluessel)
      {
        oeffnen(schluessel);
      }
    });
    this.torte.paint(Geteilt.huelle(oben));

    Composite liste = Geteilt.huelle(oben);
    this.tabelle = new Table(liste, SWT.CHECK | SWT.FULL_SELECTION | SWT.BORDER | SWT.V_SCROLL | SWT.SINGLE);
    this.tabelle.setLayoutData(new GridData(GridData.FILL_BOTH));
    this.tabelle.setHeaderVisible(true);
    this.tabelle.setData(Tabellen.FEST, Boolean.TRUE);
    HilfeButton.setze(this.tabelle, "H\u00e4kchen bestimmen, was die Torte und das Diagramm zeigen. Ein Klick w\u00e4hlt eine Zeile, ein Doppelklick auf eine Gruppe \u00f6ffnet sie.");
    spalte("Name");
    TableColumn rechts = spalte("Betrag (EUR)");
    rechts.setAlignment(SWT.RIGHT);
    spalte("Anteil");
    this.tabelle.addListener(SWT.Resize, new Listener()
    {
      public void handleEvent(Event event)
      {
        spaltenbreite();
      }
    });
    this.tabelle.addListener(SWT.PaintItem, new Listener()
    {
      public void handleEvent(Event event)
      {
        zeichneAnteil(event);
      }
    });
    this.tabelle.addListener(SWT.Selection, new Listener()
    {
      public void handleEvent(Event event)
      {
        if (fuellt || !(event.item instanceof TableItem) || !(event.item.getData() instanceof CashAuswahl.Zeile))
          return;
        TableItem it = (TableItem) event.item;
        CashAuswahl.Zeile z = (CashAuswahl.Zeile) it.getData();
        if (event.detail == SWT.CHECK)
        {
          auswahl.haken(z.getSchluessel(), it.getChecked());
          neuAnsicht();
        }
        else
        {
          auswahl.waehle(z.getSchluessel());
          ohneTabelle();
        }
      }
    });
    Listener oeffnen = new Listener()
    {
      public void handleEvent(Event event)
      {
        TableItem it = null;
        if (event.type == SWT.MouseDoubleClick)
          it = tabelle.getItem(new Point(event.x, event.y));
        else if (tabelle.getSelectionCount() > 0)
          it = tabelle.getSelection()[0];
        if (it != null && it.getData() instanceof CashAuswahl.Zeile)
          oeffnen(((CashAuswahl.Zeile) it.getData()).getSchluessel());
      }
    };
    this.tabelle.addListener(SWT.MouseDoubleClick, oeffnen);
    this.tabelle.addListener(SWT.DefaultSelection, oeffnen);

    this.summeText = new Label(liste, SWT.WRAP);
    GridData sd = new GridData(GridData.FILL_HORIZONTAL);
    sd.widthHint = 300;
    this.summeText.setLayoutData(sd);
    ButtonArea knoepfe = new ButtonArea();
    knoepfe.addButton(this.zurueckKnopf);
    knoepfe.addButton(this.alleKnopf);
    knoepfe.paint(liste);
    oben.setWeights(new int[] {45, 55});

    Composite unten = Geteilt.huelle(senkrecht);
    this.verlaufText = new Label(unten, SWT.WRAP);
    GridData vd = new GridData(GridData.FILL_HORIZONTAL);
    vd.widthHint = 400;
    this.verlaufText.setLayoutData(vd);
    this.diagramm.paint(unten);
    senkrecht.setWeights(new int[] {58, 42});

    neuAnsicht();
  }

  private TableColumn spalte(String titel)
  {
    TableColumn c = new TableColumn(this.tabelle, SWT.NONE);
    c.setText(titel);
    c.setWidth(120);
    return c;
  }

  /** Die ersten zwei Spalten nach dem Inhalt, die dritte (Anteil mit Balken) bekommt den Rest. */
  private void spaltenbreite()
  {
    if (this.tabelle == null || this.tabelle.isDisposed() || this.tabelle.getColumnCount() < 3)
      return;
    TableColumn c0 = this.tabelle.getColumn(0);
    TableColumn c1 = this.tabelle.getColumn(1);
    c0.pack();
    c1.pack();
    if (c0.getWidth() < 150)
      c0.setWidth(150);
    if (c1.getWidth() < 100)
      c1.setWidth(100);
    int rest = this.tabelle.getClientArea().width - c0.getWidth() - c1.getWidth();
    this.tabelle.getColumn(2).setWidth(Math.max(150, rest));
  }

  /**
   * Nimmt neu gelesene Daten und zeigt sie. Haekchen, Ebene und gewaehlte Zeile bleiben, soweit es sie noch gibt. Muss im
   * Oberflaechen-Thread laufen.
   * @param v die Verteilung des Cash.
   * @param depots die gelesenen Depots (fuer den Verlauf); null: keine.
   */
  public void setze(CashVerteilung v, List<DepotCashLeser.Depot> depots)
  {
    this.auswahl.ersetze(v);
    this.reihen = CashAuswahl.reihenNachNummer(depots);
    neuAnsicht();
  }

  private boolean da()
  {
    return this.comp != null && !this.comp.isDisposed() && this.tabelle != null && !this.tabelle.isDisposed();
  }

  private void oeffnen(String schluessel)
  {
    if (this.auswahl.oeffne(schluessel))
      neuAnsicht();
  }

  /** Alles neu zeigen: Liste, Torte, Texte, Diagramm, Knoepfe. */
  private void neuAnsicht()
  {
    if (!da())
      return;
    fuelleTabelle();
    ohneTabelle();
    this.zurueckKnopf.setEnabled(this.auswahl.kannZurueck());
    this.alleKnopf.setEnabled(this.auswahl.kannAlleZeigen());
    String hinweis;
    if (this.auswahl.zeigtGruppen())
      hinweis = "Doppelklick auf eine Zeile oder Scheibe zeigt, woraus sie besteht.";
    else if (this.auswahl.kannZurueck())
      hinweis = "\"Zur\u00fcck\" geht zu den beiden Gruppen.";
    else
      hinweis = "";
    this.pfadText.setText(this.auswahl.getPfad() + ": " + hinweis + (hinweis.length() > 0 ? " " : "")
        + "Ein Klick w\u00e4hlt eine Zeile; die H\u00e4kchen bestimmen, was die Torte und das Diagramm zeigen (die Anteile beziehen sich auf das Angehakte).");
    this.comp.layout(true, true);
  }

  /** Alles ausser der Liste neu zeigen (nach einem Klick auf eine Zeile oder Scheibe): Torte, Summe, Verlaufstext und Diagramm. */
  private void ohneTabelle()
  {
    if (!da())
      return;
    this.torte.setze(this.auswahl.torte());
    this.torte.setGewaehlt(this.auswahl.getGewaehlt());
    BigDecimal alle = BigDecimal.ZERO;
    for (CashAuswahl.Zeile z : this.auswahl.zeilen())
      alle = alle.add(z.getWert());
    BigDecimal an = this.auswahl.getSummeAngehakt();
    if (alle.signum() <= 0)
      this.summeText.setText("Noch kein Cash bekannt.");
    else if (an.compareTo(alle) == 0)
      this.summeText.setText("Angehakt zusammen: " + Formate.zahl(an) + " EUR");
    else
      this.summeText.setText("Angehakt zusammen: " + Formate.zahl(an) + " EUR von " + Formate.zahl(alle) + " EUR");
    this.verlaufText.setText(this.auswahl.verlaufText());

    List<LineChartData> daten = new ArrayList<LineChartData>();
    for (CashAuswahl.Linie l : this.auswahl.linien(this.reihen))
    {
      int[] farbe = l.getFarbe() < 0 ? new int[] {0x20, 0x20, 0x20} : Diagramm.farbe(l.getFarbe());
      daten.add(Diagramm.linie(l.getName(), l.getPunkte(), farbe, true, l.isHervorgehoben() ? 4 : 2));
    }
    this.diagramm.setze("Depot-Cash im Verlauf (Euro, Stand bis zum n\u00e4chsten gespeicherten Stand)", daten);
    this.comp.layout(true, true);
  }

  /** Markiert in der Liste die gewaehlte Zeile (ohne ein Ereignis auszuloesen). */
  private void markiereZeile()
  {
    if (!da())
      return;
    this.fuellt = true;
    try
    {
      String g = this.auswahl.getGewaehlt();
      this.tabelle.deselectAll();
      for (int i = 0; i < this.tabelle.getItemCount(); ++i)
      {
        Object d = this.tabelle.getItem(i).getData();
        if (g != null && d instanceof CashAuswahl.Zeile && ((CashAuswahl.Zeile) d).getSchluessel().equals(g))
        {
          this.tabelle.setSelection(i);
          this.tabelle.showItem(this.tabelle.getItem(i));
        }
      }
    }
    finally
    {
      this.fuellt = false;
    }
  }

  private void fuelleTabelle()
  {
    this.fuellt = true;
    try
    {
      this.tabelle.setRedraw(false);
      this.tabelle.removeAll();
      this.maxAnteil = 0d;
      Color grau = this.tabelle.getDisplay().getSystemColor(SWT.COLOR_DARK_GRAY);
      for (CashAuswahl.Zeile z : this.auswahl.zeilen())
      {
        TableItem it = new TableItem(this.tabelle, SWT.NONE);
        it.setData(z);
        it.setText(0, z.isGruppe() ? z.getName() + "  (" + z.getAnzahl() + ")" : z.getName());
        it.setText(1, Formate.zahl(z.getWert()));
        it.setChecked(z.getHaken() != CashAuswahl.HAKEN_KEINER);
        it.setGrayed(z.getHaken() == CashAuswahl.HAKEN_TEILS);
        if (z.getHaken() == CashAuswahl.HAKEN_KEINER)
          it.setForeground(grau);
        this.maxAnteil = Math.max(this.maxAnteil, z.getAnteil().doubleValue());
      }
      spaltenbreite();
    }
    finally
    {
      this.tabelle.setRedraw(true);
      this.fuellt = false;
    }
    markiereZeile();
  }

  /** Schreibt in die Spalte Anteil den Prozentwert und einen Balken in der Farbe der Zeile (nicht angehakte Zeilen bleiben leer). */
  private void zeichneAnteil(Event event)
  {
    if (event.index != 2 || !(event.item instanceof TableItem) || !(event.item.getData() instanceof CashAuswahl.Zeile))
      return;
    TableItem it = (TableItem) event.item;
    CashAuswahl.Zeile z = (CashAuswahl.Zeile) it.getData();
    if (z.getHaken() == CashAuswahl.HAKEN_KEINER || z.getAnteil().signum() <= 0)
      return;
    Rectangle b = it.getBounds(2);
    GC gc = event.gc;
    String text = Formate.zahl(z.getAnteil()) + " %";
    Point ext = gc.textExtent(text);
    int textBreite = gc.textExtent("100,00 %").x + 8;
    int platz = b.width - textBreite - 12;
    if (this.maxAnteil > 0 && platz > 4)
    {
      int laenge = (int) Math.round(platz * Math.min(1d, z.getAnteil().doubleValue() / this.maxAnteil));
      int[] f = z.getFarbe() >= 0 ? Diagramm.farbe(z.getFarbe()) : new int[] {0x87, 0x87, 0x87};
      Color c = new Color(gc.getDevice(), f[0], f[1], f[2]);
      try
      {
        gc.setBackground(c);
        gc.fillRectangle(b.x + textBreite + 4, b.y + (b.height - 8) / 2, Math.max(1, laenge), 8);
      }
      finally
      {
        c.dispose();
      }
    }
    gc.setForeground(this.tabelle.getForeground());
    gc.drawString(text, b.x + 4, b.y + (b.height - ext.y) / 2, true);
  }
}
