package hibiscus.bankimport.gui;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.parts.TablePart;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.SimpleContainer;
import de.willuhn.jameica.gui.util.TabGroup;
import de.willuhn.jameica.hbci.gui.chart.LineChartData;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import hibiscus.bankimport.cash.Ausgeblendet;
import hibiscus.bankimport.cash.CashUebersicht;
import hibiscus.bankimport.cash.CashVerteilung;
import hibiscus.bankimport.cash.CashVerlauf;
import hibiscus.bankimport.cash.DepotCashLeser;
import hibiscus.bankimport.cash.KontoZeile;
import hibiscus.bankimport.cash.Punkt;
import hibiscus.bankimport.cash.SpiegelKonten;
import hibiscus.bankimport.kategorien.KategorieKnoten;
import hibiscus.bankimport.kategorien.KategorieQuelle;
import hibiscus.bankimport.kategorien.Kategorien;

/**
 * Die Seite "Banken und Depot-Cash": Oben steht das gesamte Cash (Depots und Offline-Konten), darunter die Reiter. *Uebersicht* (erster
 * Reiter seit 0.12): je Depot eine Zeile (neuester Stand), die Offline-Konten von Hibiscus mit ihrem Saldo und der Verlauf des Cash.
 * *Verteilung*: die Torte mit dem Anteil jedes Depot-Cash und jedes Offline-Kontos, mit Haekchen, Gruppen (Doppelklick oeffnet) und dem
 * Verlauf des Depot-Cash darunter (siehe {@link VerteilungSeite}). *Gespeicherte Staende*: jeder gespeicherte Stand mit Cash, Papieren und Summe.
 * Gelesen wird nur; Import und Daten gehoeren dem Depot-Plugin. Seit 0.13 kann der Nutzer ein Offline-Konto auf dieser Seite ausblenden
 * (siehe {@link Ausgeblendet}); nur diese Auswahl wird in den Einstellungen von Jameica gemerkt.
 */
public class CashPanel
{
  private final Composite comp;
  private final Label gesamt;
  private final Label aufteilung;
  private final Label hinweise;
  private final TabFolder folder;
  private final TablePart depotTabelle;
  private final TablePart kontenTabelle;
  private final TablePart staendeTabelle;
  private final Diagramm diagramm;
  private final VerteilungSeite verteilung;
  private final KategorienBaum kategorienBaum;
  private final Label kategorienHinweis;
  private final KategorieQuelle kategorieQuelle = new HibiscusKategorien();
  private final Ausgeblendet ausgeblendet = new Ausgeblendet(new AusgeblendetSpeicher());

