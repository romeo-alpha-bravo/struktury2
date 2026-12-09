import abstrheap.AbstrHeap;
import abstrheap.AbstrHeapException;
import abstrtable.eTypProhl;
import sklady.AgendaSklady;
import sklady.GeneratorProduktu;
import sklady.Produkt;
import sklady.enumPozice;
import sklady.enumPriorita;
import sklady.enumSklad;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;

public class TestyHalda {
    private static int celkem = 0;
    private static int chyb = 0;

    static final class Polozka {
        final String id;
        int hodnota;

        Polozka(String id, int hodnota) {
            this.id = id;
            this.hodnota = hodnota;
        }

        @Override
        public String toString() {
            return id + ":" + hodnota;
        }
    }

    static final Comparator<Polozka> PODLE_HODNOTY = (a, b) -> {
        int c = Integer.compare(a.hodnota, b.hodnota);
        return c != 0 ? c : b.id.compareTo(a.id);
    };

    public static void main(String[] args) throws Exception {
        testGenerickaHalda();
        testVybudujBezKopirovani();
        testReorganizuj();
        testVlozOdeberMax();
        testSelectRank();
        testAktualizujPrioritu();
        testOdeberLibovolny();
        testIteratory();
        testVyjimky();
        testAgenda();
        testAgendaNahodne();

        System.out.println();
        System.out.println(chyb == 0 ? "VŠECHNY TESTY PROŠLY (" + celkem + " kontrol)"
                : "SELHÁNÍ: " + chyb + " z " + celkem + " kontrol");
        System.exit(chyb == 0 ? 0 : 1);
    }

    static <T> List<T> poSirce(AbstrHeap<T> h) {
        List<T> l = new ArrayList<>();
        for (Iterator<T> it = h.vytvorIterator(eTypProhl.SIRKA); it.hasNext(); ) {
            l.add(it.next());
        }
        return l;
    }

    static <T> boolean jeHalda(AbstrHeap<T> h, Comparator<T> cmp) {
        List<T> l = poSirce(h);
        for (int i = 1; i < l.size(); i++) {
            if (cmp.compare(l.get(i), l.get((i - 1) / 2)) > 0) {
                return false;
            }
        }
        return true;
    }

    static <T> List<T> serazeno(List<T> l, Comparator<T> cmp) {
        List<T> k = new ArrayList<>(l);
        k.sort(cmp.reversed());
        return k;
    }

    static void testGenerickaHalda() {
        System.out.println("-- generická halda (Integer, String)");
        AbstrHeap<Integer> h = new AbstrHeap<>(Integer::compare);
        Integer[] cisla = {10, 50, 20, 40, 30, 35, 5};
        h.vybuduj(cisla);
        kontrola(jeHalda(h, Integer::compare), "Integer: vlastnost haldy po vybuduj");
        kontrola(h.zpristupniMax() == 50, "Integer: maximum 50");
        StringBuilder poradi = new StringBuilder();
        while (!h.jePrazdny()) {
            poradi.append(h.odeberMax()).append(' ');
        }
        kontrola(poradi.toString().equals("50 40 35 30 20 10 5 "), "Integer: odeberMax vrací sestupně");

        AbstrHeap<String> s = new AbstrHeap<>(Comparator.<String>reverseOrder());
        for (String x : new String[]{"delta", "alfa", "charlie", "bravo"}) {
            s.vloz(x);
        }
        kontrola(s.zpristupniMax().equals("alfa"), "String s obráceným komparátorem: nahoře nejmenší řetězec");
    }

