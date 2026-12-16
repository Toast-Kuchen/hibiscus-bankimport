package hibiscus.bankimport.gui;

import de.willuhn.jameica.system.Settings;
import hibiscus.bankimport.BankimportPlugin;
import hibiscus.bankimport.cash.Ausgeblendet;

/**
 * Legt die Nummern der ausgeblendeten Konten in den Einstellungen von Jameica ab (Datei des Plugins im Benutzerordner von Jameica, also je
 * Mandant). Hibiscus und seine Datenbank bleiben unberuehrt.
 */
class AusgeblendetSpeicher implements Ausgeblendet.Speicher
{
  private static final String SCHLUESSEL = "ausgeblendet";

  private final Settings settings = new Settings(BankimportPlugin.class);

  public String[] lesen()
  {
    String[] werte = this.settings.getList(SCHLUESSEL, new String[0]);
    return werte != null ? werte : new String[0];
  }

  public void schreiben(String[] werte)
  {
    this.settings.setAttribute(SCHLUESSEL, werte);
  }
}
