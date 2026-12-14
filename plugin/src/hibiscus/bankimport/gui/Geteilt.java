package hibiscus.bankimport.gui;

import java.rmi.RemoteException;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;

import de.willuhn.jameica.gui.Part;

/** Zwei Teile, die ein verschiebbarer Teiler trennt (zum Beispiel eine Tabelle oben und darunter ein Diagramm). */
public class Geteilt implements Part
{
  private final boolean senkrecht;
  private final Part erster;
  private final Part zweiter;
  private final int[] gewichte;

  /**
   * @param senkrecht true: erster Teil oben, zweiter unten; false: erster links, zweiter rechts.
   * @param erster der erste Teil.
   * @param zweiter der zweite Teil.
   * @param gewichtErster Anteil des ersten Teils am Platz (zum Beispiel 30).
   * @param gewichtZweiter Anteil des zweiten Teils am Platz (zum Beispiel 70).
   */
  public Geteilt(boolean senkrecht, Part erster, Part zweiter, int gewichtErster, int gewichtZweiter)
  {
    this.senkrecht = senkrecht;
    this.erster = erster;
    this.zweiter = zweiter;
    this.gewichte = new int[] {gewichtErster, gewichtZweiter};
  }

  static Composite huelle(Composite parent)
  {
    Composite comp = new Composite(parent, SWT.NONE);
    comp.setLayoutData(new GridData(GridData.FILL_BOTH));
    GridLayout gl = new GridLayout(1, false);
    gl.marginWidth = 0;
    gl.marginHeight = 0;
    comp.setLayout(gl);
    return comp;
  }

  /**
   * @see de.willuhn.jameica.gui.Part#paint(org.eclipse.swt.widgets.Composite)
   */
  public void paint(Composite parent) throws RemoteException
  {
    SashForm sash = new SashForm(parent, this.senkrecht ? SWT.VERTICAL : SWT.HORIZONTAL);
    sash.setLayoutData(new GridData(GridData.FILL_BOTH));
    this.erster.paint(huelle(sash));
    this.zweiter.paint(huelle(sash));
    sash.setWeights(this.gewichte);
  }
}
