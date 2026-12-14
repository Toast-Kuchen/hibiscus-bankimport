package hibiscus.bankimport.gui;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TabItem;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.dialogs.YesNoDialog;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.parts.TablePart;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.SimpleContainer;
import de.willuhn.jameica.gui.util.TabGroup;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import hibiscus.bankimport.easybank.Auszug;
import hibiscus.bankimport.easybank.AuszugDatei;
import hibiscus.bankimport.easybank.AuszugKette;
import hibiscus.bankimport.easybank.Buchung;
import hibiscus.bankimport.easybank.Geld;
import hibiscus.bankimport.easybank.KontoInhalt;
import hibiscus.bankimport.easybank.KontoPruefung;
import hibiscus.bankimport.easybank.KontoSuche;

/**
 * Die Seite fuer die monatlichen PDF-Kontoauszuege der easybank-Kreditkarte: PDF waehlen, lesen und kontrollieren (Summen, Folge der
 * Monate), die Buchungen anzeigen und die Offline-Konten von Hibiscus daraufhin pruefen, ob sie zu den Auszuegen passen. Ein Konto
 * laesst sich anlegen, wenn keines passt. Das Eintragen der Umsaetze folgt im naechsten Schritt; bisher wird nichts geschrieben ausser
 * dem Konto auf Knopfdruck nach Rueckfrage.
 */
public class EasybankPanel
{
  private static String letzterOrdner = null;

  private final Composite comp;
  private final Label meldungen;
  private final GridData meldungenDaten;
  private final TabFolder folder;
  private final TablePart dateiTabelle;
  private final TablePart buchungTabelle;
  private final TablePart kontoTabelle;
  private final HilfeButton anlegenKnopf;

  private List<AuszugDatei> dateien = new ArrayList<AuszugDatei>();
  private List<KontoInhalt> konten = new ArrayList<KontoInhalt>();
  private String kontenFehler = null;

