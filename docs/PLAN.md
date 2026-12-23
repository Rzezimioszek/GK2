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

- **Status:** propozycja
- **Źródło:** autor aplikacji, 23 grudnia 2026
- **Cel:** osobne narzędzie, które szybko znajduje działkę, budynek, jednostkę lub adres i pozwala do nich dojechać.

**Przebieg**
1. Wybór, czego szukamy: działka, budynek, obręb, gmina, powiat, województwo albo adres.
2. Wpisanie identyfikatora, nazwy lub adresu, albo użycie bieżącej pozycji („co tu jest?”).
3. Wynik: dane obiektu, położenie na mapie, współrzędne.
4. Akcje: **Nawiguj**, pokaż na mapie, kopiuj lub udostępnij, zapisz punkt w projekcie.

**Zakres**
- Działki, budynki i jednostki PRG z ULDK. Klient jest gotowy (`Uldk.kt`: wyszukiwanie po identyfikatorze i po współrzędnych), ale dziś dostępny tylko z mapy.
- Adresy z UUG (Usługa Uniwersalnego Geokodowania GUGiK): adres → współrzędne i współrzędne → najbliższy adres. Nowy klient i testy parsera.
- Narzędzie działa bez projektu, jak kalkulator naukowy. Układ projektu jest potrzebny dopiero przy zapisie punktu.
- Nawigacja przez systemowy odnośnik do współrzędnych WGS84: otwiera Google Maps lub inną zainstalowaną aplikację. Bez klucza API i opłat.
- Historia ostatnich wyszukiwań, tylko na urządzeniu.

**Ograniczenia**
- Wymaga internetu i działania usług GUGiK.
- Cel w środku działki może leżeć daleko od drogi, więc nawigacja może doprowadzić do złej strony. Dla działek kształtu L środek może wypaść poza granicą, dlatego potrzebny jest punkt na pewno leżący wewnątrz.

**Do ustalenia**
- Cel nawigacji do działki: punkt wewnątrz, najbliższy adres czy miejsce wskazane na mapie?
- Czy dla jednostek PRG nawigacja jest potrzebna, czy wystarczy pokazanie granic?
- Sprawdzić w dokumentacji UUG format odpowiedzi, układ współrzędnych i ewentualne limity.
- Przed wydaniem uzupełnić politykę prywatności i „Bezpieczeństwo danych”: wpisany adres lub pozycja trafia do UUG, a cel do wybranej aplikacji nawigacyjnej.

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

**Zakres 2.2.0:** *jeszcze nieustalony*
