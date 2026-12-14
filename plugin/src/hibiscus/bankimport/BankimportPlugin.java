package hibiscus.bankimport;

import de.willuhn.jameica.plugin.AbstractPlugin;

/**
 * Basis-Klasse des Plugins "Hibiscus-Bankimport".
 * Das Plugin laeuft neben dem unveraenderten Hibiscus. Es liest Umsatzdateien von Banken ohne brauchbare
 * Schnittstelle (FinTS) und legt die Buchungen als Umsaetze auf einem Offline-Konto in Hibiscus an, damit
 * Kategorien, Auswertung und Steuer sie wie andere Umsaetze behandeln. Zugangsdaten der Banken sind nie im Spiel.
 *
 * Stand "Huelle": Menuepunkt und Platzhalterseite, noch ohne Funktion (siehe docs/KONZEPT.md).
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
