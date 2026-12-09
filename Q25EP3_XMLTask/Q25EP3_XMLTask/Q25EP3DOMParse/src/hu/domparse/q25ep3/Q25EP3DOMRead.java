package hu.domparse.q25ep3;

import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * 2.1 Adatolvasás
 * A Q25EP3XML.xml dokumentum teljes beolvasása DOM segítségével,
 * kiírása a konzolra blokk (behúzott, fa) formában, és mentése fájlba.
 */
public class Q25EP3DOMRead {

    private static final String BEMENET = "Q25EP3XML.xml";
    private static final String KIMENET = "Q25EP3XML_read.xml";
    private static final String BEHUZAS = "    ";

    public static void main(String[] args) {
        // UTF-8 konzolkimenet, hogy az ékezetes betűk helyesen jelenjenek meg
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            // 1. DOM értelmező (parser) létrehozása és a dokumentum beolvasása
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new File(BEMENET));

            // 2. Normalizálás: a szomszédos szöveg csomópontok összevonása
            doc.getDocumentElement().normalize();

            // 3. A teljes fa bejárása rekurzívan, a kimenet összegyűjtése
            StringBuilder sb = new StringBuilder();
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            kiirCsomopont(doc.getDocumentElement(), 0, sb);

            // 4. Kiírás a konzolra
            out.println("Gyökérelem: " + doc.getDocumentElement().getNodeName());
            out.println("----------------------------------------------------");
            out.print(sb);

            // 5. Mentés fájlba (ugyanaz a blokk formátum)
            Files.writeString(Path.of(KIMENET), sb.toString(), StandardCharsets.UTF_8);
            out.println("----------------------------------------------------");
            out.println("A dokumentum mentve: " + KIMENET);

        } catch (Exception e) {
            out.println("Hiba a feldolgozás során: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Egy csomópont és a teljes részfája kiírása rekurzívan.
     * Kezelt csomóponttípusok: elem, szöveg, megjegyzés.
     *
     * @param node  az aktuális csomópont
     * @param szint a behúzás mélysége
     * @param sb    a kimenetet gyűjtő StringBuilder
     */
    private static void kiirCsomopont(Node node, int szint, StringBuilder sb) {
        String behuz = BEHUZAS.repeat(szint);

        switch (node.getNodeType()) {

            case Node.ELEMENT_NODE: {
                Element elem = (Element) node;
                sb.append(behuz).append('<').append(elem.getTagName());

                // Attribútumok (kulcsok és idegen kulcsok) kiírása
                NamedNodeMap attrs = elem.getAttributes();
                for (int i = 0; i < attrs.getLength(); i++) {
                    Node a = attrs.item(i);
                    sb.append(' ').append(a.getNodeName())
                      .append("=\"").append(a.getNodeValue()).append('"');
                }

                // Levélelem: csak szöveget tartalmaz -> egy sorba írjuk
                if (csakSzoveg(elem)) {
                    sb.append('>').append(elem.getTextContent().trim())
                      .append("</").append(elem.getTagName()).append(">\n");
                } else {
                    // Összetett elem: a gyerekek blokkban, behúzva
                    sb.append(">\n");
                    NodeList gyerekek = elem.getChildNodes();
                    for (int i = 0; i < gyerekek.getLength(); i++) {
                        kiirCsomopont(gyerekek.item(i), szint + 1, sb);
                    }
                    sb.append(behuz).append("</").append(elem.getTagName()).append(">\n");
                }
                break;
            }

            case Node.TEXT_NODE: {
                // A csak whitespace-t tartalmazó (formázó) szövegcsomópontokat kihagyjuk
                String szoveg = node.getNodeValue().trim();
                if (!szoveg.isEmpty()) {
                    sb.append(behuz).append(szoveg).append('\n');
                }
                break;
            }

            case Node.COMMENT_NODE: {
                // A megjegyzéseket is megőrizzük a kimenetben
                Comment c = (Comment) node;
                sb.append(behuz).append("<!--").append(c.getData()).append("-->\n");
                break;
            }

            default:
                // Egyéb csomóponttípus (pl. feldolgozási utasítás) nem fordul elő
                break;
        }
    }

    /** Igaz, ha az elemnek nincs elem- vagy megjegyzés-gyereke, csak szövege. */
    private static boolean csakSzoveg(Element elem) {
        NodeList gyerekek = elem.getChildNodes();
        for (int i = 0; i < gyerekek.getLength(); i++) {
            short t = gyerekek.item(i).getNodeType();
            if (t == Node.ELEMENT_NODE || t == Node.COMMENT_NODE) {
                return false;
            }
        }
        return true;
    }
}
