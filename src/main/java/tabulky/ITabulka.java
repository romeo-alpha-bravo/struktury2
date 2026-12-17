package tabulky;

import java.util.Iterator;

public interface ITabulka<T extends Comparable<T>> extends Iterable<T> {
    void zrus();

    boolean jePrazdny();

    int getPocet();

    T najdi(T prvek);

    void vloz(T prvek);

    T odeber(T prvek);

    @Override
    Iterator<T> iterator();
}
