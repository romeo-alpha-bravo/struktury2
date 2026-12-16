package tabulky;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;

// Работа D, часть C: сравнение времени операций Vlož / Najdi / Odeber.
//
// Как меряем (так, как было на доске):
//   1) генерируем 1000 РАЗНЫХ случайных ключей (seed фиксирован → каждый запуск те же числа);
//   2) во ВСЕ таблицы вставляем их в ОДНОМ И ТОМ ЖЕ порядке (например 5 1 6 8 2 ...);
//   3) засекаем время: 1000× vloz, потом 1000× najdi, потом 1000× odeber.
//      Для najdi и odeber ключи перемешаны (тоже фиксированным seed), чтобы не искать
//      всегда в порядке вставки — иначе массив и неотсортированный список
//      находили бы первые ключи подозрительно быстро.
//
// Почему не один прогон, а много:
//   Java сначала интерпретирует код и только потом JIT-компилятор переводит «горячие» методы
//   в машинный код. Первые прогоны поэтому медленнее. Делаем ROZEHRATI прогонов «на прогрев»
//   и не учитываем их, потом OPAKOVANI прогонов и берём МЕДИАНУ — она не чувствительна
//   к случайным выбросам (сборщик мусора, другой процесс на компьютере).
//
// Результат: таблица в консоли (обязательно по заданию) + файл vysledky_mereni.csv для графиков.
public class MereniTabulek {
    private static final int POCET_OPERACI = 1000;
    private static final int ROZSAH_KLICU = 1_000_000;
    private static final long SEED = 2026L;
    private static final int ROZEHRATI = 20;
    private static final int OPAKOVANI = 101;

    // для эксперимента «как время растёт с n»: меньше прогонов, иначе долго
    private static final int[] VELIKOSTI = {250, 500, 1000, 2000, 4000};
    private static final int ROZEHRATI_SKALOVANI = 5;
    private static final int OPAKOVANI_SKALOVANI = 11;

    private static final String[] OPERACE = {"Vlož", "Najdi", "Odeber"};

    // одна строка результатов: название структуры + медианы времени трёх операций (в мкс)
    private static final class Vysledek {
        final String nazev;
        final double[] median = new double[3];
        final double[] min = new double[3];
        final double[] max = new double[3];

        Vysledek(String nazev) {
            this.nazev = nazev;
        }
    }

