package tabulky;

import java.util.Iterator;

// Общий интерфейс для всех четырёх структур работы D.
// Структура хранит просто элементы (в замерах — целые числа), каждый элемент максимум один раз.
// Все четыре реализации (массив, неотсортированный список, отсортированный список, BVS)
// умеют одно и то же, поэтому замеры в MereniTabulek работают с любой из них одинаково.
public interface ITabulka<T extends Comparable<T>> extends Iterable<T> {
    // удалить всё содержимое
    void zrus();

    boolean jePrazdny();

    // сколько элементов сейчас в структуре
    int getPocet();

    // найти элемент; вернёт найденный элемент или null, если его нет
    T najdi(T prvek);

    // вставить элемент; если такой уже есть → TabulkaException
    void vloz(T prvek);

    // удалить элемент и вернуть его, null — если его нет
    T odeber(T prvek);

    // обход всех элементов (порядок зависит от реализации)
    @Override
    Iterator<T> iterator();
}