    static void testVybudujBezKopirovani() throws Exception {
        System.out.println("-- vybuduj bez kopírování");
        Polozka[] pole = new Polozka[7];
        int[] hodnoty = {10, 50, 20, 40, 30, 30, 30};
        String[] id = {"P1", "P2", "P3", "P4", "P5", "P6", "P0"};
        for (int i = 0; i < pole.length; i++) {
            pole[i] = new Polozka(id[i], hodnoty[i]);
        }
        Polozka[] puvodni = pole.clone();
        AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
        h.vybuduj(pole);
        Field f = AbstrHeap.class.getDeclaredField("pole");
        f.setAccessible(true);
        kontrola(f.get(h) == pole, "halda pracuje přímo v předaném poli");
        boolean stejneObjekty = true;
        for (Polozka p : puvodni) {
            boolean nalezen = false;
            for (Polozka q : pole) {
                nalezen |= q == p;
            }
            stejneObjekty &= nalezen;
        }
        kontrola(stejneObjekty, "v poli jsou tytéž objekty, žádné kopie");
        kontrola(poSirce(h).toString().equals("[P2:50, P4:40, P0:30, P1:10, P5:30, P6:30, P3:20]"),
                "příklad z výkladu: P2 P4 P0 P1 P5 P6 P3");
        kontrola(h.getPocet() == 7, "počet 7");
    }

    static void testReorganizuj() {
        System.out.println("-- reorganizuj");
        Polozka[] pole = new Polozka[40];
        Random r = new Random(5);
        for (int i = 0; i < pole.length; i++) {
            pole[i] = new Polozka(String.format("X%02d", i), r.nextInt(10));
        }
        AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
        h.vybuduj(pole);
        List<Polozka> pred = poSirce(h);
        h.reorganizuj(PODLE_HODNOTY);
        kontrola(poSirce(h).equals(pred), "stejný komparátor: prvky se nepohnou");
        Comparator<Polozka> podleId = (a, b) -> b.id.compareTo(a.id);
        h.reorganizuj(podleId);
        kontrola(jeHalda(h, podleId), "nový komparátor: vlastnost haldy platí");
        kontrola(h.zpristupniMax().id.equals("X00"), "nový komparátor: nahoře nejmenší ID");
    }

    static void testVlozOdeberMax() {
        System.out.println("-- vloz / odeberMax proti seřazenému seznamu");
        Random r = new Random(7);
        boolean ok = true;
        for (int t = 0; t < 500; t++) {
            AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
            List<Polozka> vse = new ArrayList<>();
            int n = r.nextInt(60);
            for (int i = 0; i < n; i++) {
                Polozka p = new Polozka(String.format("X%03d", i), r.nextInt(15));
                vse.add(p);
                h.vloz(p);
                ok &= jeHalda(h, PODLE_HODNOTY);
            }
            for (Polozka ocekavana : serazeno(vse, PODLE_HODNOTY)) {
                ok &= h.odeberMax() == ocekavana;
            }
            ok &= h.jePrazdny();
        }
        kontrola(ok, "500 náhodných hald: vlastnost platí po každém vloz, odeberMax vrací správné pořadí");

        AbstrHeap<Integer> h = new AbstrHeap<>(Integer::compare);
        for (int i = 0; i < 1000; i++) {
            h.vloz(i);
        }
        kontrola(h.getPocet() == 1000 && h.zpristupniMax() == 999, "zvětšování pole: 1000 prvků");
        h.zrus();
        kontrola(h.jePrazdny(), "zrus: prázdná");
        h.vloz(3);
        kontrola(h.zpristupniMax() == 3, "po zrus lze znovu vkládat");
    }

    static void testSelectRank() {
        System.out.println("-- select / rank");
        Random r = new Random(11);
        boolean selectOk = true;
        boolean rankOk = true;
        boolean beze = true;
        for (int t = 0; t < 200; t++) {
            AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
            List<Polozka> vse = new ArrayList<>();
            int n = 1 + r.nextInt(40);
            for (int i = 0; i < n; i++) {
                Polozka p = new Polozka(String.format("X%03d", i), r.nextInt(6));
                vse.add(p);
                h.vloz(p);
            }
            List<Polozka> pred = poSirce(h);
            List<Polozka> poradi = serazeno(vse, PODLE_HODNOTY);
            for (int k = 1; k <= n; k++) {
                selectOk &= h.select(k) == poradi.get(k - 1);
            }
            for (int i = 0; i < n; i++) {
                rankOk &= h.rank(poradi.get(i)) == i;
            }
            beze &= poSirce(h).equals(pred) && h.getPocet() == n;
        }
        kontrola(selectOk, "select(k) = k-tý podle priority (200 náhodných hald)");
        kontrola(rankOk, "rank = počet prvků s vyšší prioritou");
        kontrola(beze, "select a rank haldu nemění");

        AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
        kontrola(h.select(1) == null, "select na prázdné haldě: null");
        h.vloz(new Polozka("A", 1));
        kontrola(h.select(0) == null && h.select(2) == null, "select mimo 1..n: null");
        kontrola(h.rank(new Polozka("B", 5)) == -1, "rank neexistujícího: -1");
        kontrola(h.rank(null) == -1, "rank null: -1");
    }

