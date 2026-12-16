import tabulky.AbstrTableArray;
import tabulky.AbstrTableBVS;
import tabulky.AbstrTableSortedList;
import tabulky.AbstrTableUnSortedList;
import tabulky.ITabulka;
import tabulky.TabulkaException;
import tabulky.eTypHledani;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;

// Проверка правильности всех пяти вариантов таблицы (SortedList в двух режимах поиска).
// Эталон — java.util.TreeMap: те же случайные операции выполняются в обоих,
// результаты должны совпадать после каждого шага.
public class TestyTabulek {
    private static int celkem = 0;
    private static int chyb = 0;

    public static void main(String[] args) {
        test("AbstrTableArray", AbstrTableArray::new);
        test("AbstrTableUnSortedList", AbstrTableUnSortedList::new);
        test("AbstrTableSortedList SEKVENCNI", () -> new AbstrTableSortedList<>(eTypHledani.SEKVENCNI));
        test("AbstrTableSortedList BINARNI", () -> new AbstrTableSortedList<>(eTypHledani.BINARNI));
        test("AbstrTableBVS", AbstrTableBVS::new);
        testSerazenyPruchod();

        System.out.println();
        System.out.println(chyb == 0 ? "VŠECHNY TESTY PROŠLY (" + celkem + " kontrol)"
                : "SELHÁNÍ: " + chyb + " z " + celkem + " kontrol");
        System.exit(chyb == 0 ? 0 : 1);
    }

    static void test(String nazev, Supplier<ITabulka<Integer, String>> vyrobce) {
        System.out.println("-- " + nazev);
        ITabulka<Integer, String> t = vyrobce.get();

        kontrola(t.jePrazdny() && t.getPocet() == 0, "nová tabulka je prázdná");
        kontrola(t.najdi(5) == null && t.odeber(5) == null, "najdi/odeber v prázdné → null");

        t.vloz(5, "pět");
        t.vloz(1, "jedna");
        t.vloz(8, "osm");
        kontrola(t.getPocet() == 3 && "jedna".equals(t.najdi(1)) && "osm".equals(t.najdi(8)), "vloz + najdi");
        kontrola(t.najdi(7) == null, "neexistující klíč → null");
        vyjimka(() -> t.vloz(5, "znovu"), "duplicitní klíč odmítnut");
        kontrola(t.getPocet() == 3, "po odmítnuté duplicitě se počet nezměnil");
        vyjimka(() -> t.vloz(null, "x"), "klíč null odmítnut");
        vyjimka(() -> t.vloz(9, null), "hodnota null odmítnuta");
        vyjimka(() -> t.najdi(null), "najdi(null) odmítnuto");
        kontrola("pět".equals(t.odeber(5)) && t.najdi(5) == null && t.getPocet() == 2, "odeber vrátí hodnotu a klíč zmizí");
        kontrola(t.odeber(5) == null, "druhé odebrání → null");
        t.zrus();
        kontrola(t.jePrazdny() && t.najdi(1) == null, "zrus vyprázdní tabulku");

        // náhodné operace proti TreeMap
        Random r = new Random(nazev.hashCode());
        boolean ok = true;
        for (int kolo = 0; kolo < 20; kolo++) {
            ITabulka<Integer, String> tab = vyrobce.get();
            TreeMap<Integer, String> vzor = new TreeMap<>();
            for (int krok = 0; krok < 600; krok++) {
                int klic = r.nextInt(150);
                int op = r.nextInt(3);
                if (op == 0) {
                    String h = "h" + klic + "_" + krok;
                    boolean melo = !vzor.containsKey(klic);
                    try {
                        tab.vloz(klic, h);
                        ok &= melo;
                        vzor.put(klic, h);
                    } catch (TabulkaException e) {
                        ok &= !melo;
                    }
                } else if (op == 1) {
                    ok &= eq(tab.najdi(klic), vzor.get(klic));
                } else {
                    ok &= eq(tab.odeber(klic), vzor.remove(klic));
                }
                ok &= tab.getPocet() == vzor.size();
            }
            List<String> hodnoty = new ArrayList<>();
            for (String h : tab) {
                hodnoty.add(h);
            }
            ok &= hodnoty.size() == vzor.size() && hodnoty.containsAll(vzor.values());
        }
        kontrola(ok, "20 × 600 náhodných operací se shoduje s TreeMap");

        // velký objem: rozšiřování pole, dlouhé seznamy
        ITabulka<Integer, String> velka = vyrobce.get();
        for (int i = 0; i < 3000; i++) {
            velka.vloz((i * 7919) % 3001, "v" + i);
        }
        boolean vse = velka.getPocet() == 3000;
        for (int i = 0; i < 3000; i++) {
            vse &= ("v" + i).equals(velka.najdi((i * 7919) % 3001));
        }
        kontrola(vse, "3000 prvků: vše dohledatelné");
    }

    static void testSerazenyPruchod() {
        System.out.println("-- pořadí průchodu");
        AbstrTableSortedList<Integer, String> s = new AbstrTableSortedList<>(eTypHledani.BINARNI);
        AbstrTableBVS<Integer, String> b = new AbstrTableBVS<>();
        for (int k : new int[]{5, 1, 6, 8, 2}) {
            s.vloz(k, String.valueOf(k));
            b.vloz(k, String.valueOf(k));
        }
        kontrola(String.join(" ", s).equals("1 2 5 6 8"), "SortedList prochází vzestupně: 1 2 5 6 8");
        kontrola(String.join(" ", b).equals("1 2 5 6 8"), "BVS (in-order) prochází vzestupně");
        AbstrTableUnSortedList<Integer, String> u = new AbstrTableUnSortedList<>();
        for (int k : new int[]{5, 1, 6, 8, 2}) {
            u.vloz(k, String.valueOf(k));
        }
        kontrola(String.join(" ", u).equals("5 1 6 8 2"), "UnSortedList drží pořadí vložení: 5 1 6 8 2");
        s.setTypHledani(eTypHledani.SEKVENCNI);
        kontrola("6".equals(s.najdi(6)) && s.getTypHledani() == eTypHledani.SEKVENCNI, "přepnutí typu hledání za běhu");
    }

    static boolean eq(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }

    static void kontrola(boolean podminka, String popis) {
        celkem++;
        if (!podminka) {
            chyb++;
        }
        System.out.println((podminka ? "  OK     " : "  CHYBA  ") + popis);
    }

    static void vyjimka(Runnable akce, String popis) {
        boolean spravne = false;
        try {
            akce.run();
        } catch (TabulkaException e) {
            spravne = true;
        } catch (RuntimeException e) {
            spravne = false;
        }
        kontrola(spravne, popis + " → TabulkaException");
    }
}
