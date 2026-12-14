package hibiscus.bankimport.gui;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.util.ApplicationException;

/** Oeffnet die Seite fuer den PDF-Import der easybank-Kreditkarte (Eintrag im Navigationsbaum). */
public class EasybankOpen implements Action
{
  /**
   * @see de.willuhn.jameica.gui.Action#handleAction(java.lang.Object)
   */
  public void handleAction(Object context) throws ApplicationException
  {
    GUI.startView(EasybankView.class.getName(), context);
  }
}
