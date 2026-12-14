package com.wordpress.swiateklukasz.gk2.feature.calc

/** Dostępne kalkulatory (kolejność = kolejność na liście). */
enum class CalculatorType(val title: String, val description: String) {
    INVERSE("Azymut i odległość", "Zadanie odwrotne między dwoma punktami"),
    POLAR("Metoda biegunowa", "Punkty z kąta i odległości ze stanowiska z nawiązaniem"),
    ORTHOGONAL("Domiary prostokątne", "Punkty z bieżącej i domiaru, opcjonalnie z miarą końcową linii"),
    LINEAR_INTERSECTION("Wcięcie liniowe", "Punkt z odległości od dwóch punktów"),
    ANGULAR_INTERSECTION("Wcięcie kątowe w przód", "Punkt z kątów na dwóch punktach bazy"),
    RESECTION("Wcięcie wstecz", "Stanowisko z kątów do trzech punktów"),
    AREA("Pole powierzchni", "Pole i obwód wieloboku metodą Gaussa"),
    TRAVERSE("Ciąg poligonowy", "Ciąg otwarty dwustronnie nawiązany, wyrównanie przybliżone"),
}
