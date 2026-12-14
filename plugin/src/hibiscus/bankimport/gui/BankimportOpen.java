package hibiscus.bankimport.gui;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.util.ApplicationException;

/**
 * Oeffnet die Bankimport-Ansicht (Eintrag im Navigationsbaum).
 */
public class BankimportOpen implements Action
{
  /**
   * @see de.willuhn.jameica.gui.Action#handleAction(java.lang.Object)
   */
  public void handleAction(Object context) throws ApplicationException
  {
    GUI.startView(BankimportView.class.getName(), context);
  }
}
