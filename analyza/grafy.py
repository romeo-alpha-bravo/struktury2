"""Графики для семестральной работы D.

Читает vysledky_mereni.csv (его создаёт tabulky.MereniTabulek) и рисует:
  graf_vloz.png, graf_odeber.png, graf_najdi.png  – три графика из задания;
  graf_skalovani.png                              – как растёт время Najdi с размером n;
  graf_serazene.png                               – случайный vs отсортированный порядок ключей.

Запуск из корня проекта:  python3 analyza/grafy.py
Нужны pandas и matplotlib (pip install pandas matplotlib).
"""
from pathlib import Path

import matplotlib.pyplot as plt
import pandas as pd

KOREN = Path(__file__).resolve().parent.parent
CSV = KOREN / "vysledky_mereni.csv"
VYSTUP = Path(__file__).resolve().parent

# Цвет закреплён за структурой (а не за местом в рейтинге), поэтому на всех
# графиках одна и та же структура всегда одного цвета.
BARVY = {
    "AbstrTableArray": "#257de0",
    "AbstrTableUnSortedList": "#f47230",
    "AbstrTableSortedList sekvenční": "#00b894",
    "AbstrTableSortedList binární": "#f2a600",
    "AbstrTableBVS": "#ee7fac",
}
TEXT = "#191919"
TEXT2 = "#666666"
MRIZKA = "#e6e6e6"

plt.rcParams.update({
    "font.family": "DejaVu Sans",
    "font.size": 10,
    "axes.edgecolor": MRIZKA,
    "axes.labelcolor": TEXT2,
    "xtick.color": TEXT2,
    "ytick.color": TEXT,
    "axes.titleweight": "bold",
    "axes.titlecolor": TEXT,
})


def sloupcovy(df, operace, implementace, soubor, nadpis):
    """Горизонтальные столбцы: одна строка = одна реализация, значение подписано у конца."""
    data = (df[(df.poradi_klicu == "nahodne") & (df.operace == operace)]
            .set_index("implementace").loc[implementace])
    fig, ax = plt.subplots(figsize=(8, 0.62 * len(implementace) + 1.4))
    y = range(len(implementace))
    ax.barh(y, data.median_us, color=[BARVY[i] for i in implementace], height=0.6)
    for yi, hodnota in zip(y, data.median_us):
        ax.text(hodnota, yi, f"  {hodnota:,.0f} µs".replace(",", " "), va="center", color=TEXT, fontsize=9)
    ax.set_yticks(list(y), implementace)
    ax.invert_yaxis()
    ax.set_xlim(0, data.median_us.max() * 1.22)
    ax.set_xlabel(f"čas na {int(data.pocet_operaci.iloc[0])} operací [µs], medián ze 101 měření (méně = lépe)")
    ax.set_title(nadpis, loc="left")
    ax.grid(axis="x", color=MRIZKA, linewidth=0.8)
    ax.set_axisbelow(True)
    for strana in ("top", "right", "left"):
        ax.spines[strana].set_visible(False)
    fig.tight_layout()
    fig.savefig(VYSTUP / soubor, dpi=150)
    plt.close(fig)


