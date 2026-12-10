package hu.domparse.q25ep3;

import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/** 2.1 Adatolvasás: a teljes XML dokumentum kiírása blokk formában a konzolra és fájlba. */
public class Q25EP3DOMRead {

    private static final String BEMENET = "Q25EP3XML.xml";
    private static final String KIMENET = "Q25EP3XML_read.txt";
    private static final String BEHUZAS = "    ";

    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            // A dokumentum beolvasása és normalizálása DOM segítségével
            File xmlFile = new File(BEMENET);
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = factory.newDocumentBuilder();
            Document doc = dBuilder.parse(xmlFile);
            doc.getDocumentElement().normalize();

            StringBuilder sb = new StringBuilder();
            sb.append("Gyökér elem: ")
              .append(doc.getDocumentElement().getNodeName()).append('\n');

            // A gyökér alatti elemek bejárása, elemenként egy blokk
            NodeList nList = doc.getDocumentElement().getChildNodes();
            for (int i = 0; i < nList.getLength(); i++) {
                Node nNode = nList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    sb.append('\n').append("Aktuális elem: ")
                      .append(eElement.getNodeName()).append('\n');
                    kiirAttributumok(eElement, 1, sb);
                    kiirGyerekek(eElement, 1, sb);
                }
            }

            // Kiírás a konzolra és mentés fájlba
            out.print(sb);
            Files.writeString(Path.of(KIMENET), sb.toString(), StandardCharsets.UTF_8);
            out.println();
            out.println("A kiírás mentve: " + KIMENET);
        } catch (Exception e) {
            out.println("Hiba a feldolgozás során: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Egy elem attribútumainak kiírása (kulcsok, idegen kulcsok)
    private static void kiirAttributumok(Element elem, int szint, StringBuilder sb) {
        NamedNodeMap attrs = elem.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Node a = attrs.item(i);
            sb.append(BEHUZAS.repeat(szint)).append(a.getNodeName()).append(": ")
              .append(a.getNodeValue()).append('\n');
        }
    }

    // A gyerekelemek rekurzív kiírása; az összetett elemek (pl. Cim) beljebb húzva
    private static void kiirGyerekek(Element elem, int szint, StringBuilder sb) {
        NodeList gyerekek = elem.getChildNodes();
        for (int i = 0; i < gyerekek.getLength(); i++) {
            Node n = gyerekek.item(i);
            if (n.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            Element gyerek = (Element) n;
            if (vanElemGyereke(gyerek)) {
                sb.append(BEHUZAS.repeat(szint))
                  .append(gyerek.getNodeName()).append(":\n");
                kiirAttributumok(gyerek, szint + 1, sb);
                kiirGyerekek(gyerek, szint + 1, sb);
            } else {
                sb.append(BEHUZAS.repeat(szint)).append(gyerek.getNodeName()).append(": ")
                  .append(gyerek.getTextContent().trim()).append('\n');
            }
        }
    }

    // Igaz, ha az elemnek van elem típusú gyereke
    private static boolean vanElemGyereke(Element elem) {
        NodeList gyerekek = elem.getChildNodes();
        for (int i = 0; i < gyerekek.getLength(); i++) {
            if (gyerekek.item(i).getNodeType() == Node.ELEMENT_NODE) {
                return true;
            }
        }
        return false;
    }
}
