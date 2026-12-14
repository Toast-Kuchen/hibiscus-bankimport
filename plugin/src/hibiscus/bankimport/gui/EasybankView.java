package hibiscus.bankimport.gui;

import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.SimpleContainer;
import de.willuhn.logging.Logger;

/**
 * Die Seite "easyBank-Import (PDF)": die monatlichen Kontoauszuege der easybank-Kreditkarte lesen, kontrollieren und mit dem
 * Offline-Konto in Hibiscus abgleichen. Das Plugin liest nur Dateien; Zugangsdaten braucht es nie.
 */
public class EasybankView extends AbstractView
{
  /**
   * @see de.willuhn.jameica.gui.AbstractView#bind()
   */
  public void bind() throws Exception
  {
    GUI.getView().setTitle("easyBank-Import (PDF)");

    Container c = new SimpleContainer(getParent());
    c.addHeadline("easyBank-Kreditkarte: Kontoausz\u00fcge als PDF");
    c.addText("Hier liest das Plugin die monatlichen PDF-Kontoausz\u00fcge der easybank-Kreditkarte, rechnet die Summen nach und zeigt alle Buchungen. "
        + "Es liest nur die Dateien, braucht keine Zugangsdaten und schickt nichts ins Netz.", true);
    try
    {
      new EasybankPanel(getParent());
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to show easybank page", e);
      c.addText("Die Seite konnte nicht erstellt werden: " + e.getMessage(), true);
    }
  }
}
