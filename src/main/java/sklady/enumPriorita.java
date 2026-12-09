package sklady;

public enum enumPriorita {
    CENA("cena za kus"),
    MNOZSTVI("množství");

    private final String nazev;

    enumPriorita(String nazev) {
        this.nazev = nazev;
    }

    public String getNazev() {
        return nazev;
    }
}
