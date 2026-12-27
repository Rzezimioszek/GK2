# GK2

GK2, czyli Geo Kalk 2 — aplikacja na Androida do obliczeń geodezyjnych w terenie, następca mojej starej apki Geo Kalk.

> **Trwa przebudowa (branch `rebuild`).** Stara wersja alpha leży w `legacy/` i pod tagiem `legacy-alpha-0.0.25` — służy tylko jako źródło do przenoszenia funkcji i nie jest budowana.

## Funkcje (docelowo)

- Projekty z własnymi ustawieniami jednostek kątowych (grady / stopnie / radiany) i precyzji.
- Baza punktów projektu (X, Y, H), import/eksport TXT/CSV/GeoJSON.
- Obliczenia: azymut i odległość, metoda biegunowa, domiary prostokątne, wcięcia (liniowe, kątowe, wstecz), pole powierzchni (Gauss), punkt na prostej, kąt z trzech punktów.
- Historia obliczeń możliwa do odtworzenia.

Konwencja polska: **X = Północ, Y = Wschód**.

## Struktura

| Moduł | Zawartość |
|---|---|
| `:app` | Aktywność, nawigacja (Navigation 3), ekrany w `feature/*` |
| `:core:geodesy` | Czysty Kotlin/JVM: cała matematyka geodezyjna + testy. Zero zależności od Androida. |
| `:core:data` | Room (schematy eksportowane do `core/data/schemas`), repozytoria, moduł Hilt |
| `:core:designsystem` | Motyw `GK2Theme`, kolory, typografia, wspólne komponenty |

Stos: Kotlin, Jetpack Compose + Material 3, Navigation 3, Hilt, Room, Coroutines/Flow. Wersje wszystkich zależności są w `gradle/libs.versions.toml`.

## Budowanie

Otwórz katalog główny repozytorium w Android Studio (nie `legacy/`). Z linii poleceń:

```bash
./gradlew assembleDebug        # APK debug (applicationId z sufiksem .debug)
./gradlew test                 # testy jednostkowe, w tym :core:geodesy
```

## Rdzeń obliczeniowy (`:core:geodesy`)

- `Angle` — kąt jako typ (wewnętrznie radiany); `Angle.grad(…)`, `Angle.deg(…)`, `valueIn(unit)`.
- `Coordinates(x, y)` — sama geometria, bez nazw i identyfikatorów.
- Każde obliczenie zwraca `GeodesyResult`: `Success(wynik)` albo `Failure(GeodesyError)` (np. `NO_INTERSECTION`, `DANGER_CIRCLE`).
- Funkcje: `azimuthAndDistance`, `horizontalAngle`, `polarPoint`, `polarPointFromReference`, `orthogonalPoint`, `lineOffsets`, `pointOnLine`, `orthogonalSurvey` (linia pomiarowa z miarą końcową), `lineIntersection`, `linearIntersection`, `angularIntersection`, `resection`, `openTraverse` (ciąg otwarty dwustronnie nawiązany, wyrównanie przybliżone), `polygonMeasures`.
- Wyrównanie (metoda pośrednicząca): `linearLeastSquares`, `weightedMean`, `adjustLevelingNetwork` (sieć niwelacyjna), `adjustNetwork` (sieć pozioma: kąty, kierunki z niewiadomą orientacyjną, azymuty, długości; punkty stałe lub częściowo stałe) z oceną dokładności i elipsą błędów (`errorEllipse`), `helmertTransformation`.
- Geodezja inżynieryjna: `polarStakeout` (miary biegunowe), `requiredSeriesCount`, `angularStakeoutShift`, `stakeoutCorrection` (poprawki trasowania), `circularCurve`, `Clothoid`/`clothoidElements`/`transitionCurve` (trasa z symetrycznymi klotoidami), `stationHeightFromBenchmark`/`gradeLineHeight`/`zenithAngleForHeight` (linia o zadanym spadku), `fitPlane` i `gridEarthworks` (niwelacja siatkowa, bilans mas).
- Układy państwowe: `CoordinateSystem` — PL-2000 strefy 5–8 (EPSG 2176–2179) i PL-1992 (EPSG 2180), przeliczenie ↔ WGS84 (szeregi Krügera 6. rzędu, zgodność z PROJ do 0,1 mm), wykrywanie układu ze współrzędnych. ETRF2000 utożsamiony z WGS84 (różnica < 1 m — do mapy, nie do transformacji między realizacjami).
- Konwencje: azymuty i kąty w prawo od Północy; domiar i strona (`Side`) liczone patrząc z A na B, dodatni domiar = w prawo.
- Testy obejmują przykłady liczbowe z podręcznika A. Jagielski, „Geodezja I” (rozdz. 8: tab. 8.2, rys. 8.15) oraz porównanie z jego wzorami w symbolice Hausbrandta, a także przykłady ze skryptu T. Gargula „Rachunek wyrównawczy. Przykłady opracowania ćwiczeń” (2005) — rozbieżności z wydrukiem są opisane w testach.