def skalovani(df):
    """Линии: время 1000 Najdi против n, обе оси логарифмические.
    Наклон линии = степень роста: наклон 2 → время ~ n², наклон ~1 → ~ n log n."""
    data = df[(df.poradi_klicu == "skalovani") & (df.operace == "Najdi")]
    fig, ax = plt.subplots(figsize=(8, 4.8))
    for nazev, barva in BARVY.items():
        d = data[data.implementace == nazev].sort_values("pocet_operaci")
        ax.plot(d.pocet_operaci, d.median_us, color=barva, linewidth=2, marker="o", markersize=5,
                label=nazev)
    # четыре линии списков/массива идут почти вплотную, подписи на концах налезали бы —
    # поэтому легенда
    ax.legend(loc="upper left", frameon=False, fontsize=8.5, labelcolor=TEXT)
    ax.set_xscale("log", base=2)
    ax.set_yscale("log")
    n = sorted(data.pocet_operaci.unique())
    ax.set_xticks(n, [str(x) for x in n])
    ax.set_xlim(n[0] * 0.85, n[-1] * 1.2)
    ax.set_xlabel("n = počet prvků v tabulce = počet hledání")
    ax.set_ylabel("celkový čas n× Najdi [µs], log")
    ax.set_title("Najdi: jak roste čas s velikostí tabulky", loc="left")
    ax.grid(color=MRIZKA, linewidth=0.8, which="major")
    for strana in ("top", "right"):
        ax.spines[strana].set_visible(False)
    fig.tight_layout()
    fig.savefig(VYSTUP / "graf_skalovani.png", dpi=150)
    plt.close(fig)


def serazene(df):
    """BVS a SortedList při náhodném vs seřazeném pořadí vkládání – zvlášť pro každou operaci."""
    impl = ["AbstrTableSortedList binární", "AbstrTableBVS"]
    fig, osy = plt.subplots(1, 3, figsize=(10, 3.4), sharey=False)
    for ax, op in zip(osy, ["Vlož", "Najdi", "Odeber"]):
        for j, (poradi, popis) in enumerate([("nahodne", "náhodné"), ("serazene", "seřazené")]):
            hodnoty = [df[(df.poradi_klicu == poradi) & (df.operace == op) & (df.implementace == i)]
                       .median_us.iloc[0] for i in impl]
            x = [k * 2.6 + j for k in range(len(impl))]
            ax.bar(x, hodnoty, width=0.9, color=[BARVY[i] for i in impl],
                   alpha=1.0 if poradi == "nahodne" else 0.45,
                   hatch=None if poradi == "nahodne" else "//", edgecolor="white", linewidth=0.8)
            for xi, h in zip(x, hodnoty):
                ax.text(xi, h, f"{h:.0f}", ha="center", va="bottom", fontsize=8, color=TEXT)
                ax.text(xi, -0.02, popis, ha="center", va="top", fontsize=7.5, color=TEXT2,
                        transform=ax.get_xaxis_transform())
        ax.set_xticks([0.5, 3.1], ["SortedList\nbinární", "BVS"])
        ax.tick_params(axis="x", pad=14)
        ax.set_title(op, loc="left")
        ax.grid(axis="y", color=MRIZKA, linewidth=0.8)
        ax.set_axisbelow(True)
        for strana in ("top", "right"):
            ax.spines[strana].set_visible(False)
    osy[0].set_ylabel("čas na 1000 operací [µs]")
    fig.suptitle("Náhodné vs seřazené pořadí vkládání klíčů (plné = náhodné, šrafované = seřazené)",
                 x=0.01, ha="left", fontsize=10, fontweight="bold", color=TEXT)
    fig.tight_layout()
    fig.savefig(VYSTUP / "graf_serazene.png", dpi=150)
    plt.close(fig)


def main():
    df = pd.read_csv(CSV)
    ctyri = ["AbstrTableArray", "AbstrTableSortedList sekvenční", "AbstrTableUnSortedList", "AbstrTableBVS"]
    # для Vlož/Odeber в задании одна строка SortedList — берём последовательный вариант
    # (у него быстрее вставка, почему — см. ANALYZA_D.md); binární есть в консоли и CSV
    sloupcovy(df, "Vlož", ctyri, "graf_vloz.png", "Vlož – 1000 vložení náhodných klíčů")
    sloupcovy(df, "Odeber", ctyri, "graf_odeber.png", "Odeber – 1000 odebrání")
    sloupcovy(df, "Najdi", list(BARVY), "graf_najdi.png", "Najdi – 1000 vyhledání")
    skalovani(df)
    serazene(df)
    print("Grafy uloženy do", VYSTUP)


if __name__ == "__main__":
    main()
