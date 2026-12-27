package com.wordpress.swiateklukasz.gk2.feature.calc

/** Grupy kalkulatorów na liście. */
enum class CalculatorGroup(val title: String) {
    BASIC("Podstawowe"),
    LEVELING("Niwelacja"),
    ADJUSTMENT("Wyrównanie i transformacja"),
    ROUTES("Tyczenie tras"),
    TERRAIN("Rzeźba terenu i masy ziemne"),
}

/** Dostępne kalkulatory (kolejność = kolejność na liście). */
enum class CalculatorType(val title: String, val description: String, val group: CalculatorGroup = CalculatorGroup.BASIC) {
    INVERSE("Azymut i odległość", "Zadanie odwrotne między dwoma punktami"),
    POLAR("Metoda biegunowa", "Punkty z kąta i odległości ze stanowiska z nawiązaniem"),
    ORTHOGONAL("Domiary prostokątne", "Punkty z bieżącej i domiaru, opcjonalnie z miarą końcową linii"),
    LINEAR_INTERSECTION("Wcięcie liniowe", "Punkt z odległości od dwóch punktów"),
    ANGULAR_INTERSECTION("Wcięcie kątowe w przód", "Punkt z kątów na dwóch punktach bazy"),
    RESECTION("Wcięcie wstecz", "Stanowisko z kątów do trzech punktów"),
    AREA("Pole powierzchni", "Pole i obwód wieloboku metodą Gaussa"),
    TRAVERSE("Ciąg poligonowy", "Ciąg otwarty dwustronnie nawiązany, wyrównanie przybliżone"),
    NETWORK(
        "Wyrównanie sieci poziomej",
        "Kąty, kierunki, długości, azymuty — metoda najmniejszych kwadratów z oceną dokładności",
        CalculatorGroup.ADJUSTMENT,
    ),
    LEVELING_LOG(
        "Dziennik niwelacji",
        "Odczyty wstecz, pośrednie i w przód; kontrola na stanowisku, odchyłka ciągu, wysokości punktów",
        CalculatorGroup.LEVELING,
    ),
    LEVELING("Sieć niwelacyjna", "Wyrównanie przewyższeń, wysokości zapisywane do punktów", CalculatorGroup.LEVELING),
    TRANSFORMATION(
        "Transformacja Helmerta",
        "Przeliczenie punktów do innego układu z ≥ 2 punktów dostosowania",
        CalculatorGroup.ADJUSTMENT,
    ),
    CIRCULAR_CURVE("Łuk kołowy", "Punkty główne, pośrednie i miary tyczenia biegunowego", CalculatorGroup.ROUTES),
    TRANSITION_CURVE(
        "Łuk z klotoidami",
        "Symetryczne krzywe przejściowe: O1, P1, SŁ, P2, O2 i punkty pośrednie",
        CalculatorGroup.ROUTES,
    ),
    EARTHWORKS(
        "Masy ziemne",
        "Wykop i nasyp z modelu terenu (TIN) do poziomu, poziomu zrównoważonego lub płaszczyzny",
        CalculatorGroup.TERRAIN,
    ),
    CONTOURS("Warstwice", "Szkic warstwic z wybranych punktów z wysokością H", CalculatorGroup.TERRAIN),
}
