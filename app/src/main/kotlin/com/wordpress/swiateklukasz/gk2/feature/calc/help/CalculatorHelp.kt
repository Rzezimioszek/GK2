package com.wordpress.swiateklukasz.gk2.feature.calc.help

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.EarthworksInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.HelmertInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingNetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LinearIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OpenTraverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OrthogonalInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.TransitionCurveInput
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorType

/** Sekcja karty objaśnienia: nagłówek i akapity; wiersze zaczynające się od „=” to wzory. */
data class HelpSection(val title: String, val lines: List<String>)

/** Karta objaśnienia obliczenia: istota metody, dane, wzory, kontrole i źródła. */
data class CalculatorHelp(val summary: String, val sections: List<HelpSection>)

/** Rodzaj kalkulatora, z którego pochodzi zapisane obliczenie. */
fun CalculationInput.calculatorType(): CalculatorType = when (this) {
    is InverseInput -> CalculatorType.INVERSE
    is PolarInput -> CalculatorType.POLAR
    is OrthogonalInput -> CalculatorType.ORTHOGONAL
    is LinearIntersectionInput -> CalculatorType.LINEAR_INTERSECTION
    is AngularIntersectionInput -> CalculatorType.ANGULAR_INTERSECTION
    is ResectionInput -> CalculatorType.RESECTION
    is AreaInput -> CalculatorType.AREA
    is OpenTraverseInput -> CalculatorType.TRAVERSE
    is NetworkInput -> CalculatorType.NETWORK
    is LevelingLogInput -> CalculatorType.LEVELING_LOG
    is LevelingNetworkInput -> CalculatorType.LEVELING
    is HelmertInput -> CalculatorType.TRANSFORMATION
    is CircularCurveInput -> CalculatorType.CIRCULAR_CURVE
    is TransitionCurveInput -> CalculatorType.TRANSITION_CURVE
    is EarthworksInput -> CalculatorType.EARTHWORKS
    is ContoursInput -> CalculatorType.CONTOURS
}

private val CONVENTIONS = HelpSection(
    "Konwencje aplikacji",
    listOf(
        "Układ geodezyjny: oś X na północ, oś Y na wschód. Azymuty i kąty mierzone w prawo (zgodnie z ruchem wskazówek zegara).",
        "Jednostkę kątów (grady, stopnie) i liczbę miejsc po przecinku ustawia się w ustawieniach projektu.",
    ),
)

private fun sources(vararg s: String) = HelpSection("Źródła", s.toList())

private const val JAGIELSKI = "A. Jagielski, „Geodezja I”"
private const val GARGULA = "T. Gargula, „Rachunek wyrównawczy. Przykłady opracowania ćwiczeń”"
private const val TRASY = "Materiały do ćwiczeń z geodezji inżynieryjnej — tyczenie tras"

