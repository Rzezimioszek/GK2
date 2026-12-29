# Odpowiedzi do formularzy w Konsoli Play

Stan dla wersji 2.2.0. **Odpowiedzi zmieniły się względem 2.1.0**: Lokalizator („Co tu jest?”) wysyła
położenie telefonu do usług GUGiK. Przy zmianie funkcji (np. dodaniu analityki) odpowiedzi trzeba zaktualizować.

## Bezpieczeństwo danych (Data safety)

| Pytanie | Odpowiedź |
|---|---|
| Czy aplikacja zbiera lub udostępnia wymagane typy danych użytkownika? | **Tak** (do wersji 2.1.0: nie) |
| Czy wszystkie dane są szyfrowane podczas przesyłania? | Tak — połączenia z usługami map, ULDK i UUG używają HTTPS |
| Tworzenie konta | Aplikacja nie umożliwia tworzenia kont |
| Czy użytkownik może poprosić o usunięcie danych? | Nie — wydawca nie przechowuje żadnych danych; dane lokalne usuwa się w aplikacji lub przez odinstalowanie |

Typy danych — zaznacz tylko **Lokalizacja → Przybliżona lokalizacja** i **Dokładna lokalizacja**, dla obu:

| Pytanie | Odpowiedź |
|---|---|
| Zbierane czy udostępniane? | **Zbierane**; nie „udostępniane” (przekazanie następuje na wyraźne działanie użytkownika) |
| Przetwarzane tymczasowo (efemerycznie)? | **Tak** |
| Wymagane czy opcjonalne? | **Opcjonalne** — użytkownik decyduje |
| Cel | **Funkcje aplikacji** |

Uzasadnienie: dane projektów, pomiar GNSS i dojście do punktu są przetwarzane wyłącznie na urządzeniu.
Położenie telefonu opuszcza je tylko po użyciu „Co tu jest?”, bez identyfikatorów użytkownika.

## Uprawnienia

- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` — pozycja na mapie, punkt z GPS, Pomiar GNSS
  i Dojście do punktu (lokalnie) oraz „Co tu jest?” w Lokalizatorze (pozycja wysyłana do GUGiK); zgoda pytana dopiero
  przy użyciu, tylko na pierwszym planie (brak lokalizacji w tle — deklaracja nie jest potrzebna).
- `INTERNET`, `ACCESS_NETWORK_STATE` — podkłady mapy, ULDK i UUG; `ACCESS_WIFI_STATE` — dodaje biblioteka MapLibre (stan sieci dla pobierania kafli). Żadne z nich nie wymaga zgody użytkownika.

## Ocena treści (kwestionariusz IARC)

Kategoria: **Narzędzia / inne**. Na wszystkie pytania o przemoc, seks, wulgaryzmy, substancje,
hazard: **nie**. Interakcja użytkowników / udostępnianie treści między użytkownikami: **nie**.
Udostępnianie lokalizacji innym użytkownikom: **nie**. Zakupy cyfrowe: **nie**.
Oczekiwany wynik: PEGI 3 / Dla wszystkich.

## Grupa docelowa

Wiek: **18 lat i więcej** (narzędzie zawodowe/studenckie). Aplikacja nie jest atrakcyjna dla dzieci.

## Pozostałe deklaracje

- Reklamy: **nie**
- Dostęp do aplikacji: **wszystkie funkcje dostępne bez logowania**
- Aplikacja informacyjna/rządowa: **nie** (korzysta z publicznych usług GUGiK, ale nie jest aplikacją urzędu)
- Identyfikator wyświetlania reklam (AD_ID): **nie używa**
