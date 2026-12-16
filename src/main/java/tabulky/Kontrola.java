package tabulky;

// Общие проверки входных данных, чтобы не повторять их в каждой реализации.
final class Kontrola {
    private Kontrola() {
    }

    static void klic(Object klic) {
        if (klic == null) {
            throw new TabulkaException("Klíč nesmí být null.");
        }
    }

    static void hodnota(Object hodnota) {
        // null зарезервирован как ответ «не найдено», поэтому хранить его нельзя
        if (hodnota == null) {
            throw new TabulkaException("Hodnota nesmí být null (null znamená \"nenalezeno\").");
        }
    }

    static TabulkaException duplicita(Object klic) {
        return new TabulkaException("Klíč " + klic + " už v tabulce je, duplicita se odmítá.");
    }
}
