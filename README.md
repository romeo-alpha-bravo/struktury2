# Sklady – semestrální práce A, B a C (Datové struktury)

Správa produktů v pěti skladech. Každý sklad je abstraktní obousměrný necyklický lineární seznam
(`abstrdoublelist.AbstrDoubleList`), sklady jsou uloženy v poli (`sklady.Sklady`).
Semestrální práce B přidává vyhledávání podle ID v binárním vyhledávacím stromu
(`abstrtable.AbstrTable<String, Produkt>`), který ukládá odkazy na tytéž objekty `Produkt`.
Semestrální práce C přidává prioritní frontu: generickou binární max-haldu
(`abstrheap.AbstrHeap<T>`) nad dynamickým polem, opět jen s odkazy na tytéž objekty.

## Spuštění

- **NetBeans / IntelliJ:** otevřít složku projektu s `pom.xml` (Maven), spustit `gui.Main`.
- **Maven:** `mvn javafx:run`

Potřeba je JDK 25 (stejné jako v `pom.xml`), JavaFX stáhne Maven sám.

Testy logiky (bez JUnit), spouštějí se jako obyčejné `main`:
- `src/test/java/TestySklady.java` – semestrální práce A (seznam, sklady)
- `src/test/java/TestyAgenda.java` – semestrální práce B (LIFO/FIFO, BVS, AgendaSklady)
- `src/test/java/TestyHalda.java` – semestrální práce C (halda, AgendaSklady s haldou)

Pracovní adresář musí být kořen projektu, aby se našel `sklady.csv`.

## Struktura

```
src/main/java/abstrdoublelist/  IAbstrDoubleList, AbstrDoubleList, AbstrDoubleListException   (A)
src/main/java/abstrlifofifo/    IAbstrLifoFifo, AbstrLIFO, AbstrFIFO, AbstrLifoFifoException    (B)
src/main/java/abstrtable/       IAbstrTable, AbstrTable (BVS), eTypProhl, AbstrTableException  (B)
src/main/java/abstrheap/        IAbstrHeap, AbstrHeap (max-halda), AbstrHeapException          (C)
src/main/java/sklady/           Sklady, Produkt, enumSklad, enumPozice, enumPriorita (C),
                                GeneratorProduktu, AgendaSklady (B, C)
src/main/java/gui/              ProgSklady (JavaFX okno), Main (spouštěč)
src/main/resources/gui/         styl.css
src/test/java/                  TestySklady, TestyAgenda, TestyHalda
sklady.csv                      vstupní data ze zadání
```

## Semestrální práce B – jak je to udělané

- **Bez rekurze.** Hledání, vkládání i odebírání v BVS jdou cyklem po odkazech `left` / `right` /
  `parent`. Průchod do hloubky (in-order) používá zásobník `AbstrLIFO`, průchod do šířky frontu
  `AbstrFIFO`; obě struktury jsou postavené nad `AbstrDoubleList` z práce A.
- **Odebrání uzlu se dvěma syny:** nahradí ho nejpravější prvek levého podstromu (in-order předchůdce),
  ten pak má nejvýš levého syna, který zaujme jeho místo.
- **`najdiVRozsahu(od, do)`** – in-order průchod zásobníkem, který vynechává podstromy mimo interval,
  složitost O(h + k), u vyváženého stromu O(log n + k). Obě meze se započítávají, výsledek je
  vzestupně podle ID, nic nenalezeno = prázdné pole.
- **`vybuduj()`** – in-order průchodem seřadí uzly do pole a strom postaví znovu: kořenem úseku je
  jeho prostřední prvek. Úseky se zpracovávají z fronty (ne rekurzí), složitost O(n).
  Strom se vyvažuje jen touto metodou.
- **`AgendaSklady`** drží seznamy a BVS v souladu: vložení / import / generování nastaví
  `produkt.sklad` a vloží do seznamu i BVS (duplicitní ID se odmítá napříč sklady),
  odebrání odstraní z obou struktur, přesun mění jen `produkt.sklad` a seznamy.

## Semestrální práce C – jak je to udělané

- **Generická halda `AbstrHeap<T>`.** Halda nezná `Produkt` ani `enumPriorita`; pořadí určuje
  `Comparator<T>` předaný v konstruktoru a v `reorganizuj(Comparator<T>)`. Komparátory pro CENA
  a MNOZSTVI (včetně pravidla „při shodě má přednost menší ID“) jsou v `AgendaSklady`.
  `compare(a, b) > 0` znamená, že `a` má vyšší prioritu.
- **Pole s indexy od 0:** kořen `0`, synové `2i+1` a `2i+2`, otec `(i−1)/2`. Při zaplnění se
  kapacita zdvojnásobí (začíná na 10), vložení je amortizovaně O(1) + O(log n) na probublání.
- **`vybuduj(T[])`** – bez kopírování: halda se staví přímo v předaném poli Floydovým algoritmem
  (`sink` od `pocet/2 − 1` po `0`), O(n). **`reorganizuj`** vymění komparátor a provede totéž.
