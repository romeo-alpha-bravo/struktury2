package tabulky;

import java.util.Iterator;
import java.util.NoSuchElementException;

// Таблица на динамическом массиве, НЕ отсортированном.
// Пары лежат в порядке вставки: индексы 0 .. pocet-1 заняты, дальше пусто (как в куче из работы C).
//
// Сложности:
//   vloz   – O(n): сначала надо пройти весь массив и убедиться, что такого ключа нет
//            (ключ в таблице уникален), само добавление в конец O(1) амортизированно;
//   najdi  – O(n): последовательный поиск, массив не отсортирован;
//   odeber – O(n) поиск + O(1) удаление: на место удалённого ставим последний элемент,
//            сдвигать половину массива не нужно, потому что порядок нам не важен.
public class AbstrTableArray<K extends Comparable<K>, V> implements ITabulka<K, V> {
    private static final int POCATECNI_KAPACITA = 10;

    private Par<K, V>[] pole;
    private int pocet;

    public AbstrTableArray() {
        pole = novePole(POCATECNI_KAPACITA);
    }

    // new Par<K, V>[n] в Java написать нельзя (type erasure), поэтому создаём
    // «сырой» массив Par[] и приводим тип — тот же приём, что (T[]) new Object[] в AbstrHeap
    @SuppressWarnings("unchecked")
    private static <K, V> Par<K, V>[] novePole(int kapacita) {
        return (Par<K, V>[]) new Par[kapacita];
    }

    @Override
    public void zrus() {
        pole = novePole(POCATECNI_KAPACITA);
        pocet = 0;
    }

    @Override
    public boolean jePrazdny() {
        return pocet == 0;
    }

    @Override
    public int getPocet() {
        return pocet;
    }

    // последовательный поиск: индекс пары с этим ключом или -1
    private int indexKlice(K klic) {
        for (int i = 0; i < pocet; i++) {
            if (pole[i].klic.compareTo(klic) == 0) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public V najdi(K klic) {
        Kontrola.klic(klic);
        int i = indexKlice(klic);
        return i < 0 ? null : pole[i].hodnota;
    }

    @Override
    public void vloz(K klic, V hodnota) {
        Kontrola.klic(klic);
        Kontrola.hodnota(hodnota);
        if (indexKlice(klic) >= 0) {
            throw Kontrola.duplicita(klic);
        }
        if (pocet == pole.length) {
            zvetsi();
        }
        pole[pocet] = new Par<>(klic, hodnota);   // первая свободная ячейка — конец
        pocet++;
    }

    // массив полон → новый вдвое больше, переносим ссылки (амортизированно O(1) на вставку)
    private void zvetsi() {
        Par<K, V>[] nove = novePole(2 * pole.length);
        for (int i = 0; i < pocet; i++) {
            nove[i] = pole[i];
        }
        pole = nove;
    }

    @Override
    public V odeber(K klic) {
        Kontrola.klic(klic);
        int i = indexKlice(klic);
        if (i < 0) {
            return null;
        }
        V hodnota = pole[i].hodnota;
        pole[i] = pole[pocet - 1];   // последний элемент занимает освободившееся место
        pole[pocet - 1] = null;      // чтобы не держать лишнюю ссылку
        pocet--;
        return hodnota;
    }

    // обход в порядке массива (порядок вставки, после удалений немного перемешан)
    @Override
    public Iterator<V> iterator() {
        return new Iterator<V>() {
            private int index = 0;

            @Override
            public boolean hasNext() {
                return index < pocet;
            }

            @Override
            public V next() {
                if (!hasNext()) {
                    throw new NoSuchElementException("Průchod tabulkou skončil.");
                }
                return pole[index++].hodnota;
            }
        };
    }
}
