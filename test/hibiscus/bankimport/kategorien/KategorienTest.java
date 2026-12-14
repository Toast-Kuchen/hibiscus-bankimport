package hibiscus.bankimport.kategorien;

import java.util.ArrayList;
import java.util.List;

/**
 * Test des Kategoriebaums: Aufbau aus der flachen Liste, Reihenfolge, fehlende Oberkategorien, Schleifen, doppelte Kennungen, Pfad und Art.
 * Alle Kategorien sind erfunden (Beispielnamen).
 */
public class KategorienTest
{
  private static int fehler = 0;

  private static void pruefe(String was, boolean ok)
  {
    if (!ok)
    {
      ++fehler;
      System.out.println("FEHLER: " + was);
    }
  }

  private static Kat kat(int id, String name, Integer eltern, int typ)
  {
    return new Kat(id, name, eltern, typ);
  }

  private static Integer i(int n)
  {
    return Integer.valueOf(n);
  }

  private static String namen(List<KategorieKnoten> l)
  {
    StringBuilder sb = new StringBuilder();
    for (KategorieKnoten k : l)
    {
      if (sb.length() > 0)
        sb.append(',');
      sb.append(k.getName());
    }
    return sb.toString();
  }

  public static void main(String[] args) throws Exception
  {
    // Normaler Baum, bewusst durcheinander geliefert
    List<Kat> liste = new ArrayList<Kat>();
    liste.add(kat(5, "Strom", i(2), 0));
    liste.add(kat(1, "Beispiel Gehalt", null, 1));
    liste.add(kat(3, "Heizung", i(2), 0));
    liste.add(kat(2, "Wohnen", null, 0));
    liste.add(kat(4, "beispiel Auto", null, 2));
    liste.add(kat(6, "Miete", i(2), 0));
    List<KategorieKnoten> wurzeln = Kategorien.bauen(liste);
    pruefe("Wurzeln alphabetisch ohne Gross/Klein: " + namen(wurzeln), namen(wurzeln).equals("beispiel Auto,Beispiel Gehalt,Wohnen"));
    KategorieKnoten wohnen = wurzeln.get(2);
    pruefe("Kinder alphabetisch: " + namen(wohnen.getKinder()), namen(wohnen.getKinder()).equals("Heizung,Miete,Strom"));
    pruefe("Pfad eines Kindes", wohnen.getKinder().get(2).getPfad().equals("Wohnen > Strom"));
    pruefe("Pfad einer Wurzel", wohnen.getPfad().equals("Wohnen"));
    pruefe("Eltern gesetzt", wohnen.getKinder().get(0).getEltern() == wohnen && wohnen.getEltern() == null);
    pruefe("Zahl der Unterkategorien als Text", wohnen.getUnter().equals("3") && wurzeln.get(0).getUnter().equals(""));
    pruefe("Art Ausgabe/Einnahme/egal", wohnen.getArt().equals("Ausgabe") && wurzeln.get(1).getArt().equals("Einnahme") && wurzeln.get(0).getArt().equals("egal"));
    pruefe("alle in Baumreihenfolge", Kategorien.alle(wurzeln).size() == 6 && Kategorien.alle(wurzeln).get(3).getName().equals("Heizung"));

    // Oberkategorie gibt es nicht: wie oberste Ebene
    List<Kat> waise = new ArrayList<Kat>();
    waise.add(kat(10, "Beispiel Waise", i(99), 0));
    waise.add(kat(11, "Beispiel Ordner", null, 0));
    List<KategorieKnoten> w = Kategorien.bauen(waise);
    pruefe("Waise steht oben: " + namen(w), w.size() == 2 && namen(w).equals("Beispiel Ordner,Beispiel Waise"));

    // Schleife A -> B -> A: nichts geht verloren, nichts haengt endlos
    List<Kat> schleife = new ArrayList<Kat>();
    schleife.add(kat(20, "Beispiel A", i(21), 0));
    schleife.add(kat(21, "Beispiel B", i(20), 0));
    List<KategorieKnoten> s = Kategorien.bauen(schleife);
    pruefe("Schleife: beide Kategorien bleiben erhalten", Kategorien.alle(s).size() == 2);
    pruefe("Schleife: eine Wurzel, eine Unterkategorie", s.size() == 1 && s.get(0).getKinder().size() == 1);
    pruefe("Schleife: Pfad endet", s.get(0).getKinder().get(0).getPfad().length() < 100);

    // Eigene Oberkategorie
    List<Kat> selbst = new ArrayList<Kat>();
    selbst.add(kat(30, "Beispiel Selbst", i(30), 0));
    List<KategorieKnoten> sb = Kategorien.bauen(selbst);
    pruefe("Kategorie unter sich selbst steht oben", sb.size() == 1 && sb.get(0).getKinder().isEmpty());

    // Doppelte Kennung: die erste gilt; null wird uebersprungen
    List<Kat> doppelt = new ArrayList<Kat>();
    doppelt.add(kat(40, "Beispiel Erste", null, 0));
    doppelt.add(null);
    doppelt.add(kat(40, "Beispiel Zweite", null, 1));
    List<KategorieKnoten> d = Kategorien.bauen(doppelt);
    pruefe("doppelte Kennung: die erste gilt", d.size() == 1 && d.get(0).getName().equals("Beispiel Erste"));

    // Gleicher Name: nach Kennung
    List<Kat> gleich = new ArrayList<Kat>();
    gleich.add(kat(52, "Beispiel Gleich", null, 0));
    gleich.add(kat(51, "Beispiel Gleich", null, 0));
    List<KategorieKnoten> g = Kategorien.bauen(gleich);
    pruefe("gleicher Name: kleinere Kennung zuerst", g.get(0).getId() == 51 && g.get(1).getId() == 52);

    // Leer
    pruefe("leere Liste", Kategorien.bauen(new ArrayList<Kat>()).isEmpty() && Kategorien.bauen(null).isEmpty());
    pruefe("Name null wird leer", new Kat(1, null, null, 0).getName().equals(""));

    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler in KategorienTest");
      System.exit(1);
    }
    System.out.println("KategorienTest: alles in Ordnung");
  }
}
