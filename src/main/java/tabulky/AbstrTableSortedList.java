package tabulky;

import abstrdoublelist.AbstrDoubleList;
import abstrdoublelist.IAbstrDoubleList;

import java.util.Iterator;

// Таблица на ОТСОРТИРОВАННОМ (по возрастанию) двусвязном списке из работы A.
// Поиск позиции бывает двух видов (задание, часть B):
//   SEKVENCNI – идём с начала, пока элемент меньше искомого; т.к. список отсортирован,
//               можно остановиться раньше, чем в конце (на первом элементе ≥ искомого);
//   BINARNI   – делим отрезок пополам, как в массиве.
//
// Важная деталь двоичного поиска в СПИСКЕ: сравнений всего O(log n),
// но в связном списке нет доступа по индексу — до середины надо дойти по ссылкам.
// Переходов получается n/2 + n/4 + ... ≈ n, то есть O(n). Выигрываем в числе сравнений,
// но не в числе шагов по списку, поэтому разница с последовательным поиском небольшая.
//
// Сложности (n – počet):
//   najdi  – O(n) шагов в обоих режимах (сравнений: n у SEKVENCNI, log n у BINARNI);
//   vloz   – O(n): найти место + вставка перед ним O(1);
//   odeber – O(n): найти + удалить aktuální O(1).
public class AbstrTableSortedList<T extends Comparable<T>> implements ITabulka<T> {
    private final IAbstrDoubleList<T> seznam = new AbstrDoubleList<>();
    private int pocet;
    private eTypHledani typHledani;

    // Список из A не сообщает индекс aktuální, поэтому помним его сами.
    // -1 = aktuální не задан (список пуст).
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

    // Сделать aktuálním элемент с индексом cil и вернуть его.
    // Идём от того места, которое ближе: от начала, от конца или от текущего элемента.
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

    // Главный метод поиска. Возвращает индекс ПЕРВОГО элемента ≥ prvek
    // («куда бы встал этот элемент»). Если такого нет — возвращает pocet (место в конце).
    // Этим методом пользуются все три операции: najdi, vloz, odeber.
    private int najdiPozici(T prvek) {
        return typHledani == eTypHledani.BINARNI ? poziceBinarne(prvek) : poziceSekvencne(prvek);
    }

    private int poziceSekvencne(T prvek) {
        if (pocet == 0) {
            return 0;
        }
        T p = presunNa(0);
        int i = 0;
        // идём, пока элемент меньше искомого; на первом элементе ≥ искомого останавливаемся —
        // дальше идти бессмысленно, список отсортирован
        while (p.compareTo(prvek) < 0) {
            i++;
            if (i == pocet) {
                return pocet;                    // все элементы меньше → место в конце
            }
            p = seznam.zpristupniNaslednika();
            aktualniIndex = i;
        }
        return i;
    }

    private int poziceBinarne(T prvek) {
        // ищем в полуинтервале [od, doIndex): ответ всегда лежит в нём
        int od = 0;
        int doIndex = pocet;
        while (od < doIndex) {
            int stred = (od + doIndex) >>> 1;    // середина, >>> 1 = деление на 2 без переполнения
            T p = presunNa(stred);       // в списке до середины надо дойти по ссылкам
            if (p.compareTo(prvek) < 0) {
                od = stred + 1;                  // середина меньше → ответ правее
            } else {
                doIndex = stred;                 // середина ≥ prvek → ответ здесь или левее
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
            seznam.vlozPrvni(prvek);              // в пустом списке vlozPrvni делает его aktuálním
            pocet = 1;
            aktualniIndex = 0;
            return;
        }

        int i = najdiPozici(prvek);
        if (i == pocet) {
            seznam.vlozPosledni(prvek);           // больше всех элементов → в конец; aktuální не двигается
        } else {
            T p = presunNa(i);
            if (p.compareTo(prvek) == 0) {
                throw Kontrola.duplicita(prvek);
            }
            seznam.vlozPredchudce(prvek);         // встаёт ПЕРЕД первым большим элементом
            aktualniIndex++;                     // aktuální остался тем же узлом, но сдвинулся на 1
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
        seznam.odeberAktualni();                 // в AbstrDoubleList после удаления aktuální = první
        pocet--;
        aktualniIndex = pocet == 0 ? -1 : 0;
        return p;
    }

    // обход по возрастанию
    @Override
    public Iterator<T> iterator() {
        return seznam.iterator();
    }
}