## Warstwa danych (`:core:data`)

- Baza Room `gk2.db`, wersja 2: `projects`, `points` (nr punktu unikalny w projekcie, X/Y/H, kod, punkt osnowy, pochodzenie), `calculations` (historia). Usunięcie projektu usuwa kaskadowo jego punkty i historię.
- `PointRepository`: dodawanie/edycja z walidacją (`PointError`), sortowanie naturalne numerów (P2 < P10), zapis wielu punktów w jednej transakcji, import i eksport.
- Import `PointTextParser`: „nr X Y [H] [kod]” (lub „nr Y X H”), separatory: spacje, tabulator, średnik, przecinek; przecinek dziesiętny, komentarze `#`/`//`, nagłówek. Błędne linie nie przerywają importu — trafiają do raportu z numerem linii. Konflikt nazw: pomiń albo nadpisz.
- Eksport: TXT (format „nr X Y H kod”), CSV (średniki, przecinek dziesiętny — polski Excel), GeoJSON (współrzędne płaskie jako [Y, X, H], opcjonalnie `crs` z kodem EPSG; przeliczenie na WGS84 — faza 5).
- `CalculationRepository`: obliczenie (`CalculationInput` — typy: azymut i odległość, biegunowa, domiary, wcięcia, wcięcie wstecz, pole, ciąg) jest liczone, zapisywane razem z wynikami i wyznaczonymi punktami w jednej transakcji. Wejście przechowuje kopie współrzędnych użytych punktów, więc `verify()` odtwarza wynik nawet po zmianie lub usunięciu punktu.
- Testy na JVM (Robolectric): repozytoria, kaskady, migracja 1→2 (`MigrationTest`), parser i eksport, format JSON.

## Interfejs (`:app`)

- Projekt: karty Punkty / Obliczenia / Szkic / Historia (telefon — dolny pasek, ekran ≥ 600 dp — pasek boczny), ustawienia projektu (nazwa, jednostka kątów, dokładność).
- Punkty: wyszukiwarka (numer, kod), edytor w arkuszu dolnym, import TXT/CSV (systemowy wybór pliku, kodowanie UTF-8 lub Windows-1250; separatory spacja/tabulator/średnik/przecinek, przecinek dziesiętny, pola w cudzysłowach, nagłówek z nazwami kolumn w dowolnej kolejności, np. „Nazwa;Y;X;Z;Opis”; podgląd przed importem i raport błędnych linii), eksport TXT/CSV/GeoJSON/DXF — zapis pliku lub udostępnienie.
- DXF (`core/data/io/Dxf.kt`): R12, Windows-1250, osie X = wschód, Y = północ, Z = H; osobne warstwy na punkty, osnowę, numery, wysokości, kody, wieloboki (z obliczeń pola) i najnowsze zapisane warstwice; wysokość opisów z wybranej skali.
- Obliczenia: wspólny `CalculatorScaffold` — formularz, wynik liczony na bieżąco, zapis punktów i wpisu w historii; na szerokim ekranie formularz i wynik obok siebie. Kąty w jednostce projektu, także zapisem „54 26 55” (° ′ ″) i „245 57 20” (g c cc).
- Wyrównanie i tyczenie: wyrównanie sieci poziomej (kąty, kierunki, długości, azymuty; dokładność i elipsy błędów), sieć niwelacyjna (wysokości zapisywane jako H punktów), transformacja Helmerta, łuk kołowy i łuk z klotoidami (punkty główne, pośrednie co zadany krok, miary tyczenia biegunowego).
- Dziennik niwelacji (`LevelingLogInput`, `LevelingDraft`): odczyty wstecz, pośrednie i w przód w mm lub m, opcjonalnie dwa pomiary na stanowisku, odchyłka ciągu względem k·√L; wpisywany dziennik zapisuje się na bieżąco osobno dla każdego projektu.
- Dojście do punktu (`feature/guide`): strzałka, odległość i azymut z GPS i kompasu telefonu (z deklinacją i zbieżnością południków) do punktu projektu albo celu z Lokalizatora.
- Historia: dane wejściowe i wyniki zapisu, „Przelicz ponownie” (kontrola zapisu), usuwanie; eksport wyników całej historii (ikona na pasku) lub jednego obliczenia do CSV (obliczenie;data;sekcja;pozycja;wartość, przecinek dziesiętny) i PDF (raport A4: opis metody, dane, wyniki, szkic) — zapis pliku lub udostępnienie.
- Objaśnienia i szkice wyników: każde obliczenie ma kartę objaśnienia (ikona ⓘ w kalkulatorze, przycisk w historii) — dane, wzory, konwencje znaków, kontrole, źródła — oraz szkic dopasowany do rodzaju obliczenia pod wynikiem (np. łuki kątów we wcięciach, spodki i rzędne domiarów, boki nawiązania ciągu, elipsy błędów sieci w powiększeniu, schemat sieci niwelacyjnej, styczne i punkty łuku), z widokiem pełnoekranowym i przybliżaniem (`feature/calc/help`, `feature/calc/sketch`).
- Szkic: punkty w układzie X = północ w górę, przesuwanie i powiększanie, podziałka.

