# Semestrální práce D – analýza časové výkonnosti ADS Tabulka

Výstup programu `tabulky.MereniTabulek` je v souboru [`vystup_konzole.txt`](vystup_konzole.txt),
naměřená data v [`../vysledky_mereni.csv`](../vysledky_mereni.csv), grafy vytváří skript
[`grafy.py`](grafy.py). Čísla níže pocházejí z jednoho běhu na dvoujádrovém počítači. Na jiném
počítači budou absolutní hodnoty jiné, ale pořadí implementací a jejich poměry by měly zůstat stejné.

## 1. Co se měřilo

| implementace | uložení | `najdi` | `vloz` | `odeber` |
|---|---|---|---|---|
| `AbstrTableArray` | dynamické pole, **neseřazené** (pořadí vložení) | sekvenčně, O(n) | kontrola duplicity O(n) + na konec O(1)* | najít O(n) + poslední prvek na uvolněné místo O(1) |
| `AbstrTableUnSortedList` | `AbstrDoubleList` z práce A, neseřazený | sekvenčně, O(n) | kontrola duplicity O(n) + na konec O(1) | najít O(n) + `odeberAktualni` O(1) |
| `AbstrTableSortedList` | `AbstrDoubleList`, **seřazený** podle klíče | sekvenčně **nebo** binárně, O(n) kroků | najít místo O(n) + `vlozPredchudce` O(1) | najít O(n) + `odeberAktualni` O(1) |
| `AbstrTableBVS` | `AbstrTable` z práce B | O(h) | O(h) | O(h) |

\* amortizovaně – pole se při zaplnění zdvojnásobí. *h* = výška stromu.

**Postup měření** (podle zadání a tabule ze cvičení):

- 1000 různých náhodných celých klíčů, generátor s pevným seedem 2026, takže každý běh pracuje se stejnými čísly;
- do **všech** struktur se klíče vkládají **ve stejném pořadí**;
- měří se doba 1000× `vloz`, pak 1000× `najdi`, pak 1000× `odeber` (`System.nanoTime()`). Pro hledání a odebírání se klíče zamíchají (také pevným seedem), aby se nehledalo v pořadí vložení;
- Java nejdřív kód interpretuje a teprve pak ho JIT přeloží, první běhy jsou proto pomalejší. Proto je 20 běhů „na zahřátí“ a nepočítají se. Pak následuje 101 měřených běhů a uvádí se **medián**, který je odolný vůči odlehlým hodnotám (garbage collector, jiný proces na počítači);
- každý běh pracuje s novou prázdnou tabulkou. Po odebrání všech klíčů program kontroluje, že je tabulka prázdná.

## 2. Výsledky – 1000 operací, náhodné pořadí klíčů

| implementace | Vlož [µs] | Najdi [µs] | Odeber [µs] |
|---|---:|---:|---:|
| AbstrTableArray | 692 | 1 018 | 616 |
| AbstrTableUnSortedList | 1 352 | 1 602 | 1 216 |
| AbstrTableSortedList – sekvenční | 531 | 1 309 | 630 |
| AbstrTableSortedList – binární | 1 002 | 1 751 | 1 284 |
| **AbstrTableBVS** | **76** | **77** | **79** |

![Vlož](graf_vloz.png)
![Odeber](graf_odeber.png)
![Najdi](graf_najdi.png)

## 3. Rozbor

### BVS je nejrychlejší ve všech třech operacích, přibližně 7–23×

Strom potřebuje na jednu operaci jen tolik porovnání, kolik je jeho výška. Při náhodném pořadí
klíčů má strom s 1000 prvky výšku **22** (nejmenší možná je 10), takže každá operace projde nejvýš
22 uzlů. Ostatní struktury mají na jednu operaci O(n) kroků, tedy v průměru stovky.

### Pole je rychlejší než seznam, přestože mají stejnou složitost O(n)

`AbstrTableArray` a `AbstrTableUnSortedList` dělají totéž: sekvenčně procházejí neseřazená data.
Pole je přesto přibližně 1,5–2× rychlejší, protože odkazy leží v paměti za sebou a procesor je čte
z cache. V seznamu je každý uzel samostatný objekt někde v paměti a pro každý krok se musí sledovat
odkaz `next`. Složitost O(n) říká, jak čas roste, ne jak velká je konstanta.

`odeber` je u pole levný: nalezený prvek se nahradí posledním prvkem pole, nic se neposouvá.
Pořadí prvků v neseřazeném poli nehraje roli.

### Proč je vkládání do seřazeného seznamu rychlejší než do neseřazeného

Tabulka nesmí obsahovat duplicitní klíče, takže **každé** vložení musí nejdřív ověřit, že klíč
v tabulce není.

- Neseřazené pole i neseřazený seznam musí projít **celou** tabulku (klíč může být kdekoli).
- Seřazený seznam se zastaví na **prvním větším klíči**, protože dál už hledaný klíč být nemůže.
  Průměrně projde jen polovinu prvků, a tím zároveň najde místo pro vložení.

### Sekvenční hledání je v seřazeném seznamu rychlejší než binární

Tohle je možná nečekaný výsledek, ale vyplývá z vlastností seznamu:

- Binární hledání potřebuje jen log₂ n ≈ 10 **porovnání**, ale ke středu úseku se v seznamu nedá
  „skočit“ podle indexu. Je nutné k němu **dojít po odkazech**. Součet kroků je n/2 + n/4 + … ≈ n,
  tedy O(n), a navíc s režií přeskakování tam a zpět.
- Sekvenční hledání se zastaví u prvního klíče ≥ hledanému, tedy průměrně po n/2 krocích.

Porovnání dvou celých čísel je velmi levné, takže úspora porovnání nevyváží delší cestu po
seznamu. Binární hledání se vyplatí až ve struktuře **s přímým přístupem** (seřazené pole:
O(log n) bez procházení) nebo když je porovnání drahé (dlouhé řetězce, složené klíče).

### Najdi: seřazený seznam je jen nepatrně rychlejší než neseřazený

Všechny hledané klíče v tabulce existují. Úspěšné hledání projde v průměru polovinu prvků
v seřazeném i v neseřazeném seznamu, proto je rozdíl malý (1 309 vs 1 602 µs). Výhoda seřazení (dřívější zastavení) se projeví jen u klíčů,
které v tabulce **nejsou**: neseřazený seznam musí projít všechno, seřazený skončí u prvního většího.

Proč je `najdi` dražší než `vloz` u téže struktury: při vkládání tabulka teprve roste (průměrná
velikost je n/2), kdežto hledá se v plné tabulce s n prvky.

## 4. Doplněk: klíče vkládané seřazeně

| implementace | Vlož [µs] | Najdi [µs] | Odeber [µs] | výška BVS |
|---|---:|---:|---:|---:|
| SortedList binární – náhodné pořadí | 1 002 | 1 751 | 1 284 | – |
| SortedList binární – seřazené pořadí | 781 | 1 338 | 944 | – |
| BVS – náhodné pořadí | 76 | 77 | 79 | 22 |
| BVS – seřazené pořadí | 823 | 970 | 603 | **1000** |

![Náhodné vs seřazené](graf_serazene.png)

Když přicházejí klíče vzestupně, každý nový klíč je větší než všechny předchozí a jde vpravo.
Strom **degeneruje v řetěz** výšky 1000 a stává se z něj vlastně seřazený seznam. Všechny operace
se zpomalí přibližně 8–13× a výhoda BVS zmizí. Seřazeného seznamu se to netýká. Řešením by byl
vyvážený strom (AVL, červeno-černý) nebo jednorázové vyvážení, které máme z práce B (`vybuduj`).

## 5. Doplněk: jak roste čas s velikostí tabulky

Medián času *n* hledání v tabulce s *n* prvky (µs):

| implementace \ n | 250 | 500 | 1000 | 2000 | 4000 |
|---|---:|---:|---:|---:|---:|
| AbstrTableArray | 28 | 160 | 602 | 3 182 | 24 001 |
| AbstrTableUnSortedList | 62 | 274 | 1 344 | 6 552 | 32 920 |
| SortedList sekvenční | 63 | 229 | 1 417 | 8 908 | 35 717 |
| SortedList binární | 100 | 352 | 1 344 | 8 746 | 43 140 |
| AbstrTableBVS | 4 | 21 | 63 | 194 | 436 |

![Škálování](graf_skalovani.png)

Na grafu s logaritmickými osami odpovídá sklon přímky exponentu růstu.

- **Pole a seznamy:** při zdvojnásobení *n* vzroste čas zhruba **4–7×**. *n* operací po O(n)
  dává O(n²), takže 2× větší *n* znamená 4× delší čas. Nad 2000 prvků se navíc data přestávají
  vejít do rychlé cache procesoru a růst je ještě o něco strmější.
- **BVS:** při zdvojnásobení *n* vzroste čas zhruba **2–3×**, což odpovídá O(n log n) pro *n*
  operací po O(log n).

Při 4000 prvcích je BVS 55–100× rychlejší než ostatní implementace, při 250 prvcích jen asi
7–25×. Rozdíl ve složitosti se s rostoucím *n* projevuje čím dál víc.

## 6. Závěr

| operace | nejlepší volba | proč |
|---|---|---|
| Vlož | BVS | O(log n) při náhodných klíčích |
| Najdi | BVS | O(log n); u seznamů pomáhá seřazení jen při neúspěšném hledání |
| Odeber | BVS | O(log n); pole je druhé díky výměně s posledním prvkem |

- Pro tabulku se často měněným obsahem je ze zkoumaných implementací nejvhodnější **BVS**, ale jen
  pokud klíče nepřicházejí seřazeně. Jinak je potřeba strom vyvažovat.
- **Binární hledání v seznamu** šetří porovnání, ne kroky, a proto je tu pomalejší než sekvenční.
  Má smysl ve struktuře s přímým přístupem k prvkům.
- **Pole** je ze struktur s lineární složitostí nejrychlejší díky souvislé paměti. Teoretická
  složitost určuje tvar růstu, konstantu určuje hardware.

## Měření na vlastním počítači

```
mvn -q compile
java -cp target/classes tabulky.MereniTabulek      # tabulka do konzole + vysledky_mereni.csv
python3 analyza/grafy.py                           # grafy (pip install pandas matplotlib)
```