    static void testAktualizujPrioritu() {
        System.out.println("-- aktualizujPrioritu");
        Random r = new Random(13);
        boolean ok = true;
        for (int t = 0; t < 300; t++) {
            AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
            List<Polozka> vse = new ArrayList<>();
            int n = 1 + r.nextInt(40);
            for (int i = 0; i < n; i++) {
                Polozka p = new Polozka(String.format("X%03d", i), r.nextInt(20));
                vse.add(p);
                h.vloz(p);
            }
            for (int z = 0; z < 20; z++) {
                Polozka p = vse.get(r.nextInt(n));
                p.hodnota = r.nextInt(20);
                h.aktualizujPrioritu(p);
                ok &= jeHalda(h, PODLE_HODNOTY) && h.getPocet() == n;
            }
            ok &= h.zpristupniMax() == serazeno(vse, PODLE_HODNOTY).get(0);
        }
        kontrola(ok, "po zvýšení i snížení hodnoty se halda opraví (300 × 20 změn)");
        AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
        h.vloz(new Polozka("A", 1));
        h.aktualizujPrioritu(new Polozka("B", 2));
        kontrola(h.getPocet() == 1, "prvek mimo haldu: nic se nestane");
    }

    static void testOdeberLibovolny() {
        System.out.println("-- odeber libovolného prvku");
        Random r = new Random(17);
        boolean ok = true;
        for (int t = 0; t < 300; t++) {
            AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
            List<Polozka> vse = new ArrayList<>();
            int n = 1 + r.nextInt(40);
            for (int i = 0; i < n; i++) {
                Polozka p = new Polozka(String.format("X%03d", i), r.nextInt(10));
                vse.add(p);
                h.vloz(p);
            }
            while (!vse.isEmpty()) {
                Polozka p = vse.remove(r.nextInt(vse.size()));
                ok &= h.odeber(p) == p;
                ok &= jeHalda(h, PODLE_HODNOTY) && h.getPocet() == vse.size();
                ok &= h.rank(p) == -1;
            }
        }
        kontrola(ok, "odebírání v náhodném pořadí drží vlastnost haldy");
        AbstrHeap<Polozka> h = new AbstrHeap<>(PODLE_HODNOTY);
        kontrola(h.odeber(new Polozka("A", 1)) == null, "odeber neexistujícího: null");
    }

    static void testIteratory() {
        System.out.println("-- iterátory");
        AbstrHeap<Integer> h = new AbstrHeap<>(Integer::compare);
        h.vybuduj(new Integer[]{90, 70, 80, 40, 60, 50, 30, 10});
        List<Integer> sirka = new ArrayList<>();
        for (Iterator<Integer> it = h.vytvorIterator(eTypProhl.SIRKA); it.hasNext(); ) {
            sirka.add(it.next());
        }
        kontrola(sirka.toString().equals("[90, 70, 80, 40, 60, 50, 30, 10]"), "do šířky = pořadí v poli");
        List<Integer> hloubka = new ArrayList<>();
        for (Iterator<Integer> it = h.vytvorIterator(eTypProhl.HLOUBKA); it.hasNext(); ) {
            hloubka.add(it.next());
        }
        kontrola(hloubka.toString().equals("[90, 70, 40, 10, 60, 80, 50, 30]"), "do hloubky = pre-order");

        AbstrHeap<Integer> prazdna = new AbstrHeap<>(Integer::compare);
        kontrola(!prazdna.vytvorIterator(eTypProhl.SIRKA).hasNext()
                && !prazdna.vytvorIterator(eTypProhl.HLOUBKA).hasNext(), "prázdná halda: iterátory nic nevrátí");
        Iterator<Integer> it = h.vytvorIterator(eTypProhl.HLOUBKA);
        it.next();
        h.vloz(100);
        vyjimka(it::hasNext, ConcurrentModificationException.class, "změna během průchodu");
        Iterator<Integer> konec = prazdna.vytvorIterator(eTypProhl.SIRKA);
        vyjimka(konec::next, NoSuchElementException.class, "next za koncem");
    }

