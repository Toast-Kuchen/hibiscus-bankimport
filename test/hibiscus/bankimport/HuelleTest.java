package hibiscus.bankimport;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Prueft das Geruest des Plugins ohne laufendes Jameica: plugin.xml ist lesbar und verweist auf
 * vorhandene Klassen und Icons, die Version hat die erwartete Form, und die Java-Quellen sind reines ASCII
 * (Umlaute als \\uXXXX), weil der Build mit ISO-8859-1 uebersetzt.
 * Aufruf: HuelleTest [Wurzelordner des Repositories]
 */
public class HuelleTest
{
  private static int fehler = 0;

  private static void pruefe(boolean ok, String text)
  {
    if (ok)
      System.out.println("ok   " + text);
    else
    {
      System.out.println("FEHL " + text);
      fehler++;
    }
  }

  public static void main(String[] args) throws Exception
  {
    File root = new File(args.length > 0 ? args[0] : ".").getCanonicalFile();
    File xml = new File(root, "plugin/plugin.xml");
    pruefe(xml.isFile(), "plugin.xml vorhanden");

    DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
    f.setNamespaceAware(true);
    f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    Document doc = f.newDocumentBuilder().parse(xml);
    Element plugin = doc.getDocumentElement();

    pruefe("plugin".equals(plugin.getLocalName()), "Wurzelelement ist plugin");
    pruefe("hibiscus.bankimport".equals(plugin.getAttribute("name")), "Name ist hibiscus.bankimport");
    pruefe("0.1.0".equals(plugin.getAttribute("version")),
        "Platzhalterversion 0.1.0 steht in plugin.xml (der Build ersetzt sie)");

    String klasse = plugin.getAttribute("class");
    pruefe(new File(root, "plugin/src/" + klasse.replace('.', '/') + ".java").isFile(), "Plugin-Klasse vorhanden: " + klasse);

    NodeList items = plugin.getElementsByTagNameNS("*", "item");
    pruefe(items.getLength() == 2, "zwei Navigationseintraege (Hauptseite und der PDF-Import darunter)");
    for (int i = 0; i < items.getLength(); ++i)
    {
      Element item = (Element) items.item(i);
      String aktion = item.getAttribute("action");
      pruefe(new File(root, "plugin/src/" + aktion.replace('.', '/') + ".java").isFile(), "Aktion vorhanden: " + aktion);
      String icon = item.getAttribute("icon-close");
      pruefe(icon.endsWith(".png"), "Icon ist eine PNG-Datei: " + icon);
      for (String sub : new String[] { "", "150/", "200/", "300/" })
        pruefe(new File(root, "plugin/resources/img/" + sub + icon).isFile(), "Icon vorhanden: img/" + sub + icon);
    }
    pruefe(((Element) items.item(1)).getParentNode() == items.item(0), "der PDF-Import steht unter der Hauptseite");


    String version = new String(Files.readAllBytes(new File(root, "plugin/VERSION").toPath()), StandardCharsets.US_ASCII).trim();
    pruefe(version.matches("\\d+\\.\\d+"), "VERSION hat die Form Haupt.Neben: " + version);

    List<Path> quellen;
    try (Stream<Path> s = Files.walk(new File(root, "plugin/src").toPath()))
    {
      quellen = s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
    }
    try (Stream<Path> s = Files.walk(new File(root, "test").toPath()))
    {
      quellen.addAll(s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList()));
    }
    pruefe(!quellen.isEmpty(), "Java-Quellen gefunden: " + quellen.size());
    for (Path p : quellen)
    {
      boolean ascii = true;
      for (byte b : Files.readAllBytes(p))
        if (b < 0)
          ascii = false;
      pruefe(ascii, "nur ASCII: " + root.toPath().relativize(p));
    }

    if (fehler > 0)
    {
      System.out.println(fehler + " Pruefung(en) fehlgeschlagen");
      System.exit(1);
    }
    System.out.println("Alle Pruefungen bestanden");
  }
}
