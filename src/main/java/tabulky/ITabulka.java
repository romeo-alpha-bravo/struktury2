package tabulky;

import java.util.Iterator;

// Общий интерфейс ADS Tabulka для работы D.
// Все четыре реализации (массив, неотсортированный список, отсортированный список, BVS)
// умеют одно и то же, поэтому замеры в MereniTabulek работают с любой из них одинаково.
// IAbstrTable из работы B сюда не подходит: в нём есть методы, которые имеют смысл
// только для дерева (getVyska, vybuduj, najdiVRozsahu).
public interface ITabulka<K extends Comparable<K>, V> extends Iterable<V> {
    // удалить всё содержимое
    void zrus();

    boolean jePrazdny();

    // сколько пар ключ–значение сейчас в таблице
    int getPocet();

    // значение по ключу, null — если ключа нет
    V najdi(K klic);

    // вставить пару; ключ в таблице уникален, дубликат → TabulkaException
    void vloz(K klic, V hodnota);

    // удалить пару и вернуть её значение, null — если ключа нет
    V odeber(K klic);

    // обход всех значений (порядок зависит от реализации)
    @Override
    Iterator<V> iterator();
}
