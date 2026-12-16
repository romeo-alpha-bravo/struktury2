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
import java.util.TreeSet;
import java.util.function.Supplier;

// Проверка правильности всех пяти вариантов (SortedList в двух режимах поиска).
// Эталон — java.util.TreeSet: те же случайные операции выполняются в обоих,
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
        testPoradiPruchodu();

        System.out.println();
        System.out.println(chyb == 0 ? "VŠECHNY TESTY PROŠLY (" + celkem + " kontrol)"
                : "SELHÁNÍ: " + chyb + " z " + celkem + " kontrol");
        System.exit(chyb == 0 ? 0 : 1);
    }

    static void test(String nazev, Supplier<ITabulka<Integer>> vyrobce) {
        System.out.println("-- " + nazev);
        ITabulka<Integer> t = vyrobce.get();

        kontrola(t.jePrazdny() && t.getPocet() == 0, "nová struktura je prázdná");
        kontrola(t.najdi(5) == null && t.odeber(5) == null, "najdi/odeber v prázdné → null");

        t.vloz(5);
        t.vloz(1);
        t.vloz(8);
        kontrola(t.getPocet() == 3 && t.najdi(1) == 1 && t.najdi(8) == 8, "vloz + najdi");
        kontrola(t.najdi(7) == null, "neexistující prvek → null");
        vyjimka(() -> t.vloz(5), "duplicitní prvek odmítnut");
        kontrola(t.getPocet() == 3, "po odmítnuté duplicitě se počet nezměnil");
        vyjimka(() -> t.vloz(null), "null odmítnut");
        vyjimka(() -> t.najdi(null), "najdi(null) odmítnuto");
        kontrola(t.odeber(5) == 5 && t.najdi(5) == null && t.getPocet() == 2, "odeber vrátí prvek a ten zmizí");
        kontrola(t.odeber(5) == null, "druhé odebrání → null");
        t.zrus();
        kontrola(t.jePrazdny() && t.najdi(1) == null, "zrus vyprázdní strukturu");

        Random r = new Random(nazev.hashCode());
        boolean ok = true;
        for (int kolo = 0; kolo < 20; kolo++) {
            ITabulka<Integer> tab = vyrobce.get();
            TreeSet<Integer> vzor = new TreeSet<>();
            for (int krok = 0; krok < 600; krok++) {
                int x = r.nextInt(150);
                int op = r.nextInt(3);
                if (op == 0) {
                    boolean melo = !vzor.contains(x);
                    try {
                        tab.vloz(x);
                        ok &= melo;
                        vzor.add(x);
                    } catch (TabulkaException e) {
                        ok &= !melo;
                    }
                } else if (op == 1) {
                    ok &= vzor.contains(x) ? Integer.valueOf(x).equals(tab.najdi(x)) : tab.najdi(x) == null;
                } else {
                    Integer o = tab.odeber(x);
                    ok &= vzor.remove(x) ? Integer.valueOf(x).equals(o) : o == null;
                }
                ok &= tab.getPocet() == vzor.size();
            }
            List<Integer> prvky = new ArrayList<>();
            for (Integer p : tab) {
                prvky.add(p);
            }
            ok &= prvky.size() == vzor.size() && prvky.containsAll(vzor);
        }
        kontrola(ok, "20 × 600 náhodných operací se shoduje s TreeSet");

        ITabulka<Integer> velka = vyrobce.get();
        for (int i = 0; i < 3000; i++) {
            velka.vloz((i * 7919) % 3001);
        }
        boolean vse = velka.getPocet() == 3000;
        for (int i = 0; i < 3000; i++) {
            int x = (i * 7919) % 3001;
            vse &= velka.najdi(x) == x;
        }
        kontrola(vse, "3000 prvků: vše dohledatelné");
    }

    static void testPoradiPruchodu() {
        System.out.println("-- pořadí průchodu");
        AbstrTableSortedList<Integer> s = new AbstrTableSortedList<>(eTypHledani.BINARNI);
        AbstrTableBVS<Integer> b = new AbstrTableBVS<>();
        AbstrTableUnSortedList<Integer> u = new AbstrTableUnSortedList<>();
        for (int x : new int[]{5, 1, 6, 8, 2}) {
            s.vloz(x);
            b.vloz(x);
            u.vloz(x);
        }
        kontrola(text(s).equals("1 2 5 6 8"), "SortedList prochází vzestupně: 1 2 5 6 8");
        kontrola(text(b).equals("1 2 5 6 8"), "BVS (in-order) prochází vzestupně");
        kontrola(text(u).equals("5 1 6 8 2"), "UnSortedList drží pořadí vložení: 5 1 6 8 2");
        s.setTypHledani(eTypHledani.SEKVENCNI);
        kontrola(s.najdi(6) == 6 && s.getTypHledani() == eTypHledani.SEKVENCNI, "přepnutí typu hledání za běhu");
    }

    static String text(Iterable<Integer> t) {
        StringBuilder sb = new StringBuilder();
        for (Integer x : t) {
            sb.append(sb.length() == 0 ? "" : " ").append(x);
        }
        return sb.toString();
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