    static void testVyjimky() {
        System.out.println("-- výjimky");
        AbstrHeap<Integer> h = new AbstrHeap<>(Integer::compare);
        vyjimka(h::odeberMax, AbstrHeapException.class, "odeberMax na prázdné");
        vyjimka(h::zpristupniMax, AbstrHeapException.class, "zpristupniMax na prázdné");
        vyjimka(() -> h.vloz(null), AbstrHeapException.class, "vloz null");
        vyjimka(() -> h.vybuduj(null), AbstrHeapException.class, "vybuduj null");
        vyjimka(() -> h.vybuduj(new Integer[]{1, null}), AbstrHeapException.class, "vybuduj s null prvkem");
        vyjimka(() -> h.reorganizuj(null), AbstrHeapException.class, "reorganizuj null");
        vyjimka(() -> new AbstrHeap<Integer>(null), AbstrHeapException.class, "konstruktor null");
    }

    static Comparator<Produkt> agendaKomparator(enumPriorita typ) {
        Comparator<Produkt> hlavni = typ == enumPriorita.CENA
                ? Comparator.comparingDouble(Produkt::getCena)
                : Comparator.comparingInt(Produkt::getMnozstvi);
        return hlavni.thenComparing(Produkt::getId, Comparator.reverseOrder());
    }

    static List<Produkt> poradiPodle(AgendaSklady a, enumPriorita typ) {
        List<Produkt> vse = new ArrayList<>();
        for (Produkt p : a.zobrazProdukty(null)) {
            vse.add(p);
        }
        return serazeno(vse, agendaKomparator(typ));
    }

