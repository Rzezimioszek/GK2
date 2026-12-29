# Plan rozwoju GK²

Lista pomysłów, zgłoszeń i błędów zbieranych po wydaniu 2.1.0. Wpis na liście **nie oznacza decyzji o realizacji**. Zakres wersji 2.2.0 ustalimy podczas przeglądu tego pliku, a reszta zostanie na później.

**Statusy:** `propozycja` → `wybrane do X.Y.Z` → `zrobione w X.Y.Z`, albo `na później` / `odrzucone` (z krótkim powodem).

## Błędy

Błędy blokujące pracę lub dające złe wyniki poprawiamy od razu w wersji 2.1.x, bez czekania na 2.2.0.

| Nr | Data | Opis i kroki do powtórzenia | Wersja, telefon | Status |
|---|---|---|---|---|
| | | *(brak zgłoszeń)* | | |

## Kandydaci do 2.2.0

### F1. Import skanu i objętość hałdy

- **Status:** propozycja
- **Źródło:** komentarz pod postem dla geodetów, grudzień 2026 („policzyć masę z danych z LiDAR-u iPhone'a”, dokładność „pi razy drzwi”)
- **Cel:** szybka, przybliżona objętość małej hałdy lub wykopu ze skanu zrobionego w innej aplikacji.

**Przebieg**
1. Skan w zewnętrznej aplikacji (np. Polycam, Scaniverse, 3d Scanner App) i eksport do pliku.
2. Wczytanie pliku w GK².
3. Wskazanie podstawy hałdy.
4. Wynik: objętość, pole podstawy, największa wysokość, szkic; zapis w historii i eksport jak w innych obliczeniach.

**Zakres**
- Import PLY (tekstowy i binarny), OBJ i XYZ.
- Wybór osi pionowej (część programów zapisuje Y w górę) i jednostki.
- Przerzedzanie chmury do siatki. Skan może mieć setki tysięcy punktów, a obecna triangulacja jest przewidziana dla punktów z pomiaru.
- Podstawa: stały poziom albo płaszczyzna dopasowana do punktów na obrzeżu hałdy.
- Objętość liczona istniejącym modelem terenu (`Terrain.kt`).

**Ograniczenia**
- LiDAR w iPhonie sięga ok. 5 m, więc metoda nadaje się do małych obiektów, które można obejść.
- Skan ma układ lokalny: wystarcza do objętości, nie do położenia na mapie.
- Model terenu ma jedną wysokość w punkcie, więc nawisy nie będą odwzorowane.

**Do ustalenia**
- Z jakich aplikacji i formatów korzystają użytkownicy? (pytanie w propozycji odpowiedzi na komentarz)
- Skąd wziąć przykładowe skany do testów, najlepiej obiektu o znanej objętości?
- Czy potrzebny jest też LAS/LAZ?

### F2. Lokalizator: działki, budynki, jednostki PRG i adresy z nawigacją

- **Status:** wybrane do 2.2.0, gotowe w kodzie (23 grudnia 2026)
- **Źródło:** autor aplikacji
- **Dostęp:** ikona lupy na liście projektów oraz Obliczenia → Narzędzia → Lokalizator.

**Zrobione**
- Adresy (UUG), działki, budynki, obręby, gminy, powiaty i województwa (ULDK).
- „Co tu jest?” z pozycji telefonu, historia ostatnich 20 wyszukiwań, działanie bez projektu.
- Cel nawigacji: środek działki (zawsze wewnątrz granic), najbliższy adres do 100 m albo miejsce wskazane na mapie. Dla gminy, powiatu i województwa tylko miejsce wskazane.
- Nawigacja w Google Maps lub innej aplikacji, kopiowanie, udostępnianie, zapis punktu w projekcie.

**Znane ograniczenia**
- UUG nie rozpoznaje miejscowości bez polskich znaków i zwraca najwyżej 15 adresów.
- ULDK nie szuka gmin i powiatów po nazwie, dlatego podaje się leżącą w nich miejscowość.

### F3. Eksport DXF

- **Status:** wybrane do 2.2.0, gotowe w kodzie (27 grudnia 2026), działanie potwierdzone przez autora 28 grudnia 2026
- **Dostęp:** Punkty → menu → Eksport → DXF.
- **Zrobione:** punkty i osnowa z numerami, wysokościami i kodami, wieloboki z obliczeń pola, najnowsze zapisane warstwice; osobne warstwy, wielkość opisów dla skali 1:250–1:2000.
- **Sprawdzone:** odczyt w GDAL. **Do sprawdzenia:** AutoCAD, C-Geo lub inny program CAD.

### F4. Dojście do punktu

- **Status:** wybrane do 2.2.0, gotowe w kodzie (27 grudnia 2026), działanie potwierdzone przez autora 28 grudnia 2026
- **Dostęp:** Obliczenia → Narzędzia, edycja punktu, karta punktu na mapie, Lokalizator → „Dojdź pieszo”.
- **Zrobione:** strzałka z kompasu, odległość, azymut, ΔX/ΔY, promień poszukiwań według dokładności pozycji.
- **Do sprawdzenia:** kompas i strzałka na prawdziwym telefonie w terenie.

### F5. Dziennik niwelacji

- **Status:** wybrane do 2.2.0, gotowe w kodzie (27 grudnia 2026), działanie potwierdzone przez autora 28 grudnia 2026
- **Dostęp:** Obliczenia → Niwelacja → Dziennik niwelacji.
- **Zrobione:** odczyty wstecz, pośrednie i w przód (mm lub m), dwa pomiary na stanowisku z kontrolą, odchyłka i jej rozrzucenie, dopuszczalna k·√L, zapis H do punktów, profil, automatyczny zapis wpisywanych danych.
- **Do potwierdzenia:** domyślne wartości dopuszczalne (k = 20 mm, 4 mm na stanowisku).

### Przed wydaniem 2.2.0

- Opublikować zaktualizowaną politykę prywatności (treść gotowa w `docs/play-store`, zmienić datę obowiązywania).
- Zmienić odpowiedzi „Bezpieczeństwo danych”: dochodzi dokładna lokalizacja.
- Uzupełnić opis w sklepie, zrzuty i tekst „Co nowego”.

## Na później i do rozważenia

### P1. Wersja na iOS

- **Status:** propozycja, zależy od liczby chętnych
- **Źródło:** komentarz pod postem dla geodetów, grudzień 2026
- **Kod:** `core/geodesy` to czysty Kotlin i przeniesie się najłatwiej. Baza (Room) i ekrany (Compose Multiplatform) wymagają przeróbek, w tym zastąpienia Hilta. GNSS, mapa, pliki i PDF będą częściowo pisane od nowa.
- **Koszty:** konto Apple Developer (99 USD rocznie), Mac lub macOS w chmurze, iPhone do testów.
- **Ograniczenie:** iOS nie udostępnia aplikacjom listy satelitów ani DOP.

### P2. Skanowanie LiDAR-em bezpośrednio w aplikacji

- **Status:** propozycja, wymaga P1
- Na Androidzie możliwe byłoby skanowanie przez ARCore, ale większość telefonów nie ma LiDAR-u i wynik byłby mniej pewny.

### Pomysły narzędzi (grudzień 2026)

Status wszystkich: propozycja. Nakład to wstępna ocena.

| Nr | Pomysł | Dla kogo | Nakład | Uwagi |
|---|---|---|---|---|
| P3 | Podział działki: odcięcie zadanego pola linią równoległą lub przez wskazany punkt | geodeci, studenci | średni | |
| P4 | Przelicznik współrzędnych bez projektu: PL-2000, PL-1992, WGS84 | wszyscy | mały | |
| P5 | Tachimetria: dziennik z kątem pionowym i wysokościami instrumentu oraz lustra, wynik X, Y, H | geodeci, studenci | średni | |
| P6 | Warstwy na mapie: uzbrojenie terenu i osnowa z usług GUGiK | geodeci, projektanci | średni | sprawdzić dostępność i kompletność danych w powiatach |
| P7 | Wysokość terenu i profil z numerycznego modelu GUGiK | projektanci, budowlańcy | średni | wymaga internetu |
| P8 | Zdjęcia i notatki przy punkcie, opis położenia w PDF | geodeci | średni | |
| P9 | Zewnętrzny odbiornik RTK przez Bluetooth | geodeci | duży | konieczne testy na sprzęcie |
| P10 | Tryb nauki: losowe zadania ze sprawdzaniem i rozwiązaniem krok po kroku | uczniowie, studenci | duży | powód, by szkoły polecały aplikację |

## Nowe pomysły i opinie

Krótko, bez nazwisk autorów. Przy przeglądzie przenosimy wpisy do sekcji wyżej.

| Data | Skąd | Pomysł lub uwaga | Ile osób |
|---|---|---|---|
| | | | |

## Przegląd przed 2.2.0

1. Uzupełnić listę o opinie ze sklepu Play, komentarze i awarie z Play Console (Android vitals).
2. Dla każdej pozycji ocenić przydatność, nakład pracy i ryzyko.
3. Zdecydować: 2.2.0, na później albo odrzucone, i zmienić status.
4. Zapisać ustalony zakres poniżej.

**Zakres 2.2.0** („znajdź, zmierz, przekaż dalej”): F2, F3, F4, F5 — gotowe w kodzie. F1 (import skanu): bez decyzji.