fun CalculatorType.help(): CalculatorHelp = when (this) {
    CalculatorType.INVERSE -> CalculatorHelp(
        "Zadanie odwrotne: z współrzędnych dwóch punktów wyznacza się azymut i długość odcinka.",
        listOf(
            HelpSection("Dane", listOf("Punkty A (początek) i B (koniec) o znanych współrzędnych.")),
            HelpSection(
                "Wzory",
                listOf(
                    "= ΔX = X_B − X_A,   ΔY = Y_B − Y_A",
                    "= d_AB = √(ΔX² + ΔY²)",
                    "= A_AB = arctg(ΔY / ΔX)  — z ćwiartką ustaloną ze znaków ΔX i ΔY",
                    "Azymut odwrotny: A_BA = A_AB ± 200g.",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf("= d = ΔX / cos A = ΔY / sin A  (wybiera się wzór z większym przyrostem)"),
            ),
            HelpSection("Szkic", listOf("Strzałka północy w A, łuk azymutu od północy w prawo, odcinek A→B z długością.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 8.4 — azymut i długość ze współrzędnych."),
        ),
    )
    CalculatorType.POLAR -> CalculatorHelp(
        "Metoda biegunowa: punkty wyznacza się z kąta mierzonego od kierunku nawiązania i odległości ze stanowiska.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Stanowisko S i punkt nawiązania N (znane współrzędne).",
                    "Dla każdego punktu: kąt α mierzony w prawo od kierunku S→N i odległość pozioma d.",
                ),
            ),
            HelpSection(
                "Wzory",
                listOf(
                    "= A_SP = A_SN + α",
                    "= X_P = X_S + d·cos A_SP",
                    "= Y_P = Y_S + d·sin A_SP",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf(
                    "Pomiar kontrolny na drugi punkt znany lub domiar czołowy między punktami wyznaczonymi — porównanie odległości ze współrzędnych z pomierzoną.",
                ),
            ),
            HelpSection("Szkic", listOf("Linia przerywana — kierunek nawiązania, promienie z odległościami, łuki kątów α.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 8.7 — metoda biegunowa; rozdz. 11.3 — tyczenie metodą biegunową."),
        ),
    )
    CalculatorType.ORTHOGONAL -> CalculatorHelp(
        "Domiary prostokątne: punkt wyznacza się z bieżącej (odciętej) wzdłuż linii pomiarowej i domiaru (rzędnej) prostopadłego do niej.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Początek A i koniec B linii pomiarowej.",
                    "Dla każdego punktu: bieżąca x od A oraz domiar y — dodatni w prawo, ujemny w lewo patrząc z A na B.",
                    "Opcjonalnie pomierzona miara końcowa d_p (bieżąca punktu B) — wtedy bieżące i domiary są skalowane.",
                ),
            ),
            HelpSection(
                "Wzory",
                listOf(
                    "= k = d_AB / d_p   (k = 1 bez miary końcowej)",
                    "= X_P = X_A + k·(x·cos A_AB − y·sin A_AB)",
                    "= Y_P = Y_A + k·(x·sin A_AB + y·cos A_AB)",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf(
                    "Odchyłka miary końcowej f_d = d_p − d_AB porównywana z dopuszczalną z instrukcji technicznej.",
                    "Czołówki (odległości między sąsiednimi punktami) — ze współrzędnych i z pomiaru.",
                ),
            ),
            HelpSection("Szkic", listOf("Linia pomiarowa ze strzałką, spodki domiarów (kółka) i rzędne (linie przerywane).")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 8.7 — punkt na prostej i domiary; rozdz. 11.3.1 — metoda ortogonalna."),
        ),
    )
    CalculatorType.LINEAR_INTERSECTION -> CalculatorHelp(
        "Wcięcie liniowe: punkt P leży w przecięciu dwóch okręgów — o środkach w A i B i promieniach równych pomierzonym odległościom.",
        listOf(
            HelpSection(
                "Dane",
                listOf("Punkty A i B, odległości d_A = AP i d_B = BP oraz strona bazy A→B, po której leży P."),
            ),
            HelpSection(
                "Wzory",
                listOf(
                    "= c = d_AB,   cos α = (d_A² + c² − d_B²) / (2·d_A·c)",
                    "= A_AP = A_AB + α  (P po prawej)  lub  A_AB − α  (P po lewej)",
                    "= X_P = X_A + d_A·cos A_AP,   Y_P = Y_A + d_A·sin A_AP",
                ),
            ),
            HelpSection(
                "Warunek i kontrola",
                listOf(
                    "Zadanie ma rozwiązanie, gdy |d_A − d_B| < c < d_A + d_B.",
                    "Kontrola: odległość B–P ze współrzędnych równa d_B. Najkorzystniejszy kąt przecięcia w P zbliżony do 100g.",
                ),
            ),
            HelpSection("Szkic", listOf("Baza A–B (przerywana) i ramiona d_A, d_B do punktu P.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 8.10 — wcięcia."),
        ),
    )
    CalculatorType.ANGULAR_INTERSECTION -> CalculatorHelp(
        "Wcięcie kątowe w przód: punkt P wyznacza się z kątów zmierzonych na końcach znanej bazy A–B.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Punkty A i B, kąt α w A (między AB a AP), kąt β w B (między BA a BP) — kąty wewnętrzne trójkąta ABP.",
                    "Strona bazy A→B, po której leży P.",
                ),
            ),
            HelpSection(
                "Wzory (Hausbrandt, P po lewej stronie A→B)",
                listOf(
                    "= X_P = (X_A·ctg β + X_B·ctg α + Y_B − Y_A) / (ctg α + ctg β)",
                    "= Y_P = (Y_A·ctg β + Y_B·ctg α − X_B + X_A) / (ctg α + ctg β)",
                    "Dla P po prawej stronie zamienia się role A i B (i kątów α, β).",
                ),
            ),
            HelpSection(
                "Warunek i kontrola",
                listOf(
                    "α + β < 200g. Kąt przy P: γ = 200g − α − β — najlepiej w granicach 30–170g.",
                    "Kontrola: kąty ze współrzędnych (zadanie odwrotne A→P, B→P) równe pomierzonym; najlepiej wcięcie z trzeciego punktu.",
                ),
            ),
            HelpSection("Szkic", listOf("Baza A–B, celowe do P (przerywane), łuki kątów α i β wewnątrz trójkąta.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 8.10 — wcięcie kątowe w przód."),
        ),
    )
    CalculatorType.RESECTION -> CalculatorHelp(
        "Wcięcie wstecz (zadanie Snelliusa–Pothenota): współrzędne stanowiska P z dwóch kątów zmierzonych na nim do trzech punktów znanych.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Punkty L (lewy), M (środkowy), R (prawy).",
                    "α — kąt w prawo od kierunku P→L do P→M; β — od P→M do P→R.",
                ),
            ),
            HelpSection(
                "Metoda",
                listOf(
                    "= A_PM = A_PL + α,   A_PR = A_PM + β",
                    "P leży na okręgu przez L, M, P (kąt wpisany α) i na okręgu przez M, R, P (kąt β).",
                    "Inwersja względem punktu M zamienia oba okręgi w proste — P wynika z przecięcia prostych i odwrócenia inwersji. Metoda nie ma osobliwości dla stanowiska wewnątrz trójkąta LMR ani dla kątów 0/200g.",
                ),
            ),
            HelpSection(
                "Koło niebezpieczne",
                listOf(
                    "= α + β + ∠LMR ≈ 200g  ⇒  P na okręgu przez L, M, R",
                    "Gdy P leży na okręgu opisanym na L, M, R, zadanie jest nieoznaczone. Aplikacja podaje kątową odległość od tego położenia — wartość poniżej kilku gradów oznacza słabe wyznaczenie.",
                ),
            ),
            HelpSection("Kontrola", listOf("Kąt na czwarty punkt znany porównany z obliczonym ze współrzędnych.")),
            HelpSection("Szkic", listOf("Celowe z P do L, M, R i łuki kątów α, β.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 8.10 — wcięcia."),
        ),
    )
    CalculatorType.AREA -> CalculatorHelp(
        "Pole wieloboku ze współrzędnych wierzchołków metodą Gaussa oraz obwód.",
        listOf(
            HelpSection("Dane", listOf("Wierzchołki w kolejności obejścia granicy (w prawo lub w lewo), co najmniej 3.")),
            HelpSection(
                "Wzory",
                listOf(
                    "= 2P = Σ X_i·(Y_{i+1} − Y_{i−1})",
                    "= −2P = Σ Y_i·(X_{i+1} − X_{i−1})   (kontrola)",
                    "= Obw = Σ d_{i,i+1}",
                    "Znak 2P zależy od kierunku obejścia — podaje się wartość bezwzględną.",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf("Oba wzory dają tę samą wartość. Pole w hektarach zaokrągla się zgodnie z przepisami ewidencyjnymi (1 m² = 0,0001 ha)."),
            ),
            HelpSection("Szkic", listOf("Wielobok z etykietą pola.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 9.3.4 — pole ze współrzędnych."),
        ),
    )
    CalculatorType.TRAVERSE -> CalculatorHelp(
        "Ciąg poligonowy otwarty, dwustronnie nawiązany (nawiązanie pełne): współrzędne punktów z kątów wierzchołkowych i długości boków, wyrównanie przybliżone.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Nawiązanie początkowe: punkt nawiązania i punkt początkowy; końcowe: punkt końcowy i punkt nawiązania.",
                    "Kąty wierzchołkowe (lewe lub prawe) na punkcie początkowym, punktach ciągu i końcowym — o jeden więcej niż boków.",
                    "Długości boków zredukowane do poziomu.",
                ),
            ),
            HelpSection(
                "Odchyłka kątowa",
                listOf(
                    "= kąty lewe:  f_α = [α] − (A_k − A_p) − n·200g",
                    "= kąty prawe: f_β = [β] − (A_p − A_k) − n·200g",
                    "(z redukcją o pełne kąty 400g). Poprawka do każdego kąta: v = −f / n.",
                    "Azymuty kolejnych boków (kąty lewe): A_n = A_p + α − 200g.",
                ),
            ),
            HelpSection(
                "Odchyłki liniowe",
                listOf(
                    "= f_x = [ΔX] − (X_k − X_p),   f_y = [ΔY] − (Y_k − Y_p)",
                    "= f_L = √(f_x² + f_y²)",
                    "= v_ΔX,i = −f_x·d_i / [d],   v_ΔY,i = −f_y·d_i / [d]",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf(
                    "Odchyłki porównuje się z dopuszczalnymi według instrukcji technicznej (zależnie od klasy ciągu i liczby kątów). Po wyrównaniu ciąg zamyka się na punkcie końcowym.",
                ),
            ),
            HelpSection("Szkic", listOf("Pogrubione boki nawiązania, przebieg ciągu z długościami boków, odchyłki pod szkicem.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 8.9.3 — ciąg obustronnie nawiązany."),
        ),
    )
    CalculatorType.NETWORK -> CalculatorHelp(
        "Ścisłe wyrównanie sieci poziomej metodą najmniejszych kwadratów (metoda pośrednicząca) z oceną dokładności i elipsami błędów.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Punkty stałe (datum) i wyznaczane ze współrzędnymi przybliżonymi.",
                    "Obserwacje: kąty, kierunki (z niewiadomą orientacji stanowiska), długości, azymuty — każda z błędem średnim σ.",
                ),
            ),
            HelpSection(
                "Model",
                listOf(
                    "= V = A·dX + L,   P = diag(1/σ²)",
                    "= dX = −(AᵀPA)⁻¹·AᵀPL   (iteracje Gaussa-Newtona do zbieżności)",
                    "= m₀ = √(VᵀPV / (n − u))",
                    "= Q_X = (AᵀPA)⁻¹,   m_X = m₀·√q_XX,   m_Y = m₀·√q_YY,   m_P = √(m_X² + m_Y²)",
                    "n — liczba obserwacji, u — liczba niewiadomych.",
                ),
            ),
            HelpSection(
                "Elipsa błędu",
                listOf(
                    "= A² , B² = m₀²/2 · (q_XX + q_YY ± √((q_XX − q_YY)² + 4q_XY²))",
                    "= tg 2φ = 2q_XY / (q_XX − q_YY)   — φ: azymut półosi wielkiej",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf(
                    "m₀ bliskie 1 przy poprawnie przyjętych σ. Duże poprawki pojedynczych obserwacji wskazują na błędy grube.",
                    "Zapis zastępuje współrzędne przybliżone punktów wyznaczanych wyrównanymi.",
                ),
            ),
            HelpSection(
                "Szkic",
                listOf("Linie ciągłe — długości, przerywane — kierunki i kąty. Elipsy błędów w powiększeniu podanym pod szkicem."),
            ),
            CONVENTIONS,
            sources("$GARGULA — wyrównanie sieci kątowo-liniowej metodą pośredniczącą.", "$JAGIELSKI, rozdz. 6 — podstawy rachunku wyrównawczego."),
        ),
    )
    CalculatorType.LEVELING_LOG -> CalculatorHelp(
        "Dziennik niwelacji geometrycznej ze środka: wysokości punktów z odczytów wstecz, pośrednich i w przód, z kontrolą na stanowisku i odchyłką ciągu.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Reper początkowy (punkt projektu z H) i — do kontroli — reper końcowy. Ciąg wracający na reper początkowy jest zamykany automatycznie.",
                    "Na każdym stanowisku: odczyt wstecz, dowolna liczba odczytów pośrednich i odczyt w przód. Punkt w przód staje się punktem wstecz następnego stanowiska.",
                    "Przy dwóch pomiarach odczyty pośrednie należą do pierwszego ustawienia instrumentu.",
                ),
            ),
            HelpSection(
                "Wzory",
                listOf(
                    "= Δh = w − p;   przy dwóch pomiarach średnia z Δh_I i Δh_II",
                    "= f = ΣΔh − (H_K − H_P),   v = −f / n",
                    "= H_i = H_(i−1) + Δh_i + v",
                    "= H_pośredni = H_wstecz + w_I − odczyt",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf(
                    "= Σw − Σp = ΣΔh",
                    "= f_dop = ±k·√L   (L w km)",
                    "Domyślne k = 20 mm i 4 mm różnicy na stanowisku to typowe wartości dla niwelacji technicznej. Dopasuj je do instrukcji lub warunków zlecenia.",
                    "Punkty pośrednie nie mają kontroli — ważne punkty włącz do ciągu.",
                ),
            ),
            HelpSection("Szkic", listOf("Profil schematyczny: punkty w równych odstępach, wysokości przewyższone.")),
            CONVENTIONS,
            sources("$JAGIELSKI, rozdz. 10 — niwelacja."),
        ),
    )
    CalculatorType.LEVELING -> CalculatorHelp(
        "Wyrównanie sieci niwelacyjnej metodą pośredniczącą: wysokości punktów z przewyższeń ciągów, z wagami odwrotnie proporcjonalnymi do długości.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Repery o znanych wysokościach H.",
                    "Ciągi: punkt początkowy, końcowy, przewyższenie Δh = H_do − H_od i długość L [km].",
                ),
            ),
            HelpSection(
                "Model",
                listOf(
                    "= Δh_i + v_i = H_do − H_od,   p_i = 1 / L_i",
                    "= m₀ = √([pvv] / (n − u))   — błąd na 1 km niwelacji",
                    "= m_H = m₀·√q_HH",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf(
                    "Odchyłki zamknięć pętli i ciągów między reperami porównuje się z dopuszczalnymi (np. f_dop = ±k·√L mm, k zależnie od klasy niwelacji).",
                    "Wysokości zapisywane są do punktów projektu.",
                ),
            ),
            HelpSection(
                "Szkic",
                listOf("Schemat bez skali: punkty rozłożone na okręgu, strzałki w kierunku od → do z przewyższeniem i długością."),
            ),
            CONVENTIONS,
            sources("$GARGULA — wyrównanie sieci niwelacyjnej.", "$JAGIELSKI, rozdz. 10 — niwelacja."),
        ),
    )
    CalculatorType.TRANSFORMATION -> CalculatorHelp(
        "Transformacja Helmerta (przez podobieństwo): przeliczenie punktów z układu pierwotnego do wtórnego z ≥ 2 punktów dostosowania, wyrównana metodą najmniejszych kwadratów.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Punkty dostosowania ze współrzędnymi w obu układach (x, y) i (X, Y).",
                    "Punkty do przeliczenia — tylko w układzie pierwotnym.",
                ),
            ),
            HelpSection(
                "Wzory (biegun w środku ciężkości)",
                listOf(
                    "= X − X₀ = (x − x₀)·C + (y − y₀)·S",
                    "= Y − Y₀ = (y − y₀)·C − (x − x₀)·S",
                    "= C = k·cos α,   S = k·sin α",
                    "= k = √(C² + S²)  — skala,   α — kąt obrotu",
                    "x₀, y₀, X₀, Y₀ — środki ciężkości punktów dostosowania.",
                ),
            ),
            HelpSection(
                "Ocena",
                listOf(
                    "= V_X = X_obl − X,   V_Y = Y_obl − Y",
                    "= m₀ = √([V_X² + V_Y²] / (2n − 4))",
                    "Duża poprawka jednego punktu wskazuje na błąd jego współrzędnych — warto go wyłączyć i przeliczyć ponownie.",
                ),
            ),
            HelpSection("Szkic", listOf("Układ wtórny: punkty dostosowania, strzałki poprawek (powiększone) i przeliczone punkty.")),
            CONVENTIONS,
            sources("$GARGULA — transformacja Helmerta."),
        ),
    )
    CalculatorType.CIRCULAR_CURVE -> CalculatorHelp(
        "Łuk kołowy wpisany w załamanie trasy: elementy główne, współrzędne punktów PŁ, SŁ, KŁ, punkty pośrednie i miary do tyczenia biegunowego.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Punkt na stycznej wejściowej, wierzchołek W, punkt na stycznej wyjściowej, promień R, odstęp punktów pośrednich.",
                ),
            ),
            HelpSection(
                "Elementy główne",
                listOf(
                    "= α = A_W,K − A_P,W   — kąt zwrotu trasy",
                    "= T = R·tg(α/2)   — styczna",
                    "= Ł = R·α   — długość łuku (α w radianach)",
                    "= Z = R·(1/cos(α/2) − 1)   — odległość wierzchołka od SŁ",
                ),
            ),
            HelpSection(
                "Punkty pośrednie",
                listOf(
                    "= φ = l / R",
                    "= cięciwa z PŁ: c = 2R·sin(φ/2),  kąt stycznej z cięciwą φ/2",
                    "= rzędne od stycznej: x = R·sin φ,  y = R·(1 − cos φ)",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf("PŁ i KŁ w odległości T od wierzchołka; SŁ na dwusiecznej kąta w odległości Z od W; suma długości łuków częściowych równa Ł."),
            ),
            HelpSection("Szkic", listOf("Styczne (przerywane), łuk z punktami głównymi (pełne kółka) i pośrednimi (puste).")),
            CONVENTIONS,
            sources("$TRASY — tyczenie łuku kołowego.", "$JAGIELSKI, rozdz. 11 — tyczenie."),
        ),
    )
    CalculatorType.TRANSITION_CURVE -> CalculatorHelp(
        "Łuk kołowy z symetrycznymi krzywymi przejściowymi (klotoidami): punkty główne O1, P1, SŁ, P2, O2 i punkty pośrednie.",
        listOf(
            HelpSection(
                "Dane",
                listOf("Punkty na stycznych i wierzchołek W, promień łuku R, długość klotoidy L, odstęp punktów pośrednich."),
            ),
            HelpSection(
                "Klotoida",
                listOf(
                    "= A² = R·L   — parametr",
                    "= τ = L / (2R)   — kąt zwrotu stycznej w punkcie styku P",
                    "= x = l − l⁵/(40A⁴) + l⁹/(3456A⁸) − …",
                    "= y = l³/(6A²) − l⁷/(336A⁶) + …",
                    "= H = Y − R·(1 − cos τ)   — odsunięcie łuku",
                    "= X_S = X − R·sin τ   — odcięta środka okręgu",
                ),
            ),
            HelpSection(
                "Elementy trasy",
                listOf(
                    "= γ = α + 2τ   — kąt zwrotu trasy (α — kąt środkowy łuku kołowego)",
                    "= T_O = (R + H)·tg(γ/2) + X_S   — odległość W–O1 (W–O2)",
                    "= Ł = R·α   — długość łuku kołowego P1–P2",
                ),
            ),
            HelpSection(
                "Kontrola",
                listOf("Warunek α ≥ 0 (γ ≥ 2τ). Na styku P krzywizna klotoidy 1/R równa krzywiźnie łuku; współrzędne SŁ z obu klotoid są zgodne."),
            ),
            HelpSection("Szkic", listOf("Styczne, klotoidy O1–P1 i P2–O2, łuk P1–P2, punkty główne i pośrednie.")),
            CONVENTIONS,
            sources("$TRASY — trasa z symetrycznymi krzywymi przejściowymi."),
        ),
    )
    CalculatorType.EARTHWORKS -> CalculatorHelp(
        "Objętości wykopu i nasypu między powierzchnią terenu a powierzchnią projektową. Teren opisuje model TIN — " +
            "sieć trójkątów z triangulacji Delaunaya wybranych punktów z wysokością H.",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Punkty terenu z wysokością H (np. z niwelacji siatkowej, tachimetrii, GNSS). Obszar obliczenia to otoczka wypukła punktów.",
                    "Powierzchnia projektowa: poziom o zadanej wysokości, poziom zrównoważony albo płaszczyzna MNK.",
                    "Opcjonalnie maksymalny bok trójkąta — usuwa długie trójkąty na obrzeżach, gdy obszar nie jest wypukły.",
                ),
            ),
            HelpSection(
                "Wysokość robocza",
                listOf(
                    "= d = H_projekt − H_teren   (d > 0 — nasyp, d < 0 — wykop)",
                ),
            ),
            HelpSection(
                "Objętość w trójkącie",
                listOf(
                    "W trójkącie d zmienia się liniowo, więc objętość graniastosłupa jest ścisła:",
                    "= V = P·(d₁ + d₂ + d₃)/3",
                    "Trójkąt przecięty linią robót zerowych dzieli się na część przy wierzchołku o odmiennym znaku d₁ i resztę:",
                    "= V₁ = P·d₁³ / [3·(d₁ − d₂)·(d₁ − d₃)],   P₁ = P·d₁² / [(d₁ − d₂)·(d₁ − d₃)]",
                ),
            ),
            HelpSection(
                "Poziom zrównoważony",
                listOf(
                    "Wysokość, przy której wykop równa się nasypowi — średnia wysokość terenu ważona polami trójkątów:",
                    "= H₀ = Σ Pₜ·h̄ₜ / Σ Pₜ   (h̄ₜ — średnia wysokość wierzchołków trójkąta)",
                    "Płaszczyzna MNK: H = H₀ + e_x·(x − X₀) + e_y·(y − Y₀), dopasowana do punktów i przesunięta tak, by masy się bilansowały.",
                ),
            ),
            HelpSection(
                "Wynik",
                listOf(
                    "Wykop, nasyp, bilans (nasyp − wykop: dodatni — brakuje ziemi, ujemny — nadmiar), pola wykopu i nasypu, wysokości robocze w punktach.",
                    "Objętości są geometryczne — bez współczynników spulchnienia gruntu.",
                ),
            ),
            HelpSection("Szkic", listOf("Trójkąty modelu: czerwone — wykop, niebieskie — nasyp; linia przerywana — linia robót zerowych; przy punktach wysokości robocze.")),
            CONVENTIONS,
            sources("$JAGIELSKI — niwelacja powierzchniowa i obliczanie objętości mas ziemnych."),
        ),
    )
    CalculatorType.CONTOURS -> CalculatorHelp(
        "Warstwice — linie łączące punkty o tej samej wysokości — interpolowane liniowo w trójkątach modelu terenu (TIN).",
        listOf(
            HelpSection(
                "Dane",
                listOf(
                    "Punkty z wysokością H rozmieszczone na badanym terenie (pikiety w charakterystycznych miejscach: grzbiety, doliny, załomy).",
                    "Cięcie warstwic — odstęp wysokości, np. 0,5 m lub 1 m. Warstwice leżą na wielokrotnościach cięcia.",
                ),
            ),
            HelpSection(
                "Interpolacja",
                listOf(
                    "Na boku trójkąta między punktami o wysokościach H₁ < h < H₂ warstwica h przechodzi w miejscu:",
                    "= t = (h − H₁) / (H₂ − H₁),   P = P₁ + t·(P₂ − P₁)",
                    "Odcinki z sąsiednich trójkątów łączone są w ciągłe linie.",
                ),
            ),
            HelpSection(
                "Szkic",
                listOf(
                    "Co piąta warstwica (zasadnicza) grubsza i opisana wysokością; pozostałe cieńsze. Cienkie linie — trójkąty modelu, przy punktach wysokości H.",
                    "Warstwice są proste w trójkątach — jakość zależy od gęstości i rozmieszczenia punktów.",
                ),
            ),
            CONVENTIONS,
            sources("$JAGIELSKI — rzeźba terenu i warstwice, interpolacja warstwic."),
        ),
    )
}
