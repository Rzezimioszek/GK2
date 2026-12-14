package com.wordpress.swiateklukasz.gk2.ui

import com.wordpress.swiateklukasz.gk2.core.data.io.ParseIssueReason
import com.wordpress.swiateklukasz.gk2.core.data.model.PointError
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError

/** Komunikaty dla użytkownika — jedyne miejsce, gdzie błędy rdzenia zamieniają się w tekst. */
fun GeodesyError.message(): String = when (this) {
    GeodesyError.COINCIDENT_POINTS -> "Punkty, które powinny być różne, pokrywają się."
    GeodesyError.INVALID_DISTANCE -> "Odległość musi być liczbą dodatnią."
    GeodesyError.INVALID_ANGLES -> "Kąty nie tworzą trójkąta (suma musi być mniejsza niż 200g / 180°)."
    GeodesyError.NO_INTERSECTION -> "Okręgi się nie przecinają — sprawdź odległości."
    GeodesyError.COLLINEAR_POINTS -> "Punkty leżą na jednej prostej — zadanie nie ma jednoznacznego rozwiązania."
    GeodesyError.DANGER_CIRCLE -> "Stanowisko leży na kole niebezpiecznym — wynik nieoznaczony. Wybierz inne punkty."
    GeodesyError.NOT_ENOUGH_POINTS -> "Za mało punktów lub obserwacji."
    GeodesyError.PARALLEL_LINES -> "Proste są równoległe."
    GeodesyError.OBSERVATION_COUNT_MISMATCH -> "Liczba obserwacji nie pasuje (kątów musi być o jeden więcej niż boków)."
    GeodesyError.INVALID_WEIGHT -> "Błąd średni lub waga musi być liczbą dodatnią."
    GeodesyError.SINGULAR_SYSTEM -> "Układ równań jest osobliwy — brak nawiązania lub za mało obserwacji."
    GeodesyError.NOT_CONVERGED -> "Wyrównanie się nie zbiega — sprawdź obserwacje i współrzędne przybliżone."
    GeodesyError.CURVE_DOES_NOT_FIT -> "Krzywe nie mieszczą się w kącie zwrotu trasy."
    GeodesyError.UNKNOWN_POINT -> "Brak punktu użytego w obserwacjach."
}

fun PointError.message(): String = when (this) {
    PointError.EMPTY_NAME -> "Podaj numer punktu."
    PointError.INVALID_NAME -> "Numer punktu nie może zawierać spacji ani średnika."
    PointError.DUPLICATE_NAME -> "Punkt o tym numerze już istnieje w projekcie."
    PointError.INVALID_COORDINATE -> "Współrzędne muszą być liczbami."
    PointError.NOT_FOUND -> "Punkt nie istnieje (mógł zostać usunięty)."
}

fun ParseIssueReason.message(): String = when (this) {
    ParseIssueReason.TOO_FEW_COLUMNS -> "za mało kolumn (potrzebne: nr X Y)"
    ParseIssueReason.INVALID_NUMBER -> "współrzędna nie jest liczbą"
    ParseIssueReason.DUPLICATE_NAME -> "numer powtórzony w pliku"
    ParseIssueReason.INVALID_NAME -> "niepoprawny numer punktu"
}
