package tabulky;

import abstrdoublelist.AbstrDoubleList;
import abstrdoublelist.IAbstrDoubleList;

import java.util.Iterator;

public class AbstrTableSortedList<T extends Comparable<T>> implements ITabulka<T> {
    private final IAbstrDoubleList<T> seznam = new AbstrDoubleList<>();
    private int pocet;
    private eTypHledani typHledani;

    private int aktualniIndex = -1;

    public AbstrTableSortedList() {
        this(eTypHledani.SEKVENCNI);
    }

    public AbstrTableSortedList(eTypHledani typHledani) {
        setTypHledani(typHledani);
    }

    public void setTypHledani(eTypHledani typHledani) {
        if (typHledani == null) {
            throw new TabulkaException("Typ hledání nesmí být null.");
        }
        this.typHledani = typHledani;
    }

    public eTypHledani getTypHledani() {
        return typHledani;
    }

    @Override
    public void zrus() {
        seznam.zrus();
        pocet = 0;
        aktualniIndex = -1;
    }

    @Override
    public boolean jePrazdny() {
        return pocet == 0;
    }

    @Override
    public int getPocet() {
        return pocet;
    }

    private T presunNa(int cil) {
        int odZacatku = cil;
        int odKonce = pocet - 1 - cil;
        int odAktualniho = aktualniIndex < 0 ? Integer.MAX_VALUE : Math.abs(cil - aktualniIndex);

        T p;
        if (odAktualniho <= odZacatku && odAktualniho <= odKonce) {
            p = seznam.zpristupniAktualni();
        } else if (odZacatku <= odKonce) {
            p = seznam.zpristupniPrvni();
            aktualniIndex = 0;
        } else {
            p = seznam.zpristupniPosledni();
            aktualniIndex = pocet - 1;
        }
        while (aktualniIndex < cil) {
            p = seznam.zpristupniNaslednika();
            aktualniIndex++;
        }
        while (aktualniIndex > cil) {
            p = seznam.zpristupniPredchudce();
            aktualniIndex--;
        }
        return p;
    }

    private int najdiPozici(T prvek) {
        return typHledani == eTypHledani.BINARNI ? poziceBinarne(prvek) : poziceSekvencne(prvek);
    }

    private int poziceSekvencne(T prvek) {
        if (pocet == 0) {
            return 0;
        }
        T p = presunNa(0);
        int i = 0;

        while (p.compareTo(prvek) < 0) {
            i++;
            if (i == pocet) {
                return pocet;
            }
            p = seznam.zpristupniNaslednika();
            aktualniIndex = i;
        }
        return i;
    }

    private int poziceBinarne(T prvek) {
        int od = 0;
        int doIndex = pocet;
        while (od < doIndex) {
            int stred = (od + doIndex) >>> 1;
            T p = presunNa(stred);
            if (p.compareTo(prvek) < 0) {
                od = stred + 1;
            } else {
                doIndex = stred;
            }
        }
        return od;
    }

    @Override
    public T najdi(T prvek) {
        Kontrola.prvek(prvek);
        int i = najdiPozici(prvek);
        if (i < pocet) {
            T p = presunNa(i);
            if (p.compareTo(prvek) == 0) {
                return p;
            }
        }
        return null;
    }

    @Override
    public void vloz(T prvek) {
        Kontrola.prvek(prvek);

        if (pocet == 0) {
            seznam.vlozPrvni(prvek);
            pocet = 1;
            aktualniIndex = 0;
            return;
        }

        int i = najdiPozici(prvek);
        if (i == pocet) {
            seznam.vlozPosledni(prvek);
        } else {
            T p = presunNa(i);
            if (p.compareTo(prvek) == 0) {
                throw Kontrola.duplicita(prvek);
            }
            seznam.vlozPredchudce(prvek);
            aktualniIndex++;
        }
        pocet++;
    }

    @Override
    public T odeber(T prvek) {
        Kontrola.prvek(prvek);
        int i = najdiPozici(prvek);
        if (i >= pocet) {
            return null;
        }
        T p = presunNa(i);
        if (p.compareTo(prvek) != 0) {
            return null;
        }
        seznam.odeberAktualni();
        pocet--;
        aktualniIndex = pocet == 0 ? -1 : 0;
        return p;
    }

    @Override
    public Iterator<T> iterator() {
        return seznam.iterator();
    }
}
