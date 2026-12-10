package hu.domparse.q25ep3;

import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/** 2.3 Adatmódosítás: hat módosítás a DOM fán, az eredmény új fájlba mentve. */
public class Q25EP3DOMModify {

    private static final String BEMENET = "Q25EP3XML.xml";
    private static final String KIMENET = "Q25EP3XML_modositott.xml";
    private static PrintStream out;

    public static void main(String[] args) {
        out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            // A dokumentum beolvasása és normalizálása
            Document doc = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder().parse(new File(BEMENET));
            doc.getDocumentElement().normalize();
            // A módosítások végrehajtása, majd a módosított dokumentum mentése
            modositas1(doc);
            modositas2(doc);
            modositas3(doc);
            modositas4(doc);
            modositas5(doc);
            modositas6(doc);
            ment(doc, KIMENET);
            out.println();
            out.println("A módosított dokumentum mentve: " + KIMENET);
        } catch (Exception e) {
            out.println("Hiba: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 1. A T2 termék árának csökkentése 10%-kal
    private static void modositas1(Document doc) {
        cim("1. A T2 termék ára 10%-kal csökken");
        Element termek = keresID(doc, "Termek", "termekID", "T2");
        Element ar = gyerek(termek, "Ar");
        int regi = Integer.parseInt(ar.getTextContent().trim());
        int uj = (int) Math.round(regi * 0.9);
        ar.setTextContent(String.valueOf(uj));
        out.println("  " + gyerek(termek, "TNev").getTextContent() + ": " + regi + " Ft -> " + uj + " Ft");
    }

    // 2. Az R2 rendelés állapotának módosítása
    private static void modositas2(Document doc) {
        cim("2. Az R2 rendelés állapota: Szállítás alatt");
        Element rendeles = keresID(doc, "Rendeles", "rendelesID", "R2");
        Element allapot = gyerek(rendeles, "Allapot");
        String regi = allapot.getTextContent();
        allapot.setTextContent("Szállítás alatt");
        out.println("  R2: " + regi + " -> " + allapot.getTextContent());
    }

    // 3. Új Kedvezmeny elem létrehozása és beszúrása a V2 vásárlóhoz
    private static void modositas3(Document doc) {
        cim("3. Új kedvezmény a V2 vásárlónak");
        Element vasarlo = keresID(doc, "Vasarlo", "vasarloID", "V2");
        Element uj = doc.createElement("Kedvezmeny");
        uj.setTextContent("KARACSONY20");
        vasarlo.appendChild(uj);
        out.println("  " + gyerek(vasarlo, "Nev").getTextContent() + " kedvezményei: " + kedvezmenyek(vasarlo));
    }

    // 4. A HIRLEVEL5 kedvezmény törlése a V3 vásárlótól
    private static void modositas4(Document doc) {
        cim("4. A HIRLEVEL5 kedvezmény törlése a V3 vásárlótól");
        Element vasarlo = keresID(doc, "Vasarlo", "vasarloID", "V3");
        out.println("  Előtte: " + kedvezmenyek(vasarlo));
        // Visszafelé járjuk be, mert az élő NodeList törléskor változik
        NodeList kedv = vasarlo.getElementsByTagName("Kedvezmeny");
        for (int i = kedv.getLength() - 1; i >= 0; i--) {
            Node k = kedv.item(i);
            if ("HIRLEVEL5".equals(k.getTextContent().trim())) {
                vasarlo.removeChild(k);
            }
        }
        out.println("  Utána:  " + kedvezmenyek(vasarlo));
    }

    // 5. A K3 kategória aktiválása
    private static void modositas5(Document doc) {
        cim("5. A K3 kategória aktiválása");
        Element kat = keresID(doc, "Kategoria", "kategoriaID", "K3");
        Element aktiv = gyerek(kat, "Aktiv");
        String regi = aktiv.getTextContent();
        aktiv.setTextContent("true");
        out.println("  " + gyerek(kat, "Nev").getTextContent() + ": Aktiv " + regi + " -> " + aktiv.getTextContent());
    }

    // 6. Az elfogyott termékek készletének feltöltése 25 db-ra
    private static void modositas6(Document doc) {
        cim("6. Elfogyott termékek raktárkészletének feltöltése (25 db)");
        NodeList termekek = doc.getElementsByTagName("Termek");
        for (int i = 0; i < termekek.getLength(); i++) {
            Element t = (Element) termekek.item(i);
            Element db = gyerek(t, "RaktaronDB");
            if ("0".equals(db.getTextContent().trim())) {
                db.setTextContent("25");
                out.println("  [" + t.getAttribute("termekID") + "] "
                        + gyerek(t, "TNev").getTextContent() + ": 0 db -> 25 db");
            }
        }
    }

    private static Element gyerek(Element szulo, String tag) {
        return (Element) szulo.getElementsByTagName(tag).item(0);
    }

    // Segédmetódus: elem keresése kulcsérték alapján
    private static Element keresID(Document doc, String tag, String attr, String ertek) {
        NodeList nl = doc.getElementsByTagName(tag);
        for (int i = 0; i < nl.getLength(); i++) {
            Element e = (Element) nl.item(i);
            if (ertek.equals(e.getAttribute(attr))) {
                return e;
            }
        }
        return null;
    }

    private static String kedvezmenyek(Element vasarlo) {
        NodeList nl = vasarlo.getElementsByTagName("Kedvezmeny");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nl.getLength(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(nl.item(i).getTextContent().trim());
        }
        return sb.toString();
    }

    // A formázó whitespace csomópontok törlése a szép kimenethez
    private static void uresSzovegTorles(Node node) {
        NodeList nl = node.getChildNodes();
        for (int i = nl.getLength() - 1; i >= 0; i--) {
            Node n = nl.item(i);
            if (n.getNodeType() == Node.TEXT_NODE && n.getTextContent().trim().isEmpty()) {
                node.removeChild(n);
            } else if (n.getNodeType() == Node.ELEMENT_NODE) {
                uresSzovegTorles(n);
            }
        }
    }

    // A DOM fa mentése fájlba Transformer segítségével
    private static void ment(Document doc, String fajl) throws Exception {
        uresSzovegTorles(doc.getDocumentElement());
        Transformer tr = TransformerFactory.newInstance().newTransformer();
        tr.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        tr.setOutputProperty(OutputKeys.INDENT, "yes");
        tr.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");
        tr.transform(new DOMSource(doc), new StreamResult(new File(fajl)));
    }

    private static void cim(String szoveg) {
        out.println();
        out.println("==== " + szoveg + " ====");
    }
}
