package tabulky;

// Общие проверки входных данных, чтобы не повторять их в каждой реализации.
final class Kontrola {
    private Kontrola() {
    }

    static void prvek(Object prvek) {
        if (prvek == null) {
            throw new TabulkaException("Prvek nesmí být null.");
        }
    }

    static TabulkaException duplicita(Object prvek) {
        return new TabulkaException("Prvek " + prvek + " už ve struktuře je, duplicita se odmítá.");
    }
}
