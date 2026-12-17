package tabulky;

import abstrdoublelist.AbstrDoubleList;
import abstrdoublelist.IAbstrDoubleList;

import java.util.Iterator;

public class AbstrTableUnSortedList<T extends Comparable<T>> implements ITabulka<T> {
    private final IAbstrDoubleList<T> seznam = new AbstrDoubleList<>();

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

        T p = seznam.zpristupniPrvni();
        for (int i = 0; i < pocet; i++) {
            if (p.compareTo(prvek) == 0) {
                seznam.odeberAktualni();
                pocet--;
                return p;
            }
            if (i < pocet - 1) {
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
