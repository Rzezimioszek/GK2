# Odpowiedzi do formularzy w Konsoli Play

Stan dla wersji 2.1.0 (bez zmian względem 2.0.0 — pomiar GNSS przetwarza pozycję tylko na urządzeniu). Przy zmianie funkcji (np. dodaniu analityki) odpowiedzi trzeba zaktualizować.

## Zmiana potrzebna przy wydaniu 2.2.0

Lokalizator („Co tu jest?”) wysyła położenie telefonu do usług GUGiK, więc odpowiedź „Nie” poniżej
przestaje być właściwa. Przed wysłaniem 2.2.0 zaznacz w formularzu:

- **Lokalizacja → Dokładna lokalizacja** (oraz przybliżona): *zbierana*, *nieudostępniana*
  (przekazanie następuje na wyraźne działanie użytkownika), *przetwarzana tymczasowo*,
  *opcjonalna*, cel: *funkcje aplikacji*.
- W tym samym czasie opublikuj zaktualizowaną politykę prywatności.

## Bezpieczeństwo danych (Data safety)

| Pytanie | Odpowiedź |
|---|---|
| Czy aplikacja zbiera lub udostępnia wymagane typy danych użytkownika? | **Nie** |
| Czy wszystkie dane są szyfrowane podczas przesyłania? | Tak — połączenia z usługami map i ULDK używają HTTPS |
| Czy użytkownik może poprosić o usunięcie danych? | Nie dotyczy (dane nie są zbierane); dane lokalne usuwa się w aplikacji lub przez odinstalowanie |

Uzasadnienie „Nie”: dane projektów i lokalizacja zostają na urządzeniu. Według zasad Google dane
przetwarzane wyłącznie na urządzeniu nie są „zbierane”. Zapytania do usług map i ULDK dotyczą
oglądanego obszaru lub wpisanej działki (nie pozycji telefonu) i nie zawierają identyfikatorów
użytkownika. Jeśli zdecydujesz, że współrzędne wskazanego na mapie miejsca wysyłane do ULDK
traktujesz jako lokalizację, zaznacz: *Lokalizacja → przybliżona*, *zbierana*, *nieudostępniana*,
*przetwarzana tymczasowo*, cel: *funkcje aplikacji*, *opcjonalne*.

## Uprawnienia

- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` — pozycja na mapie, punkt z GPS i narzędzie Pomiar GNSS
  (pozycja, satelity, NMEA — wszystko lokalnie); zgoda pytana dopiero
  przy użyciu, tylko na pierwszym planie (brak lokalizacji w tle — deklaracja nie jest potrzebna).
- `INTERNET`, `ACCESS_NETWORK_STATE` — podkłady mapy i ULDK; `ACCESS_WIFI_STATE` — dodaje biblioteka MapLibre (stan sieci dla pobierania kafli). Żadne z nich nie wymaga zgody użytkownika.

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