    public static void main(String[] args) throws IOException {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : POCET_OPERACI;

        Integer[] klice = nahodneUnikatniKlice(n, new Random(SEED));
        Integer[] poradiHledani = zamichej(klice, new Random(SEED + 1));
        Integer[] poradiOdebirani = zamichej(klice, new Random(SEED + 2));

        System.out.println("SEMESTRÁLNÍ PRÁCE D – porovnání implementací ADS Tabulka");
        System.out.println("Počet operací: " + n + "× Vlož, " + n + "× Najdi, " + n + "× Odeber");
        System.out.println("Klíče: " + n + " různých náhodných celých čísel (seed " + SEED
                + "), do všech struktur ve stejném pořadí: " + ukazka(klice));
        System.out.println("Rozehřátí JIT: " + ROZEHRATI + " běhů, měřeno: " + OPAKOVANI
                + " běhů, uveden medián (min – max).");
        System.out.println();

        Vysledek[] vysledky = {
                zmer("AbstrTableArray", AbstrTableArray::new, klice, poradiHledani, poradiOdebirani),
                zmer("AbstrTableUnSortedList", AbstrTableUnSortedList::new, klice, poradiHledani, poradiOdebirani),
                zmer("AbstrTableSortedList sekvenční",
                        () -> new AbstrTableSortedList<>(eTypHledani.SEKVENCNI), klice, poradiHledani, poradiOdebirani),
                zmer("AbstrTableSortedList binární",
                        () -> new AbstrTableSortedList<>(eTypHledani.BINARNI), klice, poradiHledani, poradiOdebirani),
                zmer("AbstrTableBVS", AbstrTableBVS::new, klice, poradiHledani, poradiOdebirani),
        };

        vypisTabulku("Výsledky (medián, mikrosekundy za " + n + " operací)", vysledky, n);
        vypisPodrobne(vysledky);

        // дополнительный эксперимент: те же ключи, но вставленные ПО ВОЗРАСТАНИЮ.
        // BVS вырождается в цепочку, отсортированный список вставляет всегда в конец.
        Integer[] serazene = klice.clone();
        Arrays.sort(serazene);
        Vysledek[] serazeneVysledky = {
                zmer("AbstrTableSortedList binární",
                        () -> new AbstrTableSortedList<>(eTypHledani.BINARNI), serazene, poradiHledani, poradiOdebirani),
                zmer("AbstrTableBVS", AbstrTableBVS::new, serazene, poradiHledani, poradiOdebirani),
        };
        System.out.println();
        vypisTabulku("Doplněk: klíče vkládané seřazeně (vzestupně)", serazeneVysledky, n);
        System.out.println("Výška BVS: náhodné pořadí = " + vyskaStromu(klice)
                + ", seřazené pořadí = " + vyskaStromu(serazene)
                + " (nejmenší možná pro " + n + " prvků = " + nejmensiVyska(n) + ")");

        // эксперимент: как время растёт с размером. Если операция O(n), то 1000 операций
        // на таблице из n элементов стоят ~n² — при удвоении n время растёт примерно вчетверо.
        // У BVS (O(log n) на операцию) рост почти линейный.
        System.out.println();
        System.out.println("Doplněk: závislost na velikosti (n operací nad n prvky, medián v µs)");
        Vysledek[][] skalovani = new Vysledek[VELIKOSTI.length][];
        for (int v = 0; v < VELIKOSTI.length; v++) {
            int m = VELIKOSTI[v];
            Integer[] k = nahodneUnikatniKlice(m, new Random(SEED));
            Integer[] h = zamichej(k, new Random(SEED + 1));
            Integer[] o = zamichej(k, new Random(SEED + 2));
            skalovani[v] = new Vysledek[]{
                    zmer("AbstrTableArray", AbstrTableArray::new, k, h, o, ROZEHRATI_SKALOVANI, OPAKOVANI_SKALOVANI),
                    zmer("AbstrTableUnSortedList", AbstrTableUnSortedList::new, k, h, o,
                            ROZEHRATI_SKALOVANI, OPAKOVANI_SKALOVANI),
                    zmer("AbstrTableSortedList sekvenční", () -> new AbstrTableSortedList<>(eTypHledani.SEKVENCNI),
                            k, h, o, ROZEHRATI_SKALOVANI, OPAKOVANI_SKALOVANI),
                    zmer("AbstrTableSortedList binární", () -> new AbstrTableSortedList<>(eTypHledani.BINARNI),
                            k, h, o, ROZEHRATI_SKALOVANI, OPAKOVANI_SKALOVANI),
                    zmer("AbstrTableBVS", AbstrTableBVS::new, k, h, o, ROZEHRATI_SKALOVANI, OPAKOVANI_SKALOVANI),
            };
        }
        vypisSkalovani(skalovani, 1);   // в консоль только Najdi, чтобы таблица была читаемой

        Path csv = Path.of("vysledky_mereni.csv");
        ulozCsv(csv, vysledky, serazeneVysledky, n);
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(csv, StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.APPEND))) {
            for (int v = 0; v < VELIKOSTI.length; v++) {
                zapis(w, "skalovani", skalovani[v], VELIKOSTI[v]);
            }
        }
        System.out.println();
        System.out.println("Data pro grafy uložena do " + csv.toAbsolutePath());
    }

    // n разных случайных чисел: берём случайные, пока не наберётся n уникальных
    private static Integer[] nahodneUnikatniKlice(int n, Random r) {
        boolean[] pouzito = new boolean[ROZSAH_KLICU];
        Integer[] klice = new Integer[n];
        int i = 0;
        while (i < n) {
            int k = r.nextInt(ROZSAH_KLICU);
            if (!pouzito[k]) {
                pouzito[k] = true;
                klice[i++] = k;
            }
        }
        return klice;
    }

    // копия массива, перемешанная алгоритмом Фишера–Йетса
    private static Integer[] zamichej(Integer[] puvodni, Random r) {
        Integer[] a = puvodni.clone();
        for (int i = a.length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            Integer tmp = a[i];
            a[i] = a[j];
            a[j] = tmp;
        }
        return a;
    }

    // Замер одной структуры. Каждый прогон — новая пустая таблица.
    private static Vysledek zmer(String nazev, Supplier<ITabulka<Integer, Integer>> vyrobce,
                                 Integer[] vkladani, Integer[] hledani, Integer[] odebirani) {
        return zmer(nazev, vyrobce, vkladani, hledani, odebirani, ROZEHRATI, OPAKOVANI);
    }

    private static Vysledek zmer(String nazev, Supplier<ITabulka<Integer, Integer>> vyrobce,
                                 Integer[] vkladani, Integer[] hledani, Integer[] odebirani,
                                 int rozehrati, int opakovani) {
        double[][] casy = new double[3][opakovani];
        long kontrolniSoucet = 0;   // результат «используем», чтобы JIT не выкинул вызовы как ненужные

        for (int beh = 0; beh < rozehrati + opakovani; beh++) {
            ITabulka<Integer, Integer> t = vyrobce.get();

            long start = System.nanoTime();
            for (Integer k : vkladani) {
                t.vloz(k, k);
            }
            long poVlozeni = System.nanoTime();
            for (Integer k : hledani) {
                kontrolniSoucet += t.najdi(k);
            }
            long poHledani = System.nanoTime();
            for (Integer k : odebirani) {
                kontrolniSoucet += t.odeber(k);
            }
            long konec = System.nanoTime();

            if (!t.jePrazdny()) {
                throw new IllegalStateException(nazev + ": po odebrání všech klíčů není tabulka prázdná.");
            }
            if (beh >= rozehrati) {
                int i = beh - rozehrati;
                casy[0][i] = (poVlozeni - start) / 1000.0;   // нс → мкс
                casy[1][i] = (poHledani - poVlozeni) / 1000.0;
                casy[2][i] = (konec - poHledani) / 1000.0;
            }
        }
        if (kontrolniSoucet == 42) {
            System.out.print("");   // никогда не выполнится, только «трогаем» переменную
        }

        Vysledek v = new Vysledek(nazev);
        for (int op = 0; op < 3; op++) {
            double[] c = casy[op].clone();
            Arrays.sort(c);
            v.median[op] = c.length % 2 == 1 ? c[c.length / 2] : (c[c.length / 2 - 1] + c[c.length / 2]) / 2;
            v.min[op] = c[0];
            v.max[op] = c[c.length - 1];
        }
        return v;
    }

    private static void vypisTabulku(String nadpis, Vysledek[] vysledky, int n) {
        System.out.println(nadpis);
        String radek = "-".repeat(34 + 3 * 14);
        System.out.println(radek);
        System.out.printf(Locale.ROOT, "%-34s%14s%14s%14s%n", "Implementace", "Vlož [µs]", "Najdi [µs]", "Odeber [µs]");
        System.out.println(radek);
        for (Vysledek v : vysledky) {
            System.out.printf(Locale.ROOT, "%-34s%14.1f%14.1f%14.1f%n", v.nazev, v.median[0], v.median[1], v.median[2]);
        }
        System.out.println(radek);
        // самая быстрая структура для каждой операции
        for (int op = 0; op < 3; op++) {
            Vysledek nej = vysledky[0];
            for (Vysledek v : vysledky) {
                if (v.median[op] < nej.median[op]) {
                    nej = v;
                }
            }
            System.out.printf(Locale.ROOT, "Nejrychlejší %-7s %s (%.1f µs, tj. %.3f µs na operaci)%n",
                    OPERACE[op] + ":", nej.nazev, nej.median[op], nej.median[op] / n);
        }
    }

    private static void vypisPodrobne(Vysledek[] vysledky) {
        System.out.println();
        System.out.println("Rozptyl měření (min – max v µs):");
        for (Vysledek v : vysledky) {
            System.out.printf(Locale.ROOT, "  %-32s Vlož %.0f–%.0f | Najdi %.0f–%.0f | Odeber %.0f–%.0f%n",
                    v.nazev, v.min[0], v.max[0], v.min[1], v.max[1], v.min[2], v.max[2]);
        }
    }

    private static void vypisSkalovani(Vysledek[][] skalovani, int op) {
        System.out.printf(Locale.ROOT, "%-34s", "Najdi [µs] \\ n");
        for (int m : VELIKOSTI) {
            System.out.printf(Locale.ROOT, "%10d", m);
        }
        System.out.println();
        for (int i = 0; i < skalovani[0].length; i++) {
            System.out.printf(Locale.ROOT, "%-34s", skalovani[0][i].nazev);
            for (int v = 0; v < VELIKOSTI.length; v++) {
                System.out.printf(Locale.ROOT, "%10.0f", skalovani[v][i].median[op]);
            }
            System.out.println();
        }
    }

    private static int vyskaStromu(Integer[] poradi) {
        AbstrTableBVS<Integer, Integer> b = new AbstrTableBVS<>();
        for (Integer k : poradi) {
            b.vloz(k, k);
        }
        return b.getVyska();
    }

    private static int nejmensiVyska(int n) {
        int vyska = 0;
        long vejdeSe = 0;
        while (vejdeSe < n) {
            vyska++;
            vejdeSe = 2 * vejdeSe + 1;
        }
        return vyska;
    }

    private static String ukazka(Integer[] klice) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.min(6, klice.length); i++) {
            s.append(klice[i]).append(' ');
        }
        return s.append("…").toString();
    }

    // CSV: одна строка = структура × операция; удобно для Excel и для pandas
    private static void ulozCsv(Path soubor, Vysledek[] nahodne, Vysledek[] serazene, int n) throws IOException {
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(soubor, StandardCharsets.UTF_8))) {
            w.println("poradi_klicu,implementace,operace,pocet_operaci,median_us,min_us,max_us");
            zapis(w, "nahodne", nahodne, n);
            zapis(w, "serazene", serazene, n);
        }
    }

    private static void zapis(PrintWriter w, String poradi, Vysledek[] vysledky, int n) {
        for (Vysledek v : vysledky) {
            for (int op = 0; op < 3; op++) {
                w.printf(Locale.ROOT, "%s,%s,%s,%d,%.2f,%.2f,%.2f%n",
                        poradi, v.nazev, OPERACE[op], n, v.median[op], v.min[op], v.max[op]);
            }
        }
    }
}
