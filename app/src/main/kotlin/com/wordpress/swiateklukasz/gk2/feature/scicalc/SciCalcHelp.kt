package com.wordpress.swiateklukasz.gk2.feature.scicalc

import com.wordpress.swiateklukasz.gk2.feature.calc.help.CalculatorHelp
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSection

/** Objaśnienie kalkulatora naukowego (klawisze, kąty, Pol/Rec w geodezji, pamięć). */
fun sciCalcHelp() = CalculatorHelp(
    summary = "Kalkulator naukowy w układzie klawiszy Casio fx-350ES PLUS — do ręcznych obliczeń krok po kroku. " +
        "Każdy wynik trafia na taśmę nad wyświetlaczem, a pamięć (Ans, zmienne, taśma) zostaje po zamknięciu aplikacji.",
    sections = listOf(
        HelpSection(
            "Liczenie krok po kroku",
            listOf(
                "Wpisz wyrażenie i naciśnij =. Wynik zapisuje się jako Ans.",
                "Działanie zaraz po wyniku (+ − × ÷ xʸ x² …) zaczyna od Ans, np. „= × 2 =”.",
                "= naciśnięte ponownie powtarza ostatnie wyrażenie z nowym Ans.",
                "◀ po wyniku wraca do edycji wyrażenia od końca, ▶ — od początku. DEL usuwa znak przed kursorem.",
                "▲▼ (REPLAY) przeglądają poprzednie obliczenia — wczytane wyrażenie można poprawić i obliczyć ponownie.",
                "Na taśmie: dotknij wyrażenia, żeby je wczytać do poprawy, albo wyniku, żeby wstawić go w miejscu kursora.",
            ),
        ),
        HelpSection(
            "Ułamki",
            listOf(
                "▭⁄▭ wstawia ułamek; liczba wpisana tuż przed nim staje się licznikiem. SHIFT ▭⁄▭ — ułamek mieszany (całości, licznik, mianownik).",
                "▲▼ przechodzą między licznikiem a mianownikiem, ▶ wychodzi za ułamek. DEL na początku licznika usuwa szablon.",
                "Ułamki i liczby dziesiętne liczone są dokładnie: 1/3 + 1/6 = 1/2, 0.1 + 0.2 = 0.3.",
                "S⇔D przełącza wynik: ułamek ⇔ liczba dziesiętna; SHIFT S⇔D — ułamek mieszany ⇔ niewłaściwy.",
                "Wynik jest ułamkiem od razu, gdy w wyrażeniu był ułamek. Opcja „Wyniki jako ułamki (MathIO)” w menu pokazuje tak każdy wynik wymierny, np. 1÷3 = 1/3.",
            ),
        ),
        HelpSection(
            "SHIFT i ALPHA",
            listOf(
                "SHIFT włącza funkcję opisaną nad klawiszem po lewej, jak w Casio: SHIFT sin = sin⁻¹, SHIFT + = Pol, SHIFT − = Rec, SHIFT × = nPr, SHIFT ÷ = nCr, SHIFT ) = przecinek, SHIFT ( = %, SHIFT 9 = CLR, SHIFT 0 = Rnd, SHIFT . = Ran#, SHIFT ×10ˣ = π.",
                "ALPHA wstawia zmienną opisaną nad klawiszem po prawej (A–F, X, Y, M) albo e (ALPHA ×10ˣ).",
                "ENG pokazuje wynik w zapisie inżynierskim (wykładnik podzielny przez 3).",
                "hyp przed sin/cos/tan daje funkcje hiperboliczne.",
            ),
        ),
        HelpSection(
            "Kąty",
            listOf(
                "Tryb kątów (DEG, RAD, GRA) przełączasz dotykając wskaźnika na wyświetlaczu albo w menu.",
                "°′″ po liczbie oznacza stopnie: 12°30°15° to 12°30′15″. Wartość przeliczana jest na bieżący tryb, np. w GRA 90° = 100.",
                "DRG► (SHIFT Ans) dopisuje jednostkę wpisanej wartości: °, ʳ albo ᵍ — przeliczaną na bieżący tryb, np. w DEG 100ᵍ = 90.",
                "SHIFT °′″ (►DMS) pokazuje wynik jako stopnie, minuty i sekundy.",
                "Kąty pełne i proste liczone są dokładnie: sin 200ᵍ = 0.",
            ),
        ),
        HelpSection(
            "Pol i Rec w geodezji",
            listOf(
                "Pol(ΔX,ΔY) — długość r i kierunek θ od osi X w stronę osi Y, czyli azymut (0…400ᵍ lub 0…360°).",
                "= Pol(−50,50) → r = 70.711, θ = 150ᵍ",
                "Rec(d,A) — przyrosty ΔX i ΔY z długości i azymutu.",
                "= Rec(100,50) → x = 70.711, y = 70.711",
                "Wyniki trafiają też do zmiennych X i Y (pierwszy również do Ans).",
            ),
        ),
        HelpSection(
            "Pamięć",
            listOf(
                "STO (SHIFT RCL) i klawisz zmiennej zapisuje wynik, np. SHIFT RCL (−) zapisuje do A.",
                "RCL pokazuje wszystkie zmienne z wartościami — dotknij, żeby wstawić.",
                "M+ dodaje wynik do pamięci M, SHIFT M+ (M−) odejmuje.",
                "SHIFT 9 (CLR) zeruje zmienne, Ans i taśmę.",
                "Otwarty z projektu kalkulator wstawia współrzędne X, Y, H wybranego punktu (ikona pinezki).",
            ),
        ),
        HelpSection(
            "Kolejność działań",
            listOf(
                "Funkcje i nawiasy → potęgi (od prawej) → znak minus → mnożenie domyślne → nCr, nPr → × ÷ → + −.",
                "Mnożenie domyślne wiąże mocniej niż ÷, jak w Casio:",
                "= 1÷2π = 1÷(2π)",
                "Brakujące nawiasy zamykające na końcu są dopisywane: √(2×3 = √6.",
                "×10ˣ wpisuje wykładnik: 1.5×10ˣ(−)3 = 0.0015.",
            ),
        ),
    ),
)
