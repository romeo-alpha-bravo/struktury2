package tabulky;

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
