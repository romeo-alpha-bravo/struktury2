package tabulky;

// Пара «ключ – значение». Массив и списки хранят именно такие пары,
// потому что одной ячейке нужно помнить и ключ (для поиска), и значение (для ответа).
// Видимость пакетная: снаружи пакета tabulky этот класс не нужен.
final class Par<K, V> {
    final K klic;
    final V hodnota;

    Par(K klic, V hodnota) {
        this.klic = klic;
        this.hodnota = hodnota;
    }
}
