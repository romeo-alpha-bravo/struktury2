package tabulky;

import abstrdoublelist.AbstrDoubleList;
import abstrdoublelist.IAbstrDoubleList;

import java.util.Iterator;

// Таблица на НЕотсортированном двусвязном списке из работы A (AbstrDoubleList).
// Новая пара всегда идёт в конец списка — порядок вставки.
//
// Сложности:
//   vloz   – O(n): проверка уникальности ключа проходит весь список, вставка в конец O(1);
//   najdi  – O(n): последовательный проход;
//   odeber – O(n): найти элемент проходом, сделать его «aktuální» и удалить (само удаление O(1),
//            в связном списке ничего не сдвигается, только перевешиваются ссылки).
public class AbstrTableUnSortedList<K extends Comparable<K>, V> implements ITabulka<K, V> {
    private final IAbstrDoubleList<Par<K, V>> seznam = new AbstrDoubleList<>();
    // список из A не хранит количество, поэтому считаем сами
    private int pocet;

    @Override
    public void zrus() {
        seznam.zrus();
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

    // для поиска удобен for-each: AbstrDoubleList реализует Iterable
    @Override
    public V najdi(K klic) {
        Kontrola.klic(klic);
        for (Par<K, V> p : seznam) {
            if (p.klic.compareTo(klic) == 0) {
                return p.hodnota;
            }
        }
        return null;
    }

    @Override
    public void vloz(K klic, V hodnota) {
        Kontrola.klic(klic);
        Kontrola.hodnota(hodnota);
        if (najdi(klic) != null) {
            throw Kontrola.duplicita(klic);
        }
        seznam.vlozPosledni(new Par<>(klic, hodnota));
        pocet++;
    }

    @Override
    public V odeber(K klic) {
        Kontrola.klic(klic);
        if (pocet == 0) {
            return null;
        }
        // для удаления нужен «aktuální» элемент, поэтому идём не итератором,
        // а через zpristupniPrvni / zpristupniNaslednika, которые двигают aktuální
        Par<K, V> p = seznam.zpristupniPrvni();
        for (int i = 0; i < pocet; i++) {
            if (p.klic.compareTo(klic) == 0) {
                seznam.odeberAktualni();
                pocet--;
                return p.hodnota;
            }
            if (i < pocet - 1) {               // у последнего элемента следующего нет
                p = seznam.zpristupniNaslednika();
            }
        }
        return null;
    }

    @Override
    public Iterator<V> iterator() {
        Iterator<Par<K, V>> it = seznam.iterator();
        return new Iterator<V>() {
            @Override
            public boolean hasNext() {
                return it.hasNext();
            }

            @Override
            public V next() {
                return it.next().hodnota;
            }
        };
    }
}
