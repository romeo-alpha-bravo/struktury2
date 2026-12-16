# Semestrální práce D – analýza časové výkonnosti

Výstup programu `tabulky.MereniTabulek` je v souboru [`vystup_konzole.txt`](vystup_konzole.txt),
naměřená data v [`../vysledky_mereni.csv`](../vysledky_mereni.csv), grafy vytváří skript
[`grafy.py`](grafy.py). Čísla níže pocházejí z jednoho běhu na dvoujádrovém počítači. Na jiném
počítači budou absolutní hodnoty jiné, ale pořadí struktur a jejich poměry by měly zůstat stejné.

## 1. Co se měřilo

Čtyři datové struktury se stejným rozhraním `ITabulka<T>` (`vloz`, `najdi`, `odeber`). Ukládají
celá čísla, každé číslo nejvýš jednou.

| implementace | uložení | `najdi` | `vloz` | `odeber` |
|---|---|---|---|---|
| `AbstrTableArray` | dynamické pole, **neseřazené** (pořadí vložení) | sekvenčně, O(n) | kontrola duplicity O(n) + na konec O(1)* | najít O(n) + poslední prvek na uvolněné místo O(1) |
| `AbstrTableUnSortedList` | `AbstrDoubleList` z práce A, neseřazený | sekvenčně, O(n) | kontrola duplicity O(n) + na konec O(1) | najít O(n) + `odeberAktualni` O(1) |
| `AbstrTableSortedList` | `AbstrDoubleList`, **seřazený** vzestupně | sekvenčně **nebo** binárně, O(n) kroků | najít místo O(n) + `vlozPredchudce` O(1) | najít O(n) + `odeberAktualni` O(1) |
| `AbstrTableBVS` | `AbstrTable` z práce B | O(h) | O(h) | O(h) |

\* amortizovaně – pole se při zaplnění zdvojnásobí. *h* = výška stromu.

**Postup měření** (podle zadání a tabule ze cvičení):

- 1000 různých náhodných celých čísel, generátor s pevným seedem 2026, takže každý běh pracuje se stejnými čísly;
- do **všech** struktur se čísla vkládají **ve stejném pořadí**;
- měří se doba 1000× `vloz`, pak 1000× `najdi`, pak 1000× `odeber` (`System.nanoTime()`). Pro hledání a odebírání se čísla zamíchají (také pevným seedem), aby se nehledalo v pořadí vložení;
- Java nejdřív kód interpretuje a teprve pak ho JIT přeloží, první běhy jsou proto pomalejší. Proto je 20 běhů „na zahřátí“ a nepočítají se. Pak následuje 101 měřených běhů a uvádí se **medián**, který je odolný vůči odlehlým hodnotám (garbage collector, jiný proces na počítači);
- každý běh pracuje s novou prázdnou strukturou. Po odebrání všech čísel program kontroluje, že je struktura prázdná.

## 2. Výsledky – 1000 operací, náhodné pořadí

| implementace | Vlož [µs] | Najdi [µs] | Odeber [µs] |
|---|---:|---:|---:|
| AbstrTableArray | 913 | 835 | 843 |
| AbstrTableUnSortedList | 1 560 | 1 560 | 1 443 |
| AbstrTableSortedList – sekvenční | 602 | 1 132 | 593 |
| AbstrTableSortedList – binární | 1 179 | 2 097 | 1 460 |
| **AbstrTableBVS** | **72** | **84** | **87** |

![Vlož](graf_vloz.png)
![Odeber](graf_odeber.png)
![Najdi](graf_najdi.png)

## 3. Rozbor

### BVS je nejrychlejší ve všech třech operacích, přibližně 8–25×

Strom potřebuje na jednu operaci jen tolik porovnání, kolik je jeho výška. Při náhodném pořadí
čísel má strom s 1000 prvky výšku **22** (nejmenší možná je 10), takže každá operace projde nejvýš
22 uzlů. Ostatní struktury mají na jednu operaci O(n) kroků, tedy v průměru stovky.

### Pole je rychlejší než seznam, přestože mají stejnou složitost O(n)

`AbstrTableArray` a `AbstrTableUnSortedList` dělají totéž: sekvenčně procházejí neseřazená data.
Pole je přesto přibližně 1,7–1,9× rychlejší, protože odkazy leží v paměti za sebou a procesor je
čte z cache. V seznamu je každý uzel samostatný objekt někde v paměti a pro každý krok se musí
sledovat odkaz `next`. Složitost O(n) říká, jak čas roste, ne jak velká je konstanta.

`odeber` je u pole levný: nalezený prvek se nahradí posledním prvkem pole, nic se neposouvá.
Pořadí prvků v neseřazeném poli nehraje roli.

### Proč je vkládání do seřazeného seznamu rychlejší než do neseřazeného

Struktura nesmí obsahovat stejné číslo dvakrát, takže **každé** vložení musí nejdřív ověřit, že
tam číslo ještě není.

