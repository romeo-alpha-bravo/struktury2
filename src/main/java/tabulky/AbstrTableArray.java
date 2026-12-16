package tabulky;

import java.util.Iterator;
import java.util.NoSuchElementException;

// Структура на динамическом массиве, НЕ отсортированном.
// Элементы лежат в порядке вставки: индексы 0 .. pocet-1 заняты, дальше пусто (как в куче из работы C).
//
// Сложности:
//   vloz   – O(n): сначала надо пройти весь массив и убедиться, что такого элемента нет,
//            само добавление в конец O(1) амортизированно;
//   najdi  – O(n): последовательный поиск, массив не отсортирован;
//   odeber – O(n) поиск + O(1) удаление: на место удалённого ставим последний элемент,
//            сдвигать половину массива не нужно, потому что порядок нам не важен.
public class AbstrTableArray<T extends Comparable<T>> implements ITabulka<T> {
    private static final int POCATECNI_KAPACITA = 10;

    private T[] pole;
    private int pocet;

    public AbstrTableArray() {
        pole = novePole(POCATECNI_KAPACITA);
    }

    // new T[n] в Java написать нельзя (type erasure), поэтому создаём
    // массив Comparable[] и приводим тип — тот же приём, что (T[]) new Object[] в AbstrHeap
    @SuppressWarnings("unchecked")
    private T[] novePole(int kapacita) {
        return (T[]) new Comparable[kapacita];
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

    // последовательный поиск: индекс элемента или -1
    private int index(T prvek) {
        for (int i = 0; i < pocet; i++) {
            if (pole[i].compareTo(prvek) == 0) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public T najdi(T prvek) {
        Kontrola.prvek(prvek);
        int i = index(prvek);
        return i < 0 ? null : pole[i];
    }

    @Override
    public void vloz(T prvek) {
        Kontrola.prvek(prvek);
        if (index(prvek) >= 0) {
            throw Kontrola.duplicita(prvek);
        }
        if (pocet == pole.length) {
            zvetsi();
        }
        pole[pocet] = prvek;   // первая свободная ячейка — конец
        pocet++;
    }

    // массив полон → новый вдвое больше, переносим элементы (амортизированно O(1) на вставку)
    private void zvetsi() {
        T[] nove = novePole(2 * pole.length);
        for (int i = 0; i < pocet; i++) {
            nove[i] = pole[i];
        }
        pole = nove;
    }

    @Override
    public T odeber(T prvek) {
        Kontrola.prvek(prvek);
        int i = index(prvek);
        if (i < 0) {
            return null;
        }
        T odebrany = pole[i];
        pole[i] = pole[pocet - 1];   // последний элемент занимает освободившееся место
        pole[pocet - 1] = null;      // чтобы не держать лишнюю ссылку
        pocet--;
        return odebrany;
    }

    // обход в порядке массива (порядок вставки, после удалений немного перемешан)
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private int index = 0;

            @Override
            public boolean hasNext() {
                return index < pocet;
            }

            @Override
            public T next() {
                if (!hasNext()) {
                    throw new NoSuchElementException("Průchod strukturou skončil.");
                }
                return pole[index++];
            }
        };
    }
}
