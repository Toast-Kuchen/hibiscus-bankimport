package hibiscus.bankimport.gui;

import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.SimpleContainer;

/**
 * Platzhalterseite des Bankimport-Plugins. Zeigt, dass das Plugin installiert ist und was kommt.
 * Der Import selbst folgt (siehe docs/KONZEPT.md).
 */
public class BankimportView extends AbstractView
{
  /**
   * @see de.willuhn.jameica.gui.AbstractView#bind()
   */
  public void bind() throws Exception
  {
    GUI.getView().setTitle("Bankimport");

    Container c = new SimpleContainer(getParent());
    c.addHeadline("Stand: H\u00fclle");
    c.addText("Das Plugin ist installiert, der Import fehlt noch. Geplant: Umsatzdateien von Banken ohne "
        + "FinTS-Zugang (zuerst die easybank-Kreditkarte als Excel-Datei) einlesen, in einer Vorschau pr\u00fcfen "
        + "und als Ums\u00e4tze auf einem Offline-Konto in Hibiscus anlegen.", true);
    c.addText("Die Kategorien kommen dabei aus Hibiscus: Passt ein Muster, ordnet Hibiscus selbst zu; f\u00fcr alles "
        + "andere schl\u00e4gt die Vorschau eine Kategorie aus dem Kategoriebaum vor oder l\u00e4sst dich eine w\u00e4hlen. "
        + "Zugangsdaten der Banken braucht das Plugin nie, es liest nur Dateien.", true);
  }
}