  /** @param parent das Element, in das die Seite kommt (Gittermuster mit einer Spalte). */
  public CashPanel(Composite parent)
  {
    this.comp = new Composite(parent, SWT.NONE);
    GridLayout gl = new GridLayout(1, false);
    gl.marginWidth = 0;
    gl.marginHeight = 0;
    this.comp.setLayout(gl);
    this.comp.setLayoutData(new GridData(GridData.FILL_BOTH));

    this.gesamt = Tabellen.grossesLabel(this.comp);
    this.aufteilung = new Label(this.comp, SWT.WRAP);
    GridData ad = new GridData(GridData.FILL_HORIZONTAL);
    ad.widthHint = 400;
    this.aufteilung.setLayoutData(ad);
    this.hinweise = new Label(this.comp, SWT.WRAP);
    GridData hd = new GridData(GridData.FILL_HORIZONTAL);
    hd.widthHint = 400;
    this.hinweise.setLayoutData(hd);

    Container knoepfe = new SimpleContainer(this.comp);
    ButtonArea buttons = new ButtonArea();
    buttons.addButton(new HilfeButton("Aktualisieren",
        "Liest die Konten, das Cash und die Kategorien neu ein, zum Beispiel nach einem Import oder nach einem neuen Abruf im Depot-Plugin.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            aktualisiere();
          }
        }));
    knoepfe.addButtonArea(buttons);

    this.folder = new TabFolder(this.comp, SWT.NONE);
    this.folder.setLayoutData(new GridData(GridData.FILL_BOTH));
    this.folder.addListener(SWT.Selection, new Listener()
    {
      public void handleEvent(Event event)
      {
        TabItem[] sel = folder.getSelection();
        if (sel.length > 0)
          Tabellen.spaltenAnpassen(sel[0].getControl());
      }
    });

    TabGroup tabUebersicht = new TabGroup(this.folder, "\u00dcbersicht", true);
    this.depotTabelle = new TablePart(new ArrayList<CashUebersicht.Zeile>(), new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        // Doppelklick: die Seite des Depot-Plugins (sie nimmt kein einzelnes Depot entgegen).
        HibiscusDaten.depotOeffnen();
      }
    });
    this.depotTabelle.setSummary(false);
    this.depotTabelle.addColumn("Depot-Cash", "name");
    this.depotTabelle.addColumn("Bank", "bank");
    this.depotTabelle.addColumn("Quelle", "quelle");
    this.depotTabelle.addColumn("Stand vom", "abgerufen", new Formate.DatumZeitFormatter());
    this.depotTabelle.addColumn("Cash", "bargeld", new Formate.ZahlFormatter());
    this.depotTabelle.addColumn("W\u00e4hrung", "waehrung");
    this.depotTabelle.addColumn("Anteil", "anteil", new Formate.AnteilFormatter());
    this.depotTabelle.addColumn("Hinweis", "hinweis");

    this.kontenTabelle = new TablePart(new ArrayList<KontoZeile>(), new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        // Doppelklick: die Ums\u00e4tze des Offline-Kontos in Hibiscus.
        if (context instanceof KontoZeile)
          HibiscusDaten.umsaetzeOeffnen(((KontoZeile) context).getKontoId());
      }
    });
    this.kontenTabelle.setSummary(false);
    this.kontenTabelle.addColumn("Offline-Konto", "name");
    this.kontenTabelle.addColumn("Art", "art");
    this.kontenTabelle.addColumn("Saldo", "saldo", new Formate.ZahlFormatter());
    this.kontenTabelle.addColumn("Stand vom", "saldoDatum", new Formate.DatumFormatter());
    this.kontenTabelle.addColumn("W\u00e4hrung", "waehrung");

    this.diagramm = new Diagramm();
    tabUebersicht.addText("Das Cash der Depots kommt aus den gespeicherten St\u00e4nden des Depot-Plugins (dort wird importiert und abgerufen); "
        + "hier steht es nur zur Ansicht; ein Doppelklick auf ein Depot-Cash \u00f6ffnet die Seite des Depot-Plugins. Darunter die Offline-Konten von Hibiscus "
        + "mit ihrem Saldo; ein Doppelklick auf ein Konto \u00f6ffnet seine Ums\u00e4tze in Hibiscus. Ein Konto, das hier nicht erscheinen soll (zum Beispiel "
        + "eine von Hand gef\u00fchrte Bargeldkasse), blendet \"Konto ausblenden\" aus: Es z\u00e4hlt hier dann nicht in Summe, Liste und Torte; in Hibiscus und "
        + "im Cockpit bleibt es.", true);
    tabUebersicht.addPart(new Geteilt(true, new Geteilt(true, this.depotTabelle, this.kontenTabelle, 55, 45), this.diagramm, 45, 55));
    ButtonArea kontoButtons = new ButtonArea();
    kontoButtons.addButton(new HilfeButton("Konto ausblenden",
        "Blendet das gew\u00e4hlte Offline-Konto auf dieser Seite aus, zum Beispiel eine von Hand gef\u00fchrte Bargeldkasse: Es z\u00e4hlt hier dann nicht mehr "
            + "in Summe, Liste und Torte. In Hibiscus und im Cockpit \u00e4ndert sich nichts.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            Object sel = kontenTabelle.getSelection();
            if (!(sel instanceof KontoZeile))
              throw new ApplicationException("Bitte zuerst ein Offline-Konto in der Tabelle ausw\u00e4hlen.");
            KontoZeile k = (KontoZeile) sel;
            if (!ausgeblendet.ausblenden(k.getKontoId()))
              throw new ApplicationException("Dieses Konto l\u00e4sst sich nicht ausblenden (die Nummer in Hibiscus ist nicht bekannt).");
            aktualisiere();
          }
        }));
    kontoButtons.addButton(new HilfeButton("Ausgeblendete wieder zeigen",
        "Zeigt alle ausgeblendeten Offline-Konten wieder an; sie z\u00e4hlen dann wieder in Summe, Liste und Torte.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            ausgeblendet.alleZeigen();
            aktualisiere();
          }
        }));
    tabUebersicht.addButtonArea(kontoButtons);

    TabGroup tabVerteilung = new TabGroup(this.folder, "Verteilung", true);
    this.verteilung = new VerteilungSeite();
    tabVerteilung.addText("Anteil jedes Depot-Cash und jedes Offline-Kontos am positiven Cash, zuerst in zwei Gruppen (Depot-Cash und Bankkonten). "
        + "Konten im Minus ziehen vom gesamten Cash oben ab, stehen aber nicht in der Torte; Konten in anderer W\u00e4hrung als Euro und Konten, "
        + "deren Saldo kein Cash ist, fehlen ganz (siehe die Hinweise oben).", true);
    tabVerteilung.addPart(this.verteilung);

    TabGroup tabStaende = new TabGroup(this.folder, "Gespeicherte St\u00e4nde", true);
    this.staendeTabelle = new TablePart(new ArrayList<StandZeile>(), new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        // Nichts: die St\u00e4nde sind nur zur Ansicht.
      }
    });
    this.staendeTabelle.setSummary(false);
    this.staendeTabelle.addColumn("Depot", "depot");
    this.staendeTabelle.addColumn("Tag", "tag", new Formate.TagTextFormatter());
    this.staendeTabelle.addColumn("Berechnet/abgerufen", "abgerufen", new Formate.DatumZeitFormatter());
    this.staendeTabelle.addColumn("Cash", "bargeld", new Formate.ZahlFormatter());
    this.staendeTabelle.addColumn("Papiere", "papiere", new Formate.ZahlFormatter());
    this.staendeTabelle.addColumn("Summe mit Cash", "summe", new Formate.ZahlFormatter());
    this.staendeTabelle.addColumn("W\u00e4hrung", "waehrung");
    this.staendeTabelle.addColumn("Quelle", "quelle");
    this.staendeTabelle.addColumn("Hinweis", "hinweis");
    tabStaende.addText("Alle gespeicherten St\u00e4nde der Depots. Das Cash ist der Teil der Summe, der nicht in Papieren steckt. Bei Nachtr\u00e4gen, "
        + "St\u00e4nden von Hand und Berichten nur mit der Summe l\u00e4sst es sich nicht trennen.", true);
    tabStaende.addPart(this.staendeTabelle);

    TabGroup tabKategorien = new TabGroup(this.folder, "Kategorien", true);
    tabKategorien.addText("Die Kategorien aus Hibiscus (Einstellungen: Umsatzkategorien), so wie sie dort jetzt stehen. Es gibt nur diesen einen Baum f\u00fcr alle "
        + "Plugins; hier wird er nur gelesen, ge\u00e4ndert wird er in Hibiscus. \"Neue Kategorie ...\" und ein Doppelklick auf eine Kategorie (oder "
        + "\"In Hibiscus \u00f6ffnen\") \u00f6ffnen dazu die Maske von Hibiscus; danach \"Kategorien neu einlesen\". Die Zuordnung von Buchungen und "
        + "H\u00e4ndlern zu Kategorien folgt sp\u00e4ter.", true);
    this.kategorienHinweis = new Label(tabKategorien.getComposite(), SWT.WRAP);
    GridData kd = new GridData(GridData.FILL_HORIZONTAL);
    kd.widthHint = 400;
    this.kategorienHinweis.setLayoutData(kd);
    this.kategorienBaum = new KategorienBaum(new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        if (context instanceof KategorieKnoten)
          HibiscusDaten.kategorieOeffnen(Integer.valueOf(((KategorieKnoten) context).getId()));
      }
    });
    tabKategorien.addPart(this.kategorienBaum);
    ButtonArea katButtons = new ButtonArea();
    katButtons.addButton(new HilfeButton("Neue Kategorie ...",
        "\u00d6ffnet in Hibiscus die Maske f\u00fcr eine neue Kategorie. Angelegt wird sie dort; danach hier \"Kategorien neu einlesen\".",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            HibiscusDaten.kategorieOeffnen(null);
          }
        }));
    katButtons.addButton(new HilfeButton("In Hibiscus \u00f6ffnen",
        "\u00d6ffnet die gew\u00e4hlte Kategorie in Hibiscus zum Bearbeiten (wie ein Doppelklick auf die Kategorie).",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            KategorieKnoten k = kategorienBaum.gewaehlt();
            if (k == null)
              throw new ApplicationException("Bitte zuerst eine Kategorie in der Liste ausw\u00e4hlen.");
            HibiscusDaten.kategorieOeffnen(Integer.valueOf(k.getId()));
          }
        }));
    katButtons.addButton(new HilfeButton("Kategorien neu einlesen",
        "Liest den Kategoriebaum frisch aus Hibiscus, zum Beispiel nachdem dort eine Kategorie angelegt, umbenannt oder verschoben wurde.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            kategorienLesen();
          }
        }));
    tabKategorien.addButtonArea(katButtons);
  }

  /** Liest den Kategoriebaum aus Hibiscus neu und zeigt ihn. Muss im Oberfl\u00e4chen-Thread laufen. */
  public void kategorienLesen()
  {
    if (this.comp.isDisposed())
      return;
    try
    {
      List<KategorieKnoten> wurzeln = Kategorien.bauen(this.kategorieQuelle.lesen());
      this.kategorienBaum.zeige(wurzeln);
      int n = Kategorien.alle(wurzeln).size();
      this.kategorienHinweis.setText(n == 0 ? "In Hibiscus gibt es noch keine Kategorien." : n + (n == 1 ? " Kategorie" : " Kategorien") + " gelesen.");
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to read categories", e);
      this.kategorienHinweis.setText("Die Kategorien konnten nicht gelesen werden: " + e.getMessage());
    }
    this.comp.layout(true, true);
  }

  /** Eine Zeile der Tabelle "Gespeicherte Staende". */
  public static class StandZeile
  {
    private final String depot;
    private final DepotCashLeser.Stand stand;

    StandZeile(String depot, DepotCashLeser.Stand stand)
    {
      this.depot = depot;
      this.stand = stand;
    }

    public String getDepot()
    {
      return this.depot;
    }

    public String getTag()
    {
      return this.stand.getTag();
    }

    public Date getAbgerufen()
    {
      return this.stand.getAbgerufen();
    }

    public java.math.BigDecimal getBargeld()
    {
      return this.stand.getBargeld();
    }

    public java.math.BigDecimal getPapiere()
    {
      return this.stand.getPapiere();
    }

    public java.math.BigDecimal getSumme()
    {
      return this.stand.getSumme();
    }

    public String getWaehrung()
    {
      return this.stand.getWaehrung();
    }

    public String getQuelle()
    {
      return this.stand.getQuelle();
    }

    public String getHinweis()
    {
      return this.stand.getBargeld() == null ? "nicht getrennt (nur die Summe bekannt)" : null;
    }
  }

  /** @return die Konten als Text: Name, Saldo und W\u00e4hrung, mit Komma getrennt. */
  private static String kontenListe(List<KontoZeile> konten)
  {
    StringBuilder sb = new StringBuilder();
    for (KontoZeile k : konten)
    {
      if (sb.length() > 0)
        sb.append(", ");
      sb.append(k.getName()).append(" (").append(Formate.zahl(k.getSaldo())).append(' ').append(k.getWaehrung());
      if (!k.isZaehltAlsCash() && k.getArt() != null)
        sb.append(", ").append(k.getArt());
      sb.append(')');
    }
    return sb.toString();
  }

  /** @return das Element der Seite. */
  public Composite getComposite()
  {
    return this.comp;
  }

  /** Liest alles neu und zeigt es. Muss im Oberfl\u00e4chen-Thread laufen. */
  public void aktualisiere()
  {
    if (this.comp.isDisposed())
      return;
    List<String> hinweisListe = new ArrayList<String>();
    List<DepotCashLeser.Depot> depots = new ArrayList<DepotCashLeser.Depot>();
    boolean depotPluginDa = true;
    try
    {
      depots = DepotCashLeser.lese(HibiscusDaten.abfrage(), HibiscusDaten.deaktivierte());
    }
    catch (Exception e)
    {
      depotPluginDa = false;
      Logger.info("hibiscus.bankimport: no depot data read (" + e.getMessage() + ")");
    }
    List<KontoZeile> konten = new ArrayList<KontoZeile>();
    int spiegelKonten = 0;
    List<KontoZeile> versteckt = new ArrayList<KontoZeile>();
    try
    {
      konten = HibiscusDaten.offlineKonten();
      // Konten, in die das Depot-Plugin Werte schreibt, sind Kopien dessen, was oben aus dem Depot-Plugin kommt: nicht noch einmal zaehlen.
      int vorher = konten.size();
      konten = SpiegelKonten.ohne(konten, SpiegelKonten.lese(HibiscusDaten.abfrage()));
      spiegelKonten = vorher - konten.size();
      // Konten, die der Nutzer ausgeblendet hat (zum Beispiel eine von Hand gefuehrte Bargeldkasse): hier nicht zaehlen.
      Set<Integer> nummern = this.ausgeblendet.nummern();
      versteckt = Ausgeblendet.nur(konten, nummern);
      konten = Ausgeblendet.ohne(konten, nummern);
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to read offline accounts", e);
      hinweisListe.add("Die Offline-Konten konnten nicht gelesen werden: " + e.getMessage());
    }

    CashUebersicht u = CashUebersicht.berechne(depots, new Date());
    CashVerteilung v = CashVerteilung.berechne(depotPluginDa ? u : null, konten);
    if (v.isGesamtBekannt())
      this.gesamt.setText("Cash gesamt:  " + Formate.zahl(v.getGesamt()) + " EUR");
    else
      this.gesamt.setText("Cash gesamt:  noch kein Cash bekannt");
    StringBuilder teile = new StringBuilder();
    if (!depotPluginDa)
      teile.append("Depot-Cash: kein Depot-Plugin oder noch nichts gespeichert");
    else if (v.getAnzahlDepots() > 0)
      teile.append("davon Depot-Cash ").append(Formate.zahl(v.getSummeDepots())).append(" EUR (").append(v.getAnzahlDepots())
          .append(v.getAnzahlDepots() == 1 ? " Depot)" : " Depots)");
    else
      teile.append("Depot-Cash: noch kein Stand mit Cash");
    if (v.getAnzahlKonten() > 0)
      teile.append(",  Offline-Konten ").append(Formate.zahl(v.getSummeKonten())).append(" EUR (").append(v.getAnzahlKonten())
          .append(v.getAnzahlKonten() == 1 ? " Konto)" : " Konten)");
    if (spiegelKonten > 0)
      teile.append(",  nicht mitgez\u00e4hlt: ").append(spiegelKonten).append(spiegelKonten == 1 ? " Konto" : " Konten")
          .append(" mit Werten aus dem Depot-Plugin");
    if (versteckt.size() > 0)
      teile.append(",  ausgeblendet: ").append(versteckt.size()).append(versteckt.size() == 1 ? " Konto" : " Konten");
    if (v.getImMinus().size() > 0)
      teile.append(",  Konten im Minus ").append(Formate.zahl(v.getSummeImMinus())).append(" EUR (").append(v.getImMinus().size())
          .append(v.getImMinus().size() == 1 ? " Konto, abgezogen)" : " Konten, abgezogen)");
    this.aufteilung.setText(teile.toString());

    if (v.getImMinus().size() > 0)
      hinweisListe.add("Im Minus, vom Cash abgezogen, aber nicht in der Torte (sie zeigt nur Positives): " + kontenListe(v.getImMinus())
          + ". Ohne diese Konten w\u00e4re das Cash " + Formate.zahl(v.getSumme()) + " EUR.");
    if (v.getFremdwaehrung().size() > 0)
      hinweisListe.add("In anderer W\u00e4hrung, nicht in Torte und Summe (Umrechnung folgt): " + kontenListe(v.getFremdwaehrung()) + ".");
    if (v.getKeinCash().size() > 0)
      hinweisListe.add("Kein Cash, nicht in Torte und Summe: " + kontenListe(v.getKeinCash()) + ".");

    if (versteckt.size() > 0)
    {
      StringBuilder namen = new StringBuilder();
      for (KontoZeile k : versteckt)
      {
        if (namen.length() > 0)
          namen.append(", ");
        namen.append(k.getName());
      }
      hinweisListe.add("Ausgeblendet, nicht in Summe, Liste und Torte (in Hibiscus und im Cockpit z\u00e4hlen sie weiter): " + namen
          + ". \"Ausgeblendete wieder zeigen\" holt sie zur\u00fcck.");
    }

    hinweisListe.addAll(u.getHinweise());
    boolean csv = false;
    for (DepotCashLeser.Depot d : depots)
      csv |= "CSV".equals(d.getQuelle());
    if (csv)
      hinweisListe.add("Das Cash bei Trade Republic und Bitpanda ist aus den importierten Zeilen gerechnet und stimmt nur, wenn die Datei am Beginn des Kontos anf\u00e4ngt.");
    StringBuilder sb = new StringBuilder();
    for (String h : hinweisListe)
    {
      if (sb.length() > 0)
        sb.append('\n');
      sb.append("\u2022 ").append(h);
    }
    this.hinweise.setText(sb.toString());
    GridData hd = (GridData) this.hinweise.getLayoutData();
    hd.exclude = sb.length() == 0;
    this.hinweise.setVisible(sb.length() > 0);

    try
    {
      this.verteilung.setze(v, depots);
      this.depotTabelle.removeAll();
      for (CashUebersicht.Zeile z : u.getZeilen())
        this.depotTabelle.addItem(z);
      this.kontenTabelle.removeAll();
      for (KontoZeile k : konten)
        this.kontenTabelle.addItem(k);

      List<StandZeile> stand = new ArrayList<StandZeile>();
      for (DepotCashLeser.Depot d : depots)
      {
        for (DepotCashLeser.Stand s : d.getStaende())
          stand.add(new StandZeile(d.getName(), s));
      }
      java.util.Collections.sort(stand, new java.util.Comparator<StandZeile>()
      {
        public int compare(StandZeile a, StandZeile b)
        {
          int c = b.getTag().compareTo(a.getTag());
          if (c != 0)
            return c;
          c = a.getDepot().compareTo(b.getDepot());
          if (c != 0)
            return c;
          if (a.getAbgerufen() == null || b.getAbgerufen() == null)
            return 0;
          return b.getAbgerufen().compareTo(a.getAbgerufen());
        }
      });
      this.staendeTabelle.removeAll();
      for (StandZeile z : stand)
        this.staendeTabelle.addItem(z);

      List<LineChartData> linien = new ArrayList<LineChartData>();
      List<List<Punkt>> reihen = new ArrayList<List<Punkt>>();
      int i = 0;
      for (DepotCashLeser.Depot d : depots)
      {
        List<Punkt> r = CashVerlauf.reihe(d);
        if (r.size() == 0)
          continue;
        reihen.add(r);
        linien.add(Diagramm.linie(d.getName(), r, Diagramm.farbe(++i), true));
      }
      if (reihen.size() > 1)
        linien.add(0, Diagramm.linie("Summe", CashVerlauf.gesamt(reihen), new int[] {0x20, 0x20, 0x20}, true));
      this.diagramm.setze("Depot-Cash im Verlauf (Euro, Stand bis zum n\u00e4chsten gespeicherten Stand)", linien);
      Tabellen.spaltenAnpassen(this.folder);
      kategorienLesen();
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to build cash page", e);
      this.hinweise.setText("Die Seite konnte nicht erstellt werden: " + e.getMessage());
      hd.exclude = false;
      this.hinweise.setVisible(true);
    }
    this.comp.layout(true, true);
  }
}