    static void testAgenda() {
        System.out.println("-- AgendaSklady s haldou");
        AgendaSklady a = new AgendaSklady(new GeneratorProduktu(1));
        int n = a.importData("sklady.csv");
        kontrola(n == 60 && a.getPocetVHalde() == 60, "import: 60 produktů i v haldě");
        a.zrusPrioritniFrontu();
        kontrola(a.getPocetVHalde() == 0 && a.getPocetVeStromu() == 60, "zrus fronty: sklady a BVS zůstanou");
        kontrola(a.zpristupniMaxProdukt() == null && a.odeberMaxProdukt() == null, "prázdná fronta: max null");
        a.vybudujPrioritniFrontu();
        kontrola(a.getPocetVHalde() == 60, "vybudujPrioritniFrontu: 60 prvků");

        List<Produkt> podleCeny = poradiPodle(a, enumPriorita.CENA);
        kontrola(a.zpristupniMaxProdukt() == podleCeny.get(0), "max podle ceny: " + podleCeny.get(0).getId());
        boolean selectOk = true;
        boolean rankOk = true;
        for (int k = 1; k <= 60; k++) {
            selectOk &= a.select(k) == podleCeny.get(k - 1);
            rankOk &= a.rank(podleCeny.get(k - 1).getId()) == k - 1;
        }
        kontrola(selectOk, "select(1..60) podle ceny");
        kontrola(rankOk, "rank(id) = select − 1");
        kontrola(a.select(0) == null && a.select(61) == null, "select mimo 1..n: null");
        kontrola(a.rank("NEEXISTUJE") == -1, "rank neznámého ID: -1");

        a.zmenKriteriumPriority(enumPriorita.MNOZSTVI);
        List<Produkt> podleMnozstvi = poradiPodle(a, enumPriorita.MNOZSTVI);
        kontrola(a.getKriteriumPriority() == enumPriorita.MNOZSTVI, "kritérium přepnuto");
        kontrola(a.zpristupniMaxProdukt() == podleMnozstvi.get(0), "max podle množství: " + podleMnozstvi.get(0).getId());
        boolean ok = true;
        for (int k = 1; k <= 60; k++) {
            ok &= a.select(k) == podleMnozstvi.get(k - 1);
        }
        kontrola(ok, "select(1..60) podle množství");

        Produkt p = a.najdi("P003");
        a.zmenMnozstvi("P003", 100_000);
        kontrola(p.getMnozstvi() == 100_000 && a.zpristupniMaxProdukt() == p, "zmenMnozstvi při MNOZSTVI: produkt vyskočí nahoru");
        a.zmenMnozstvi("P003", 0);
        kontrola(a.rank("P003") == poradiPodle(a, enumPriorita.MNOZSTVI).indexOf(p),
                "zmenMnozstvi na 0: rank odpovídá seřazenému pořadí");

        Produkt maxPred = a.zpristupniMaxProdukt();
        a.zmenCenu("P004", 1_000_000f);
        kontrola(a.najdi("P004").getCena() == 1_000_000.0, "zmenCenu při MNOZSTVI: údaj se změní");
        kontrola(a.zpristupniMaxProdukt() == maxPred, "zmenCenu při MNOZSTVI: maximum podle množství zůstává");
        a.zmenKriteriumPriority(enumPriorita.CENA);
        kontrola(a.zpristupniMaxProdukt() == a.najdi("P004"), "po přepnutí na CENA je P004 nahoře");
        a.zmenCenu("P004", 0.5f);
        kontrola(a.najdi("P004").getCena() == 0.5 && a.zpristupniMaxProdukt() != a.najdi("P004"), "zmenCenu při CENA: P004 klesne");
        a.zmenCenu("P001", 1190.9f);
        kontrola(a.najdi("P001").getCena() == 1190.9, "float 1190.9 se uloží bez šumu");

        vyjimka(() -> a.zmenCenu("P001", -1f), IllegalArgumentException.class, "záporná cena odmítnuta");
        vyjimka(() -> a.zmenCenu("P001", Float.NaN), IllegalArgumentException.class, "NaN odmítnuta");
        vyjimka(() -> a.zmenMnozstvi("P001", -5), IllegalArgumentException.class, "záporné množství odmítnuto");
        vyjimka(() -> a.zmenCenu("NEEXISTUJE", 10f), IllegalArgumentException.class, "neznámé ID odmítnuto (cena)");
        vyjimka(() -> a.zmenMnozstvi("NEEXISTUJE", 1), IllegalArgumentException.class, "neznámé ID odmítnuto (množství)");
        vyjimka(() -> a.zmenKriteriumPriority(null), IllegalArgumentException.class, "kritérium null odmítnuto");

        Produkt max = a.zpristupniMaxProdukt();
        enumSklad kde = max.getSklad();
        int veSkladu = a.zobrazProdukty(kde).length;
        Produkt odebrany = a.odeberMaxProdukt();
        kontrola(odebrany == max, "odeberMaxProdukt vrátí maximum");
        kontrola(a.najdi(max.getId()) == null, "… a odstraní ho z BVS");
        kontrola(a.zobrazProdukty(kde).length == veSkladu - 1, "… i ze seznamu skladu");
        kontrola(a.getPocetVHalde() == 59 && a.getPocetVeStromu() == 59, "… i z haldy (59 = 59)");

        a.odeber("P010");
        kontrola(a.getPocetVHalde() == 58 && a.rank("P010") == -1, "odeber(id) maže i z haldy");
        a.odeberProdukt(enumPozice.PRVNI, enumSklad.SKLAD_2);
        kontrola(a.getPocetVHalde() == a.getPocetVeStromu(), "odeberProdukt(pozice) maže i z haldy");
        int vSkladu3 = a.zobrazProdukty(enumSklad.SKLAD_3).length;
        int predZrusenim = a.getPocetVHalde();
        a.zrus(enumSklad.SKLAD_3);
        kontrola(a.getPocetVHalde() == predZrusenim - vSkladu3, "zrušení skladu maže jeho produkty z haldy");
        int predPresunem = a.getPocetVHalde();
        a.zpristupniProdukt(enumPozice.PRVNI, enumSklad.SKLAD_1);
        a.presunProdukt(enumSklad.SKLAD_1, enumSklad.SKLAD_4);
        kontrola(a.getPocetVHalde() == predPresunem, "přesun mezi sklady haldu nemění");
        a.generuj(25, null);
        kontrola(a.getPocetVHalde() == a.getPocetVeStromu(), "generování doplní haldu");
        a.vloz(new Produkt("Z999", "Test", "Test", 5, 5), enumPozice.POSLEDNI, enumSklad.SKLAD_5);
        kontrola(a.getPocetVHalde() == a.getPocetVeStromu() && a.rank("Z999") >= 0, "ruční vložení doplní haldu");

        AgendaSklady b = new AgendaSklady();
        b.vloz(new Produkt("P002", "B", "K", 100, 1), enumPozice.POSLEDNI, enumSklad.SKLAD_1);
        b.vloz(new Produkt("P001", "A", "K", 100, 1), enumPozice.POSLEDNI, enumSklad.SKLAD_1);
        b.vloz(new Produkt("P003", "C", "K", 100, 1), enumPozice.POSLEDNI, enumSklad.SKLAD_1);
        kontrola(b.select(1).getId().equals("P001") && b.select(3).getId().equals("P003"),
                "shodná cena: menší ID má přednost");
        a.zrus(null);
        kontrola(a.getPocetVHalde() == 0, "zrušení všech skladů vyprázdní haldu");
    }

