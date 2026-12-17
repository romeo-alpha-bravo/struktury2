package tabulky;

import abstrtable.AbstrTable;
import abstrtable.AbstrTableException;
import abstrtable.eTypProhl;

import java.util.Iterator;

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
            throw new TabulkaException(e.getMessage());
        }
    }

    @Override
    public T odeber(T prvek) {
        Kontrola.prvek(prvek);
        return strom.odeber(prvek);
    }

    public int getVyska() {
        return strom.getVyska();
    }

    @Override
    public Iterator<T> iterator() {
        return strom.vytvorIterator(eTypProhl.HLOUBKA);
    }
}
