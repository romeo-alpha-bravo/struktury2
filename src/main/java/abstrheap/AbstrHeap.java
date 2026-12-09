package abstrheap;

import abstrlifofifo.AbstrLIFO;
import abstrtable.eTypProhl;

import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class AbstrHeap<T> implements IAbstrHeap<T> {
    // Куча ничего не знает о Produkt: T — любой тип, порядок задаёт Comparator<T>.
    // Критерий (CENA / MNOZSTVI) и правило ничьей по ID живут в AgendaSklady.


//    vybuduj(produkty)          reorganizuj(typ)
//            \                        /
//            \                      /
//            └──→  prebuduj()  ←──┘
//                      │
//                      │
//            вызывает много раз
//                    ▼
//                  sink(i)
//                 /      \
//                /        \
//    vyssiPriorita(a,b)   prohod(i,j)

    // изначально критерий задаётся через конструктор, потом меняется в reorganizuj
    private Comparator<T> komparator;

    // for dyn array implementation
    private T[] pole;
    private int pocet;

    // счётчик изменений: итератор по нему замечает, что куча поменялась во время обхода
    private int zmeny;

    public AbstrHeap(Comparator<T> komparator) {
        if (komparator == null) {
            throw new AbstrHeapException("Komparátor nesmí být null.");
        }
        this.komparator = komparator;
    }

    // true, если a должен стоять в куче выше, чем b
    // compare(a, b) > 0 значит «a старше b»; ничья по ID уже решена внутри компаратора
    private boolean vyssiPriorita(T a, T b) {
        return komparator.compare(a, b) > 0;
    }

//
//    Tочка входа «вот товары, сделай из них кучу».
//    Сам ничего не сортирует: берёт массив как свой,
//    запоминает, сколько в нём товаров, и поручает расстановку prebuduj.
    @Override
    public void vybuduj(T[] prvky) {
        if (prvky == null) {
            throw new AbstrHeapException("Pole prvků nesmí být null.");
        }
        for (T prvek : prvky) {
            if (prvek == null) {
                throw new AbstrHeapException("Pole prvků nesmí obsahovat null.");
            }
        }
        pole = prvky;
        pocet = prvky.length;
        zmeny++;

        prebuduj();
    }

//    теперь сравнивай по другому признаку».
//    Меняет компаратор (цена или количество) и снова поручает расстановку prebuduj,
//    потому что старый порядок под новое правило уже не годится.
    @Override
    public void reorganizuj(Comparator<T> novyKomparator) {
        if (novyKomparator == null) {
            throw new AbstrHeapException("Komparátor nesmí být null.");
        }
        komparator = novyKomparator;
        zmeny++;
        prebuduj();
    }

    // превращает произвольный массив в кучу. Идёт от последнего узла,
    // у которого есть дети, к корню и каждый узел «опускает» через sink.
    // Когда доходит до корня, весь массив удовлетворяет правилу «родитель ≥ детей».
    private void prebuduj() {
        for (int i = pocet / 2 - 1; i >= 0; i--) {
            sink(i);
        }
    }

//    «опусти элемент с индекса i на своё место». Смотрит на элемент и его двух детей.
//    Если кто-то из детей старше, меняет его с самым старшим и продолжает уже с нового места.
//    Останавливается, когда дети младше или детей нет.
//    Это рабочая лошадка кучи: кроме prebuduj, она потом понадобится в odeberMax и aktualizujPrioritu.
    private void sink(int i) {
        while (2 * i + 1 < pocet) {
            int levy = 2 * i + 1;
            int pravy = 2 * i + 2;
            int nejvyssi = i;
            if (vyssiPriorita(pole[levy], pole[nejvyssi])) nejvyssi = levy;
            if (pravy < pocet && vyssiPriorita(pole[pravy], pole[nejvyssi])) nejvyssi = pravy;
            if (nejvyssi == i) break;
            prohod(nejvyssi, i);

            i = nejvyssi;
        }
    }


    private void prohod(int i, int j) {
        T tmp = pole[i];
        pole[i] = pole[j];
        pole[j] = tmp;
    }

    @Override
    public void zrus() {
        pole = null;
        pocet = 0;
        zmeny++;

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
    public void vloz(T prvek) {
        if (prvek == null) {
            throw new AbstrHeapException("You can not insert null element!");
        }
        if (pole == null || pocet == pole.length) {
            zvetsi();
        }
        pole[pocet] = prvek;
        pocet++;
        zmeny++;
        swim(pocet - 1);
    }

    // массив не растёт сам: создаём новый вдвое больше и переносим ссылки
    // new T[...] в Java написать нельзя, поэтому Object[] с приведением к T[]
    @SuppressWarnings("unchecked")
    private void zvetsi() {
        if (pole == null) {
            pole = (T[]) new Object[10];
            return;
        }
        T[] nove = (T[]) new Object[Math.max(1, 2 * pole.length)];

        for (int i = 0; i < pocet; i++) {
            nove[i] = pole[i];
        }
        pole = nove;
    }

    // «подними элемент с индекса i»: пока он старше родителя (i-1)/2 — меняем местами
    // i > 0, потому что у корня (индекс 0) родителя нет
    private void swim(int i) {
        while (i > 0 && vyssiPriorita(pole[i], pole[(i - 1) / 2])) {
            prohod(i, (i - 1) / 2);
            i = (i - 1) / 2;
        }
    }

//    Если куча пуста, бросить исключение.
//    Запомнить корень pole[0] — его вернёшь.
//    Поставить на место корня последний элемент: pole[0] = pole[pocet - 1].
//    Обнулить освободившуюся ячейку (pole[pocet - 1] = null) и сделать pocet--.
//    Если куча не стала пустой, вызвать sink(0).
//    Вернуть запомненный корень.


    @Override
    public T odeberMax() {
        if (jePrazdny()) {
            throw new AbstrHeapException("Can not get max elem. The heap is empty!");
        }
        T max = pole[0];

        prohod(0, pocet - 1);

        pole[pocet - 1] = null;
        pocet--;
        zmeny++;

        if (!jePrazdny()) {
            sink(0);
        }

        return max;
    }

    @Override
    public T zpristupniMax() {
        if (jePrazdny()) {
            throw new AbstrHeapException("Heap is empty!");
        }
        return pole[0];
    }

    // k-й по приоритету (k = 1 — максимум). pole[k-1] не годится: куча не отсортирована.
    // Делаем копию кучи (копируются только ссылки, не объекты), k-1 раз odeberMax на копии,
    // и тогда в корне копии лежит ответ. Оригинал не меняется. O(n + k log n).
    @Override
    @SuppressWarnings("unchecked")
    public T select(int k) {
        if (k < 1 || k > pocet) {
            return null;
        }
        AbstrHeap<T> kopie = new AbstrHeap<>(komparator);
        kopie.pole = (T[]) new Object[pocet];
        for (int i = 0; i < pocet; i++) {
            kopie.pole[i] = pole[i];
        }
        kopie.pocet = pocet;

        for (int i = 1; i < k; i++) {
            kopie.odeberMax();
        }
        return kopie.zpristupniMax();
    }

    // сколько элементов стоят перед prvek в порядке приоритета (0 … n-1), -1 если его нет.
    // Один проход по массиву: считаем всех, кто старше. Сортировать не нужно. O(n).
    @Override
    public int rank(T prvek) {
        if (najdiIndex(prvek) < 0) {
            return -1;
        }
        int starsich = 0;
        for (int i = 0; i < pocet; i++) {
            if (vyssiPriorita(pole[i], prvek)) {
                starsich++;
            }
        }
        return starsich;
    }

    // данные элемента уже поменяли снаружи (цена/количество), куча только чинит порядок:
    // стал старше родителя — поднимаем (swim), иначе пробуем опустить (sink). O(n) поиск + O(log n)
    @Override
    public void aktualizujPrioritu(T prvek) {
        int i = najdiIndex(prvek);
        if (i < 0) {
            return;
        }
        zmeny++;
        obnovNaIndexu(i);
    }

    // удалить произвольный элемент (нужно агенде, когда товар удаляют со склада):
    // на его место ставим последний, pocet--, потом поднимаем или опускаем
    @Override
    public T odeber(T prvek) {
        int i = najdiIndex(prvek);
        if (i < 0) {
            return null;
        }
        T odebrany = pole[i];
        prohod(i, pocet - 1);
        pole[pocet - 1] = null;
        pocet--;
        zmeny++;
        if (i < pocet) {
            obnovNaIndexu(i);
        }
        return odebrany;
    }

    private void obnovNaIndexu(int i) {
        if (i > 0 && vyssiPriorita(pole[i], pole[(i - 1) / 2])) {
            swim(i);
        } else {
            sink(i);
        }
    }

    // поиск по ссылке (==), без карты ID → индекс; задание это разрешает: «bez ní je hledání O(n)»
    private int najdiIndex(T prvek) {
        if (prvek == null) {
            return -1;
        }
        for (int i = 0; i < pocet; i++) {
            if (pole[i] == prvek) {
                return i;
            }
        }
        return -1;
    }

    // SIRKA — массив уже лежит по уровням слева направо, поэтому просто индексы 0, 1, 2, …
    // HLOUBKA — pre-order (корень, левое, правое) через стек AbstrLIFO с индексами;
    // это НЕ in-order из работы B: в куче in-order ничего полезного не даёт
    @Override
    public Iterator<T> vytvorIterator(eTypProhl typ) {
        if (typ == null) {
            throw new AbstrHeapException("Typ prohlídky nesmí být null.");
        }
        return typ == eTypProhl.SIRKA ? new DoSirky() : new DoHloubky();
    }

    private class DoSirky implements Iterator<T> {
        private final int zmenyPriVzniku = zmeny;
        private int index = 0;

        @Override
        public boolean hasNext() {
            kontrolaZmen(zmenyPriVzniku);
            return index < pocet;
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException("Průchod haldou skončil.");
            }
            return pole[index++];
        }
    }

    private class DoHloubky implements Iterator<T> {
        private final int zmenyPriVzniku = zmeny;
        private final AbstrLIFO<Integer> zasobnik = new AbstrLIFO<>();

        DoHloubky() {
            if (pocet > 0) {
                zasobnik.vloz(0);
            }
        }

        @Override
        public boolean hasNext() {
            kontrolaZmen(zmenyPriVzniku);
            return !zasobnik.jePrazdny();
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException("Průchod haldou skončil.");
            }
            int i = zasobnik.odeber();
            // правого кладём первым, чтобы левый вышел из стека раньше
            if (2 * i + 2 < pocet) zasobnik.vloz(2 * i + 2);
            if (2 * i + 1 < pocet) zasobnik.vloz(2 * i + 1);
            return pole[i];
        }
    }

    private void kontrolaZmen(int zmenyPriVzniku) {
        if (zmenyPriVzniku != zmeny) {
            throw new ConcurrentModificationException("Halda se během průchodu změnila.");
        }
    }
}
