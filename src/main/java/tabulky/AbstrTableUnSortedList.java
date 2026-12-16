package tabulky;

import abstrdoublelist.AbstrDoubleList;
import abstrdoublelist.IAbstrDoubleList;

import java.util.Iterator;

// Структура на НЕотсортированном двусвязном списке из работы A (AbstrDoubleList).
// Новый элемент всегда идёт в конец списка — порядок вставки.
//
// Сложности:
//   vloz   – O(n): проверка, что элемента ещё нет, проходит весь список; вставка в конец O(1);
//   najdi  – O(n): последовательный проход;
//   odeber – O(n): найти элемент проходом, сделать его «aktuální» и удалить (само удаление O(1),
//            в связном списке ничего не сдвигается, только перевешиваются ссылки).
public class AbstrTableUnSortedList<T extends Comparable<T>> implements ITabulka<T> {
    private final IAbstrDoubleList<T> seznam = new AbstrDoubleList<>();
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
    public T najdi(T prvek) {
        Kontrola.prvek(prvek);
        for (T p : seznam) {
            if (p.compareTo(prvek) == 0) {
                return p;
            }
        }
        return null;
    }

    @Override
    public void vloz(T prvek) {
        Kontrola.prvek(prvek);
        if (najdi(prvek) != null) {
            throw Kontrola.duplicita(prvek);
        }
        seznam.vlozPosledni(prvek);
        pocet++;
    }

    @Override
    public T odeber(T prvek) {
        Kontrola.prvek(prvek);
        if (pocet == 0) {
            return null;
        }
        // для удаления нужен «aktuální» элемент, поэтому идём не итератором,
        // а через zpristupniPrvni / zpristupniNaslednika, которые двигают aktuální
        T p = seznam.zpristupniPrvni();
        for (int i = 0; i < pocet; i++) {
            if (p.compareTo(prvek) == 0) {
                seznam.odeberAktualni();
                pocet--;
                return p;
            }
            if (i < pocet - 1) {               // у последнего элемента следующего нет
                p = seznam.zpristupniNaslednika();
            }
        }
        return null;
    }

    @Override
    public Iterator<T> iterator() {
        return seznam.iterator();
    }
}
