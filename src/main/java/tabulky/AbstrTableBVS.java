package tabulky;

import abstrtable.AbstrTable;
import abstrtable.AbstrTableException;
import abstrtable.eTypProhl;

import java.util.Iterator;

// Таблица на binárním vyhledávacím stromu из работы B.
// Новый код не пишем: это «обёртка» (адаптер), которая передаёт вызовы в AbstrTable.
// Нужна только для того, чтобы BVS имел тот же интерфейс ITabulka, что и остальные три,
// и замеры могли работать со всеми одинаково.
//
// Сложности (h – высота дерева):
//   vloz, najdi, odeber – O(h). При случайных ключах h ≈ log n (дерево почти сбалансировано),
//   при вставке уже отсортированных ключей дерево вырождается в цепочку и h = n.
public class AbstrTableBVS<K extends Comparable<K>, V> implements ITabulka<K, V> {
    private final AbstrTable<K, V> strom = new AbstrTable<>();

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
    public V najdi(K klic) {
        Kontrola.klic(klic);
        return strom.najdi(klic);
    }

    @Override
    public void vloz(K klic, V hodnota) {
        Kontrola.klic(klic);
        Kontrola.hodnota(hodnota);
        try {
            strom.vloz(klic, hodnota);
        } catch (AbstrTableException e) {
            // AbstrTable бросает своё исключение при дубликате — переводим в общее для всех таблиц
            throw new TabulkaException(e.getMessage());
        }
    }

    @Override
    public V odeber(K klic) {
        Kontrola.klic(klic);
        return strom.odeber(klic);           // AbstrTable сама вернёт null, если ключа нет
    }

    // высота дерева — пригодится в анализе (сбалансировано ли дерево)
    public int getVyska() {
        return strom.getVyska();
    }

    // обход in-order = по возрастанию ключа
    @Override
    public Iterator<V> iterator() {
        return strom.vytvorIterator(eTypProhl.HLOUBKA);
    }
}
