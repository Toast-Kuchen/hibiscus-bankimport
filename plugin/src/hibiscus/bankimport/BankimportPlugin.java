package hibiscus.bankimport;

import de.willuhn.jameica.plugin.AbstractPlugin;

/**
 * Basis-Klasse des Plugins "Hibiscus-Bankimport".
 * Das Plugin laeuft neben dem unveraenderten Hibiscus und zeigt das Cash aller Depots (aus den gespeicherten Staenden des
 * Depot-Plugins) und aller Offline-Konten von Hibiscus an einer Stelle, dazu den Kategoriebaum von Hibiscus. Es schreibt nichts in Hibiscus
 * (nur die Auswahl der ausgeblendeten Offline-Konten merkt es sich in den Einstellungen von Jameica);
 * Importe von Umsatzdateien liegen im Depot-Plugin. Zugangsdaten der Banken sind nie im Spiel (siehe docs/KONZEPT.md).
 */
public class BankimportPlugin extends AbstractPlugin
{
  /**
   * ct. Jameica braucht den parameterlosen Konstruktor.
   */
  public BankimportPlugin()
  {
    super();
  }
}