    static void testAgendaNahodne() {
        System.out.println("-- AgendaSklady náhodně: halda = BVS");
        Random r = new Random(99);
        AgendaSklady a = new AgendaSklady(new GeneratorProduktu(3));
        boolean ok = true;
        for (int krok = 0; krok < 3000; krok++) {
            int op = r.nextInt(8);
            try {
                switch (op) {
                    case 0, 1 -> a.generuj(1 + r.nextInt(3), enumSklad.values()[r.nextInt(5)]);
                    case 2 -> a.odeberMaxProdukt();
                    case 3 -> {
                        Produkt[] vse = a.zobrazProdukty(null);
                        if (vse.length > 0) {
                            a.odeber(vse[r.nextInt(vse.length)].getId());
                        }
                    }
                    case 4 -> {
                        Produkt[] vse = a.zobrazProdukty(null);
                        if (vse.length > 0) {
                            a.zmenCenu(vse[r.nextInt(vse.length)].getId(), r.nextInt(1000));
                        }
                    }
                    case 5 -> {
                        Produkt[] vse = a.zobrazProdukty(null);
                        if (vse.length > 0) {
                            a.zmenMnozstvi(vse[r.nextInt(vse.length)].getId(), r.nextInt(50));
                        }
                    }
                    case 6 -> a.zmenKriteriumPriority(enumPriorita.values()[r.nextInt(2)]);
                    default -> a.odeberProdukt(enumPozice.PRVNI, enumSklad.values()[r.nextInt(5)]);
                }
            } catch (RuntimeException e) {
                // prázdný sklad – ignorujeme
            }
            ok &= a.getPocetVHalde() == a.getPocetVeStromu();
            if (krok % 50 == 0 && a.getPocetVHalde() > 0) {
                List<Produkt> poradi = poradiPodle(a, a.getKriteriumPriority());
                ok &= a.zpristupniMaxProdukt() == poradi.get(0);
                int k = 1 + r.nextInt(poradi.size());
                ok &= a.select(k) == poradi.get(k - 1);
                ok &= a.rank(poradi.get(k - 1).getId()) == k - 1;
            }
        }
        kontrola(ok, "3000 náhodných operací: halda, BVS a sklady se shodují, max/select/rank sedí");
    }

    static void kontrola(boolean podminka, String popis) {
        celkem++;
        if (!podminka) {
            chyb++;
        }
        System.out.println((podminka ? "  OK     " : "  CHYBA  ") + popis);
    }

    static void vyjimka(Runnable akce, Class<? extends Throwable> typ, String popis) {
        boolean spravne = false;
        try {
            akce.run();
        } catch (Throwable t) {
            spravne = typ.isInstance(t);
        }
        kontrola(spravne, popis + " → " + typ.getSimpleName());
    }
}
