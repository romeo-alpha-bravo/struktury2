package tabulky;

import java.util.Iterator;
import java.util.NoSuchElementException;

public class AbstrTableArray<T extends Comparable<T>> implements ITabulka<T> {
    private static final int POCATECNI_KAPACITA = 10;

    private T[] pole;
    private int pocet;

    public AbstrTableArray() {
        pole = novePole(POCATECNI_KAPACITA);
    }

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
        pole[pocet] = prvek;
        pocet++;
    }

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
        pole[i] = pole[pocet - 1];
        pole[pocet - 1] = null;
        pocet--;
        return odebrany;
    }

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
