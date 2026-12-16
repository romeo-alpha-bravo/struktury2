package tabulky;

// Неконтролируемое исключение для всех таблиц (как AbstrTableException в работе B).
public class TabulkaException extends RuntimeException {
    public TabulkaException(String zprava) {
        super(zprava);
    }
}