- **`vloz`** = vložení na konec + `swim`, **`odeberMax`** = kořen ↔ poslední, `pocet−−`, `sink(0)`.
- **`select(k)`** – kopie haldy (jen odkazy), na ní `k−1`× `odeberMax`, výsledkem je kořen kopie;
  originál se nemění, O(n + k log n). Mimo `1..n` vrací `null`.
- **`rank(prvek)`** – jeden průchod polem, počítá prvky s vyšší prioritou, O(n); prvek mimo haldu `−1`.
- **`aktualizujPrioritu(prvek)` a `odeber(prvek)`** – prvek se najde lineárně (porovnáním odkazů,
  bez mapy ID → index, O(n)), pak se halda opraví `swim` nebo `sink`, O(log n).
- **Iterátory:** do šířky = pořadí v poli, do hloubky = pre-order (kořen, levý, pravý) zásobníkem
  `AbstrLIFO` s indexy.
- **`AgendaSklady`** drží sklady, BVS a haldu v souladu: vložení / import / generování vloží
  i do haldy, každé odebrání (podle pozice, podle ID, zrušení skladu, `odeberMaxProdukt`) maže
  ze všech tří struktur, přesun mezi sklady haldu nemění. Cena a množství se mění jen přes
  `zmenCenu` / `zmenMnozstvi` (settery v `Produkt` jsou viditelné jen v balíčku `sklady`);
  `aktualizujPrioritu` se volá, jen když se změnil údaj aktuálního kritéria.

## Ovládání

- **Horní lišta:** výběr skladu (Všechny / Sklad 1–5) s počtem produktů, rychlé hledání podle ID, import.
- **Tabulka:** produkty vybraného skladu v pořadí seznamu, **žlutý řádek = aktuální prvek**,
  sloupec # = pořadí. Nad tabulkou filtr „množství menší než“. Výsledek hledání v rozsahu nebo
  průchodu BVS se zobrazí v téže tabulce (tlačítko „Zpět na sklad“).
- **Záložka Produkt:** pohyb v seznamu (zpřístupnění), formulář pro nový produkt, volba pozice,
  Vložit / Odebrat.
- **Záložka Hledání:** najít produkt podle ID (karta s údaji včetně skladu), ukázat ve skladu,
  odebrat podle ID, produkty v rozsahu ID.
- **Záložka BVS:** počet uzlů a výška stromu, průchod do hloubky / do šířky, vybudování vyváženého stromu.
- **Záložka Halda:** volba kritéria CENA / MNOZSTVI (přepnutí haldu reorganizuje), vybudování
  haldy ze všech produktů, zrušení fronty, zobrazení a odebrání maxima, `select(k)`, `rank(id)`
  (karta produktu s ID, názvem, kategorií, cenou, množstvím a skladem), změna ceny / množství,
  průchod haldou do šířky / do hloubky do tabulky.
- **Záložka Přesun:** přesun aktuálního produktu z jednoho skladu na konec jiného.
- **Záložka Generátor:** náhodné produkty Apple do vybraného skladu nebo náhodně do všech.
- **Záložka Sklad:** průměrná cena, uložení výpisu a logu do souboru, zrušení skladu.
- **Menu Soubor:** import CSV (Ctrl/Cmd+O), uložení výpisu (Ctrl/Cmd+S), uložení logu.

Vstup: klávesnice, soubor, generátor. Výstup: obrazovka (tabulka, karta produktu, log),
soubor (výpis právě zobrazené tabulky do CSV, log do TXT).

## Formát souboru

`sklad;id;nazev;kategorie;cena;mnozstvi` – hlavička a vadné řádky se přeskočí, cena může mít
desetinnou čárku i tečku, soubor může být v UTF-8 i Windows-1250. Řádky s ID, které už existuje,
se přeskočí. Uložený výpis má stejný formát, takže jde znovu importovat.

## Semestrální práce D – porovnání 4 datových struktur

Balíček `tabulky`: společné rozhraní `ITabulka<T>` (`vloz`, `najdi`, `odeber`) a čtyři implementace
`AbstrTableArray` (neseřazené dynamické pole), `AbstrTableUnSortedList` a `AbstrTableSortedList`
(nad `AbstrDoubleList` z práce A; seřazený seznam umí hledání `SEKVENCNI` i `BINARNI`)
a `AbstrTableBVS` (adaptér nad `AbstrTable` z práce B). Ukládají se celá čísla.

- Měření: `java -cp target/classes tabulky.MereniTabulek` – 1000 náhodných čísel ve stejném pořadí
  do všech struktur, 1000× Vlož / Najdi / Odeber, medián ze 101 běhů po zahřátí JIT; tabulka do
  konzole a `vysledky_mereni.csv`.
- Testy správnosti: `src/test/java/TestyTabulek.java` (porovnání s `TreeSet`).
- Grafy a analýza: `analyza/` (`grafy.py`, `ANALYZA_D.md`, `vystup_konzole.txt`, PNG grafy).
