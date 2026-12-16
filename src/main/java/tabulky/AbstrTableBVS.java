package tabulky;

import abstrtable.AbstrTable;
import abstrtable.AbstrTableException;
import abstrtable.eTypProhl;

import java.util.Iterator;

// Структура на binárním vyhledávacím stromu из работы B.
// Новый код не пишем: это «обёртка» (адаптер), которая передаёт вызовы в AbstrTable.
// Нужна только для того, чтобы BVS имел тот же интерфейс ITabulka, что и остальные три,
// и замеры могли работать со всеми одинаково.
// AbstrTable из работы B хранит пары (key, value), поэтому элемент кладём в обе роли сразу:
// vloz(prvek) → strom.vloz(prvek, prvek). Снаружи этого не видно.
//
// Сложности (h – высота дерева):
//   vloz, najdi, odeber – O(h). При случайных числах h ≈ log n (дерево почти сбалансировано),
//   при вставке уже отсортированных чисел дерево вырождается в цепочку и h = n.
public class AbstrTableBVS<T extends Comparable<T>> implements ITabulka<T> {
    private final AbstrTable<T, T> strom = new AbstrTable<>();

    @Override
    public void zrus() {
        strom.zrus();
    }

    @Override
    public boolean jePrazdny() {
        return strom.jePrazdny();
    }

    @Override
    public int getPocet() {
        return strom.getPocet();
    }

    @Override
    public T najdi(T prvek) {
        Kontrola.prvek(prvek);
        return strom.najdi(prvek);
    }

    @Override
    public void vloz(T prvek) {
        Kontrola.prvek(prvek);
        try {
            strom.vloz(prvek, prvek);
        } catch (AbstrTableException e) {
            // AbstrTable бросает своё исключение при дубликате — переводим в общее для всех структур
            throw new TabulkaException(e.getMessage());
        }
    }

    @Override
    public T odeber(T prvek) {
        Kontrola.prvek(prvek);
        return strom.odeber(prvek);           // AbstrTable сама вернёт null, если элемента нет
    }

    // высота дерева — пригодится в анализе (сбалансировано ли дерево)
    public int getVyska() {
        return strom.getVyska();
    }

    // обход in-order = по возрастанию
    @Override
    public Iterator<T> iterator() {
        return strom.vytvorIterator(eTypProhl.HLOUBKA);
    }
}