  /** @param parent das Element, in das die Seite kommt (Gittermuster mit einer Spalte). */
  public EasybankPanel(Composite parent)
  {
    this.comp = new Composite(parent, SWT.NONE);
    GridLayout gl = new GridLayout(1, false);
    gl.marginWidth = 0;
    gl.marginHeight = 0;
    this.comp.setLayout(gl);
    this.comp.setLayoutData(new GridData(GridData.FILL_BOTH));

    this.meldungen = new Label(this.comp, SWT.WRAP);
    this.meldungenDaten = new GridData(GridData.FILL_HORIZONTAL);
    this.meldungenDaten.widthHint = 400;
    this.meldungen.setLayoutData(this.meldungenDaten);

    Container knoepfe = new SimpleContainer(this.comp);
    ButtonArea buttons = new ButtonArea();
    buttons.addButton(new HilfeButton("PDF w\u00e4hlen ...",
        "Du w\u00e4hlst einen oder mehrere monatliche Kontoausz\u00fcge als PDF. Sie werden nur gelesen, nichts wird ver\u00e4ndert und nichts ins Netz geschickt.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            waehlen();
          }
        }));
    this.anlegenKnopf = new HilfeButton("Konto anlegen",
        "Legt in Hibiscus ein Offline-Konto f\u00fcr die easyBank-Kreditkarte an (ohne IBAN, mit Kontonummer und Bankleitzahl aus dem PDF). "
            + "Der Knopf ist nur aktiv, wenn ein PDF gelesen ist und kein passendes Konto gefunden wurde; vorher wird gefragt.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            anlegen();
          }
        });
    buttons.addButton(this.anlegenKnopf);
    buttons.addButton(new HilfeButton("Konten neu lesen",
        "Liest die Offline-Konten von Hibiscus und ihre Salden neu ein, zum Beispiel nachdem du ein Konto angelegt oder ge\u00e4ndert hast.",
        new Action()
        {
          public void handleAction(Object context) throws ApplicationException
          {
            kontenLesen();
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

    TabGroup tabDateien = new TabGroup(this.folder, "Ausz\u00fcge", true);
    this.dateiTabelle = nurAnsicht();
    this.dateiTabelle.addColumn("Datei", "name");
    this.dateiTabelle.addColumn("Zeitraum", "zeitraum");
    this.dateiTabelle.addColumn("Alter Saldo", "alterSaldo", new Formate.ZahlFormatter());
    this.dateiTabelle.addColumn("Neuer Saldo", "neuerSaldo", new Formate.ZahlFormatter());
    this.dateiTabelle.addColumn("Buchungen", "anzahl");
    this.dateiTabelle.addColumn("Kontrolle", "kontrolle");
    tabDateien.addPart(this.dateiTabelle);

    TabGroup tabBuchungen = new TabGroup(this.folder, "Buchungen", true);
    this.buchungTabelle = nurAnsicht();
    this.buchungTabelle.addColumn("Datum", "datum", new Formate.DatumFormatter());
    this.buchungTabelle.addColumn("Valuta", "valuta", new Formate.DatumFormatter());
    this.buchungTabelle.addColumn("Beschreibung", "beschreibung");
    this.buchungTabelle.addColumn("Betrag", "betrag", new Formate.ZahlFormatter());
    this.buchungTabelle.addColumn("Original", "original");
    this.buchungTabelle.addColumn("Kurs", "kurs");
    this.buchungTabelle.addColumn("Art", "art");
    this.buchungTabelle.addColumn("Auszug", "auszug");
    tabBuchungen.addPart(this.buchungTabelle);

    TabGroup tabKonten = new TabGroup(this.folder, "Konten", true);
    tabKonten.addText("Die Offline-Konten von Hibiscus und was darin steht. Die Spalte \"Passt?\" sagt, ob ein Konto zu den gew\u00e4hlten PDFs passt. "
        + "Es wird nur gelesen.", true);
    this.kontoTabelle = nurAnsicht();
    this.kontoTabelle.addColumn("Konto", "name");
    this.kontoTabelle.addColumn("Kontonummer", "kontonummer");
    this.kontoTabelle.addColumn("Art", "art");
    this.kontoTabelle.addColumn("Saldo", "saldo", new Formate.ZahlFormatter());
    this.kontoTabelle.addColumn("Ums\u00e4tze", "anzahl");
    this.kontoTabelle.addColumn("Erster", "erster", new Formate.DatumFormatter());
    this.kontoTabelle.addColumn("Letzter", "letzter", new Formate.DatumFormatter());
    this.kontoTabelle.addColumn("Passt?", "urteil");
    tabKonten.addPart(this.kontoTabelle);

    kontenLesen();
    aktualisiere();
  }

  private static void zeile(TablePart t, Object zeile)
  {
    try
    {
      t.addItem(zeile);
    }
    catch (java.rmi.RemoteException e)
    {
      Logger.error("hibiscus.bankimport: unable to add table row", e);
    }
  }

  private static TablePart nurAnsicht()
  {
    TablePart t = new TablePart(new ArrayList<Object>(), new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        // Nichts: die Zeilen sind nur zur Ansicht.
      }
    });
    t.setSummary(false);
    return t;
  }

  private void kontenLesen()
  {
    this.kontenFehler = null;
    try
    {
      this.konten = OfflineKontenLeser.lesen();
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to read offline accounts", e);
      this.konten = new ArrayList<KontoInhalt>();
      this.kontenFehler = "Die Offline-Konten konnten nicht gelesen werden: " + e.getMessage();
    }
  }

  private void waehlen()
  {
    FileDialog fd = new FileDialog(GUI.getShell(), SWT.OPEN | SWT.MULTI);
    fd.setText("Kontoausz\u00fcge der easybank-Kreditkarte (PDF) w\u00e4hlen");
    fd.setFilterExtensions(new String[] {"*.pdf", "*.*"});
    fd.setFilterNames(new String[] {"PDF-Dateien", "Alle Dateien"});
    if (letzterOrdner != null)
      fd.setFilterPath(letzterOrdner);
    String erste = fd.open();
    if (erste == null)
      return;
    letzterOrdner = fd.getFilterPath();
    List<AuszugDatei> neu = new ArrayList<AuszugDatei>();
    for (String name : fd.getFileNames())
      neu.add(AuszugDatei.lesen(new File(fd.getFilterPath(), name)));
    this.dateien = neu;
    aktualisiere();
    Tabellen.spaltenAnpassen(this.folder);
  }

  private void anlegen() throws ApplicationException
  {
    List<Auszug> auszuege = gelesene();
    if (auszuege.isEmpty())
      throw new ApplicationException("Erst ein PDF w\u00e4hlen, aus dem Kontonummer und Bankleitzahl kommen.");
    if (!KontoSuche.kandidaten(this.konten, auszuege).isEmpty())
      throw new ApplicationException("Es gibt schon ein passendes Konto, ein neues wird nicht angelegt.");
    Auszug a = auszuege.get(0);
    try
    {
      YesNoDialog d = new YesNoDialog(YesNoDialog.POSITION_CENTER);
      d.setTitle("Konto anlegen");
      d.setText("In Hibiscus wird ein Offline-Konto \"" + KontoAnleger.BEZEICHNUNG + "\" angelegt (Kreditkartenkonto, ohne IBAN, Kontonummer aus dem PDF). "
          + "Soll das Konto angelegt werden?");
      Boolean ja = (Boolean) d.open();
      if (ja == null || !ja.booleanValue())
        return;
      KontoAnleger.anlegen(a);
      GUI.getStatusBar().setSuccessText("Das Konto \"" + KontoAnleger.BEZEICHNUNG + "\" wurde angelegt.");
    }
    catch (ApplicationException e)
    {
      throw e;
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to create offline account", e);
      throw new ApplicationException("Das Konto konnte nicht angelegt werden: " + e.getMessage());
    }
    kontenLesen();
    aktualisiere();
  }

  /** @return die gelesenen Ausz\u00fcge nach Zeitraum sortiert. */
  private List<Auszug> gelesene()
  {
    List<Auszug> r = new ArrayList<Auszug>();
    for (AuszugDatei d : this.dateien)
      if (d.getAuszug() != null)
        r.add(d.getAuszug());
    return AuszugKette.sortiert(r);
  }

  private void aktualisiere()
  {
    List<Auszug> auszuege = gelesene();
    List<String> text = new ArrayList<String>();
    if (this.kontenFehler != null)
      text.add(this.kontenFehler);
    if (this.dateien.isEmpty())
      text.add("W\u00e4hle mit \"PDF w\u00e4hlen ...\" einen oder mehrere monatliche Kontoausz\u00fcge der easybank-Kreditkarte. Die Dateien werden nur gelesen.");

    this.dateiTabelle.removeAll();
    this.buchungTabelle.removeAll();
    for (AuszugDatei d : this.dateien)
    {
      if (d.getAuszug() == null)
      {
        zeile(this.dateiTabelle, new DateiZeile(d.getName(), null, null, null, 0, "nicht gelesen"));
        text.add(d.getName() + ": " + d.getFehler());
      }
    }
    for (Auszug a : auszuege)
    {
      String name = dateiName(a);
      String kontrolle = a.isGeprueft() && a.getHinweise().isEmpty() ? "stimmt" : "pr\u00fcfen";
      zeile(this.dateiTabelle, new DateiZeile(name, AuszugKette.zeitraum(a), BigDecimal.valueOf(a.getAlterSaldoCent(), 2),
          BigDecimal.valueOf(a.getNeuerSaldoCent(), 2), a.getBuchungen().size(), kontrolle));
      for (String h : a.getPruefHinweise())
        text.add(name + ": " + h);
      for (String h : a.getHinweise())
        text.add(name + ": Zeile nicht verstanden: " + h);
      for (Buchung b : a.getBuchungen())
        zeile(this.buchungTabelle, new BuchungZeile(b, AuszugKette.zeitraum(a)));
    }
    text.addAll(AuszugKette.pruefen(null, auszuege));
    if (!auszuege.isEmpty() && text.isEmpty())
    {
      long n = 0;
      for (Auszug a : auszuege)
        n += a.getBuchungen().size();
      text.add(auszuege.size() + " Ausz\u00fcge mit " + n + " Buchungen gelesen, alle Summen stimmen und die Monate schlie\u00dfen aneinander an.");
    }

    this.kontoTabelle.removeAll();
    for (KontoInhalt k : this.konten)
      zeile(this.kontoTabelle, new KontoZeile(k, KontoPruefung.bewerten(k, auszuege).getText()));

    List<KontoInhalt> gefunden = KontoSuche.kandidaten(this.konten, auszuege);
    Auszug erster = auszuege.isEmpty() ? null : auszuege.get(0);
    boolean kannAnlegen = erster != null && erster.getKontonummer() != null && erster.getBlz() != null && gefunden.isEmpty();
    this.anlegenKnopf.setEnabled(kannAnlegen);
    if (erster != null)
    {
      if (gefunden.isEmpty())
        text.add(this.konten.isEmpty() ? "Es gibt noch kein Offline-Konto. Mit \"Konto anlegen\" kann das Plugin eines f\u00fcr die Kreditkarte anlegen."
            : "Kein Offline-Konto passt zu diesen PDFs (Kontonummer oder Name mit \"easy\"). Mit \"Konto anlegen\" kann das Plugin eines anlegen.");
      else
        text.add("Passendes Konto gefunden: " + gefunden.get(0).getName() + (gefunden.size() > 1 ? " (und " + (gefunden.size() - 1) + " weitere)" : "")
            + ". Siehe die Seite \"Konten\".");
    }

    StringBuilder sb = new StringBuilder();
    for (String z : text)
    {
      if (sb.length() > 0)
        sb.append('\n');
      sb.append(z);
    }
    this.meldungen.setText(sb.toString());
    this.meldungenDaten.exclude = sb.length() == 0;
    this.meldungen.setVisible(sb.length() > 0);
    this.comp.layout(true, true);
    Tabellen.spaltenAnpassen(this.folder);
  }

  /** Der Dateiname zu einem gelesenen Auszug (der erste Treffer, sonst der Zeitraum). */
  private String dateiName(Auszug a)
  {
    for (AuszugDatei d : this.dateien)
      if (d.getAuszug() == a)
        return d.getName();
    return AuszugKette.zeitraum(a);
  }

  private static Date datum(LocalDate d)
  {
    return d != null ? java.sql.Date.valueOf(d) : null;
  }

  /** Eine Zeile der Tabelle der PDF-Dateien. */
  public static class DateiZeile
  {
    private final String name;
    private final String zeitraum;
    private final BigDecimal alterSaldo;
    private final BigDecimal neuerSaldo;
    private final int anzahl;
    private final String kontrolle;

    DateiZeile(String name, String zeitraum, BigDecimal alterSaldo, BigDecimal neuerSaldo, int anzahl, String kontrolle)
    {
      this.name = name;
      this.zeitraum = zeitraum;
      this.alterSaldo = alterSaldo;
      this.neuerSaldo = neuerSaldo;
      this.anzahl = anzahl;
      this.kontrolle = kontrolle;
    }

    public String getName()
    {
      return this.name;
    }

    public String getZeitraum()
    {
      return this.zeitraum;
    }

    public BigDecimal getAlterSaldo()
    {
      return this.alterSaldo;
    }

    public BigDecimal getNeuerSaldo()
    {
      return this.neuerSaldo;
    }

    public int getAnzahl()
    {
      return this.anzahl;
    }

    public String getKontrolle()
    {
      return this.kontrolle;
    }
  }

  /** Eine Zeile der Tabelle der Buchungen. */
  public static class BuchungZeile
  {
    private final Buchung b;
    private final String auszug;

    BuchungZeile(Buchung b, String auszug)
    {
      this.b = b;
      this.auszug = auszug;
    }

    public Date getDatum()
    {
      return datum(this.b.getBeleg());
    }

    public Date getValuta()
    {
      return datum(this.b.getValuta());
    }

    public String getBeschreibung()
    {
      return this.b.getBeschreibung();
    }

    public BigDecimal getBetrag()
    {
      return BigDecimal.valueOf(this.b.getBetragCent(), 2);
    }

    public String getOriginal()
    {
      if (!this.b.isFremdwaehrung())
        return "";
      return this.b.getOriginalWaehrung() + " " + Geld.zahl(this.b.getOriginalCent().longValue());
    }

    public String getKurs()
    {
      return this.b.getKurs() != null ? this.b.getKurs() : "";
    }

    public String getArt()
    {
      if (this.b.isAufladung())
        return "Aufladung vom Girokonto";
      if (this.b.isGutschrift())
        return "Erstattung";
      return "Kartenzahlung";
    }

    public String getAuszug()
    {
      return this.auszug;
    }
  }

  /** Eine Zeile der Tabelle der Offline-Konten. */
  public static class KontoZeile
  {
    private final KontoInhalt k;
    private final String urteil;

    KontoZeile(KontoInhalt k, String urteil)
    {
      this.k = k;
      this.urteil = urteil;
    }

    public String getName()
    {
      return this.k.getName();
    }

    public String getKontonummer()
    {
      return this.k.getKontonummer();
    }

    public String getArt()
    {
      return this.k.getArt();
    }

    public BigDecimal getSaldo()
    {
      return this.k.getSaldoCent() != null ? BigDecimal.valueOf(this.k.getSaldoCent().longValue(), 2) : null;
    }

    public long getAnzahl()
    {
      return this.k.getAnzahl();
    }

    public Date getErster()
    {
      return datum(this.k.getErster());
    }

    public Date getLetzter()
    {
      return datum(this.k.getLetzter());
    }

    public String getUrteil()
    {
      return this.urteil;
    }
  }
}
