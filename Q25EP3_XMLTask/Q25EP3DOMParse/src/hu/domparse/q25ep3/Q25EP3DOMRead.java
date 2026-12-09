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

public class Q25EP3DOMRead {

    private static final String BEMENET = "Q25EP3XML.xml";
    private static final String KIMENET = "Q25EP3XML_read.xml";
    private static final String BEHUZAS = "    ";

    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new File(BEMENET));
            doc.getDocumentElement().normalize();

            StringBuilder sb = new StringBuilder();
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            kiirCsomopont(doc.getDocumentElement(), 0, sb);
            out.println("Gyökérelem: " + doc.getDocumentElement().getNodeName());
            out.println("----------------------------------------------------");
            out.print(sb);
            Files.writeString(Path.of(KIMENET), sb.toString(), StandardCharsets.UTF_8);
            out.println("----------------------------------------------------");
            out.println("A dokumentum mentve: " + KIMENET);
        } catch (Exception e) {
            out.println("Hiba a feldolgozás során: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void kiirCsomopont(Node node, int szint, StringBuilder sb) {
        String behuz = BEHUZAS.repeat(szint);

        switch (node.getNodeType()) {
            case Node.ELEMENT_NODE: {
                Element elem = (Element) node;
                sb.append(behuz).append('<').append(elem.getTagName());
                NamedNodeMap attrs = elem.getAttributes();
                for (int i = 0; i < attrs.getLength(); i++) {
                    Node a = attrs.item(i);
                    sb.append(' ').append(a.getNodeName())
                      .append("=\"").append(a.getNodeValue()).append('"');
                }
                if (csakSzoveg(elem)) {
                    sb.append('>').append(elem.getTextContent().trim())
                      .append("</").append(elem.getTagName()).append(">\n");
                } else {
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
                String szoveg = node.getNodeValue().trim();
                if (!szoveg.isEmpty()) {
                    sb.append(behuz).append(szoveg).append('\n');
                }
                break;
            }
            case Node.COMMENT_NODE: {
                Comment c = (Comment) node;
                sb.append(behuz).append("<!--").append(c.getData()).append("-->\n");
                break;
            }
            default:
                break;
        }
    }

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
