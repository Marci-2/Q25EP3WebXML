package hu.domparse.q25ep3;

import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * 2.2 Adat-lekérdezés
 * Öt lekérdezés a Q25EP3XML.xml dokumentumon, kizárólag DOM metódusokkal
 * (getElementsByTagName, getAttribute, getTextContent) - XPath nélkül.
 */
public class Q25EP3DOMQuery {

    private static final String BEMENET = "Q25EP3XML.xml";
    private static PrintStream out;

    public static void main(String[] args) {
        out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            // A dokumentum beolvasása és normalizálása
            Document doc = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder().parse(new File(BEMENET));
            doc.getDocumentElement().normalize();

            lekerdezes1(doc, "Miskolc");
            lekerdezes2(doc, "V1");
            lekerdezes3(doc, "R4");
            lekerdezes4(doc, 15);
            lekerdezes5(doc);

        } catch (Exception e) {
            out.println("Hiba: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------------
    // 1. lekérdezés: adott városban lakó vásárlók (összetett Cim elemen belül)
    // ------------------------------------------------------------------
    private static void lekerdezes1(Document doc, String varos) {
        cim("1. Vásárlók, akik " + varos + " városban laknak");
        NodeList vasarlok = doc.getElementsByTagName("Vasarlo");
        for (int i = 0; i < vasarlok.getLength(); i++) {
            Element v = (Element) vasarlok.item(i);
            // A Cim összetett elem Varos gyerekének lekérése
            Element cimElem = (Element) v.getElementsByTagName("Cim").item(0);
            if (varos.equals(szoveg(cimElem, "Varos"))) {
                out.println("  Vásárló [" + v.getAttribute("vasarloID") + "]");
                out.println("    Név:   " + szoveg(v, "Nev"));
                out.println("    Email: " + szoveg(v, "Email"));
                out.println("    Cím:   " + szoveg(cimElem, "Iranyitoszam") + " " + varos + ", "
                        + szoveg(cimElem, "Utca") + " " + szoveg(cimElem, "Hazszam") + ".");
            }
        }
    }

    // ------------------------------------------------------------------
    // 2. lekérdezés: egy vásárló összes rendelése (Vasarlo 1:N Rendeles, FK alapján)
    // ------------------------------------------------------------------
    private static void lekerdezes2(Document doc, String vasarloID) {
        Element vasarlo = keresID(doc, "Vasarlo", "vasarloID", vasarloID);
        cim("2. " + szoveg(vasarlo, "Nev") + " (" + vasarloID + ") rendelései");
        NodeList rendelesek = doc.getElementsByTagName("Rendeles");
        for (int i = 0; i < rendelesek.getLength(); i++) {
            Element r = (Element) rendelesek.item(i);
            // Szűrés az idegen kulcsra
            if (vasarloID.equals(r.getAttribute("vasarloID"))) {
                out.println("  Rendelés [" + r.getAttribute("rendelesID") + "]");
                out.println("    Dátum:     " + szoveg(r, "Datum"));
                out.println("    Fizetés:   " + szoveg(r, "FizetesModja"));
                out.println("    Szállítás: " + szoveg(r, "SzallitasModja"));
                out.println("    Állapot:   " + szoveg(r, "Allapot"));
            }
        }
    }

    // ------------------------------------------------------------------
    // 3. lekérdezés: egy rendelés tételei termékenként (N:M kapcsolat feloldása),
    //    a számolt végösszeg összevetése a számla (1:1) végösszegével
    // ------------------------------------------------------------------
    private static void lekerdezes3(Document doc, String rendelesID) {
        cim("3. Az " + rendelesID + " rendelés tételei és számlája");
        NodeList tetelek = doc.getElementsByTagName("Tartalmaz");
        long osszesen = 0;
        for (int i = 0; i < tetelek.getLength(); i++) {
            Element t = (Element) tetelek.item(i);
            if (!rendelesID.equals(t.getAttribute("rendelesID"))) {
                continue;
            }
            // A kapcsolótábla termekID-ja alapján megkeressük a terméket
            Element termek = keresID(doc, "Termek", "termekID", t.getAttribute("termekID"));
            int ar = Integer.parseInt(szoveg(t, "EgysegAr"));
            int db = Integer.parseInt(szoveg(t, "Mennyiseg"));
            osszesen += (long) ar * db;
            out.printf("  %-25s %3d db x %,7d Ft = %,8d Ft%n",
                    szoveg(termek, "TNev"), db, ar, ar * db);
        }
        out.printf("  Számolt összeg: %,d Ft%n", osszesen);

        // A rendeléshez tartozó számla (1:1) keresése
        Element szamla = keresID(doc, "Szamla", "rendelesID", rendelesID);
        if (szamla != null) {
            long szamlaOsszeg = Long.parseLong(szoveg(szamla, "Vegosszeg"));
            out.printf("  Számla [%s] végösszege: %,d Ft -> %s%n",
                    szamla.getAttribute("szamlaID"), szamlaOsszeg,
                    szamlaOsszeg == osszesen ? "egyezik" : "ELTÉR");
        }
    }

    // ------------------------------------------------------------------
    // 4. lekérdezés: alacsony készletű termékek a szállító nevével (Szallito 1:N Termek)
    // ------------------------------------------------------------------
    private static void lekerdezes4(Document doc, int hatar) {
        cim("4. Termékek " + hatar + " db alatti készlettel (utánrendelés)");
        NodeList termekek = doc.getElementsByTagName("Termek");
        for (int i = 0; i < termekek.getLength(); i++) {
            Element t = (Element) termekek.item(i);
            int keszlet = Integer.parseInt(szoveg(t, "RaktaronDB"));
            if (keszlet < hatar) {
                Element sz = keresID(doc, "Szallito", "szallitoID", t.getAttribute("szallitoID"));
                out.println("  Termék [" + t.getAttribute("termekID") + "] " + szoveg(t, "TNev"));
                out.println("    Készlet:  " + keszlet + " db" + (keszlet == 0 ? " (ELFOGYOTT)" : ""));
                out.println("    Szállító: " + szoveg(sz, "SzNev") + ", tel.: " + szoveg(sz, "Telefonszam"));
            }
        }
    }

    // ------------------------------------------------------------------
    // 5. lekérdezés: kategóriánként a termékek száma és átlagára (Kategoria 1:N Termek)
    // ------------------------------------------------------------------
    private static void lekerdezes5(Document doc) {
        cim("5. Kategóriánkénti statisztika");
        NodeList kategoriak = doc.getElementsByTagName("Kategoria");
        NodeList termekek = doc.getElementsByTagName("Termek");
        Map<String, int[]> stat = new LinkedHashMap<>(); // kategoriaID -> {darab, árösszeg}

        for (int i = 0; i < kategoriak.getLength(); i++) {
            stat.put(((Element) kategoriak.item(i)).getAttribute("kategoriaID"), new int[2]);
        }
        for (int i = 0; i < termekek.getLength(); i++) {
            Element t = (Element) termekek.item(i);
            int[] s = stat.get(t.getAttribute("kategoriaID"));
            s[0]++;
            s[1] += Integer.parseInt(szoveg(t, "Ar"));
        }
        for (int i = 0; i < kategoriak.getLength(); i++) {
            Element k = (Element) kategoriak.item(i);
            int[] s = stat.get(k.getAttribute("kategoriaID"));
            String aktiv = "true".equals(szoveg(k, "Aktiv")) ? "aktív" : "inaktív";
            out.printf("  %-12s (%s): %d termék, átlagár: %,d Ft%n",
                    szoveg(k, "Nev"), aktiv, s[0], s[0] == 0 ? 0 : s[1] / s[0]);
        }
    }

    // ======================== Segédmetódusok ========================

    /** Egy szülő elem adott nevű (első) gyerekének szöveges tartalma. */
    private static String szoveg(Element szulo, String tag) {
        NodeList nl = szulo.getElementsByTagName(tag);
        return nl.getLength() > 0 ? nl.item(0).getTextContent().trim() : "";
    }

    /** Adott nevű elem keresése egy attribútum értéke alapján (XPath helyett ciklussal). */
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

    private static void cim(String szoveg) {
        out.println();
        out.println("==== " + szoveg + " ====");
    }
}
