package hibiscus.bankimport.gui;

import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.SimpleContainer;
import de.willuhn.logging.Logger;

/**
 * Die Seite "Banken und Depot-Cash": das Cash der Depots (aus den gespeicherten Staenden des Depot-Plugins, nur zur Ansicht) und die
 * Offline-Konten von Hibiscus mit ihrem Saldo. Der Import von Umsatzdateien kommt dazu (siehe docs/KONZEPT.md).
 */
public class BankimportView extends AbstractView
{
  /**
   * @see de.willuhn.jameica.gui.AbstractView#bind()
   */
  public void bind() throws Exception
  {
    GUI.getView().setTitle("Banken und Depot-Cash");

    Container c = new SimpleContainer(getParent());
    c.addHeadline("Banken und Depot-Cash");
    c.addText("Hier steht alles Cash und alle Konten an einer Stelle: das Cash bei Trade Republic, Bitpanda, Interactive Brokers und anderen "
        + "Depots (gelesen aus den gespeicherten St\u00e4nden des Depot-Plugins) und die Offline-Konten von Hibiscus, zum Beispiel die "
        + "easybank-Kreditkarte. Der Import von Umsatzdateien dieser Banken folgt in einer n\u00e4chsten Version; Zugangsdaten braucht das "
        + "Plugin nie, es liest nur Dateien.", true);

    CashPanel panel = new CashPanel(getParent());
    try
    {
      panel.aktualisiere();
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to show cash page", e);
    }
  }
}
