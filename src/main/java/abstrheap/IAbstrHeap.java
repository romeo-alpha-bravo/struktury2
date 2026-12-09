package abstrheap;

import abstrtable.eTypProhl;

import java.util.Comparator;
import java.util.Iterator;

public interface IAbstrHeap<T> {
    void vybuduj(T[] prvky);

    void reorganizuj(Comparator<T> komparator);

    void zrus();

    boolean jePrazdny();

    void vloz(T prvek);

    T odeberMax();

    T zpristupniMax();

    T select(int k);

    void aktualizujPrioritu(T prvek);

    int rank(T prvek);

    T odeber(T prvek);

    int getPocet();

    Iterator<T> vytvorIterator(eTypProhl typ);
}
