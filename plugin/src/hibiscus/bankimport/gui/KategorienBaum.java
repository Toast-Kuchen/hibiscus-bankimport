package hibiscus.bankimport.gui;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.parts.TreePart;
import de.willuhn.logging.Logger;
import hibiscus.bankimport.kategorien.KategorieKnoten;

/**
 * Der Kategoriebaum nur zur Ansicht: Name, Art und Zahl der Unterkategorien. Die Knoten sind einfache Objekte
 * ({@link KategorieKnoten}); der Baum von Jameica holt die Unterkategorien ueber {@link #getChildren(Object)}.
 */
public class KategorienBaum extends TreePart
{
  private Tree swtTree = null;
  private boolean spaltenGesetzt = false;

  /**
   * @param doppelklick was ein Doppelklick auf eine Kategorie tut (der Kontext ist der {@link KategorieKnoten}); null fuer nichts.
   */
  public KategorienBaum(Action doppelklick)
  {
    super(new ArrayList<KategorieKnoten>(), doppelklick);
    this.addColumn("Kategorie", "name");
    this.addColumn("Art", "art");
    this.addColumn("Unterkategorien", "unter");
  }

  /**
   * @see de.willuhn.jameica.gui.parts.TreePart#getChildren(java.lang.Object)
   */
  @SuppressWarnings("rawtypes")
  protected List getChildren(Object o)
  {
    if (o instanceof KategorieKnoten)
    {
      List<KategorieKnoten> kinder = ((KategorieKnoten) o).getKinder();
      return kinder.isEmpty() ? null : kinder;
    }
    return null;
  }

  /**
   * @see de.willuhn.jameica.gui.parts.TreePart#paint(org.eclipse.swt.widgets.Composite)
   */
  public synchronized void paint(Composite parent) throws RemoteException
  {
    super.paint(parent);
    this.swtTree = finde(parent);
    if (this.swtTree == null)
      Logger.warn("hibiscus.bankimport: tree widget not found, column widths will not be adjusted");
  }

  private static Tree finde(Control c)
  {
    if (c instanceof Tree)
      return (Tree) c;
    if (c instanceof Composite)
    {
      for (Control kind : ((Composite) c).getChildren())
      {
        Tree t = finde(kind);
        if (t != null)
          return t;
      }
    }
    return null;
  }

  /** @return die gewaehlte Kategorie oder null, wenn keine gewaehlt ist. */
  public KategorieKnoten gewaehlt()
  {
    try
    {
      Object o = getSelection();
      return o instanceof KategorieKnoten ? (KategorieKnoten) o : null;
    }
    catch (Exception e)
    {
      return null;
    }
  }

  /**
   * Zeigt die gegebenen Wurzeln an.
   * @param wurzeln die Wurzeln des Baums.
   */
  public void zeige(List<KategorieKnoten> wurzeln)
  {
    try
    {
      this.setList(wurzeln);
    }
    catch (Exception e)
    {
      Logger.error("hibiscus.bankimport: unable to show categories", e);
    }
    spaltenAnpassen();
  }

  /** Passt die Spaltenbreiten beim ersten Anzeigen an den Inhalt an; spaeter bleiben die Breiten, die der Benutzer eingestellt hat. */
  private void spaltenAnpassen()
  {
    if (this.spaltenGesetzt || this.swtTree == null || this.swtTree.isDisposed())
      return;
    TreeColumn[] spalten = this.swtTree.getColumns();
    if (spalten.length == 0 || this.swtTree.getItemCount() == 0)
      return;
    for (TreeColumn c : spalten)
      c.pack();
    if (spalten[0].getWidth() < 320)
      spalten[0].setWidth(320);
    this.spaltenGesetzt = true;
  }
}