## Mapa

- Karta Mapa w projekcie z ustawionym układem (PL-2000/PL-1992): punkty z etykietami na podkładzie OpenFreeMap (dane © OpenStreetMap) lub ortofotomapie GUGiK, nakładka działek ewidencyjnych (KIEG, GUGiK), karta punktu z X/Y i φ/λ. Silnik: MapLibre Android, bez kluczy API.
- Lokalizacja telefonu (zgoda pytana dopiero po dotknięciu przycisku): pozycja z dokładnością GPS przeliczona do układu projektu, zapis jako punkt (z kodem „GPS ±n m”); poza zasięgiem układu pokazywane są tylko φ/λ.
- Punkty spoza Polski w układzie projektu (np. po transformacji do innego układu) są pomijane na mapie z ostrzeżeniem.
- ULDK (GUGiK): wyszukiwanie działek (identyfikator lub „obręb numer”), budynków i jednostek PRG, identyfikacja obiektu po długim przytrzymaniu mapy, przyciąganie do punktu załamania granicy, obrys na mapie, pole z geometrii i zapis punktów załamania do projektu (`core/data/uldk`).
- Lokalizator (`feature/locator`, z projektem lub bez): adresy z UUG, działki, budynki i jednostki z ULDK, „co tu jest?” z pozycji telefonu, cel wskazany na mapie, nawigacja w Google Maps lub innej aplikacji, zapis punktu, historia. Gminy i powiaty także po nazwie miejscowości.
- Adresy usług w `feature/map/MapStyles.kt` (`MapSources`). Mapa wymaga internetu; reszta aplikacji działa offline.
- Eksport GeoJSON w projekcie z układem: WGS84 zgodnie z RFC 7946 (+ oryginalne X/Y i EPSG we właściwościach).

## Projekt przykładowy

Przycisk „Projekt przykładowy” na liście projektów tworzy (raz) projekt w Ryczowie (PL-2000/7): osnowa O1–O4 z wysokościami, granica działki 844/34 z ULDK (pole 0,0256 ha jak w KW) i po jednym obliczeniu każdego głównego typu w historii (`core/data/demo`).

## Publikacja

Wydanie w Sklepie Play (klucz przesyłania, `./gradlew :app:bundleRelease`, teksty, grafiki, polityka prywatności): [docs/play-store](docs/play-store/README.md).

## CI

GitHub Actions (`.github/workflows/ci.yml`): testy wszystkich modułów oraz build debug i release przy każdym pushu na `main`/`master`/`rebuild` i przy pull requestach; APK debug jako artefakt.

## Zasady

- Nowe obliczenia trafiają do `:core:geodesy` razem z testami.
- Kolory definiujemy tylko w `core/designsystem` — ekrany używają `MaterialTheme.colorScheme`.
- Zmiana schematu bazy = nowa wersja + migracja. Bez `fallbackToDestructiveMigration`.

Aplikacja powstała w podejściu vibecodowym z ręcznymi poprawkami.