- Neseřazené pole i neseřazený seznam musí projít **celou** strukturu (číslo může být kdekoli).
- Seřazený seznam se zastaví na **prvním větším čísle**, protože dál už hledané číslo být nemůže.
  Průměrně projde jen polovinu prvků, a tím zároveň najde místo pro vložení.

### Sekvenční hledání je v seřazeném seznamu rychlejší než binární

Tohle je možná nečekaný výsledek, ale vyplývá z vlastností seznamu:

- Binární hledání potřebuje jen log₂ n ≈ 10 **porovnání**, ale ke středu úseku se v seznamu nedá
  „skočit“ podle indexu. Je nutné k němu **dojít po odkazech**. Součet kroků je n/2 + n/4 + … ≈ n,
  tedy O(n), a navíc s režií přeskakování tam a zpět.
- Sekvenční hledání se zastaví u prvního čísla ≥ hledanému, tedy průměrně po n/2 krocích.

Porovnání dvou celých čísel je velmi levné, takže úspora porovnání nevyváží delší cestu po
seznamu. Binární hledání se vyplatí až ve struktuře **s přímým přístupem** (seřazené pole:
O(log n) bez procházení) nebo když je porovnání drahé (dlouhé řetězce, složené objekty).

### Najdi: seřazený seznam je jen o něco rychlejší než neseřazený

Všechna hledaná čísla ve struktuře existují. Úspěšné hledání projde v průměru polovinu prvků
v seřazeném i v neseřazeném seznamu, proto je rozdíl malý (1 132 vs 1 560 µs). Výhoda seřazení
(dřívější zastavení) se naplno projeví u čísel, která ve struktuře **nejsou**: neseřazený seznam
musí projít všechno, seřazený skončí u prvního většího.

Proč je `najdi` dražší než `vloz` u seřazeného seznamu: při vkládání struktura teprve roste
(průměrná velikost je n/2), kdežto hledá se v plné struktuře s n prvky.

## 4. Doplněk: čísla vkládaná seřazeně

| implementace | Vlož [µs] | Najdi [µs] | Odeber [µs] | výška BVS |
|---|---:|---:|---:|---:|
| SortedList binární – náhodné pořadí | 1 179 | 2 097 | 1 460 | – |
| SortedList binární – seřazené pořadí | 1 052 | 2 017 | 1 403 | – |
| BVS – náhodné pořadí | 72 | 84 | 87 | 22 |
| BVS – seřazené pořadí | 1 077 | 1 267 | 750 | **1000** |

![Náhodné vs seřazené](graf_serazene.png)

Když přicházejí čísla vzestupně, každé nové číslo je větší než všechna předchozí a jde vpravo.
Strom **degeneruje v řetěz** výšky 1000 a stává se z něj vlastně seřazený seznam. Všechny operace
se zpomalí přibližně 9–15× a výhoda BVS zmizí. Seřazeného seznamu se to netýká. Řešením by byl
vyvážený strom (AVL, červeno-černý) nebo jednorázové vyvážení, které máme z práce B (`vybuduj`).

## 5. Doplněk: jak roste čas s velikostí struktury

Medián času *n* hledání ve struktuře s *n* prvky (µs):

| implementace \ n | 250 | 500 | 1000 | 2000 | 4000 |
|---|---:|---:|---:|---:|---:|
| AbstrTableArray | 30 | 214 | 751 | 3 959 | 21 464 |
| AbstrTableUnSortedList | 85 | 373 | 1 614 | 7 525 | 33 231 |
| SortedList sekvenční | 75 | 291 | 1 188 | 8 711 | 42 994 |
| SortedList binární | 164 | 539 | 2 025 | 11 228 | 59 728 |
| AbstrTableBVS | 6 | 28 | 81 | 203 | 518 |

![Škálování](graf_skalovani.png)

Na grafu s logaritmickými osami odpovídá sklon přímky exponentu růstu.

- **Pole a seznamy:** při zdvojnásobení *n* vzroste čas zhruba **4–7×**. *n* operací po O(n)
  dává O(n²), takže 2× větší *n* znamená 4× delší čas. Nad 2000 prvků se navíc data přestávají
  vejít do rychlé cache procesoru a růst je ještě o něco strmější.
- **BVS:** při zdvojnásobení *n* vzroste čas zhruba **2,5–3×**, což odpovídá O(n log n) pro *n*
  operací po O(log n).

Při 4000 prvcích je BVS 40–115× rychlejší než ostatní struktury, při 250 prvcích jen asi
5–27×. Rozdíl ve složitosti se s rostoucím *n* projevuje čím dál víc.

## 6. Závěr

| operace | nejlepší volba | proč |
|---|---|---|
| Vlož | BVS | O(log n) při náhodném pořadí |
| Najdi | BVS | O(log n); u seznamů pomáhá seřazení jen málo |
| Odeber | BVS | O(log n) |

- Ze zkoumaných struktur je nejvhodnější **BVS**, ale jen pokud čísla nepřicházejí seřazeně.
  Jinak je potřeba strom vyvažovat.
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
