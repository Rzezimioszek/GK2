# Publikacja w Sklepie Google Play — instrukcja

GK² Geodezyjny Kalkulator **2.0.0** (versionCode 200), identyfikator **`io.github.rzezimioszek.gk2`**.
Identyfikatora nie można zmienić po pierwszej publikacji.

## Materiały w tym katalogu

| Plik | Do czego |
|---|---|
| [opis-w-sklepie.md](opis-w-sklepie.md) | Nazwa, krótki i pełny opis, kategoria, „Co nowego” |
| [polityka-prywatnosci.md](polityka-prywatnosci.md) | Polityka prywatności — opublikowana: https://rzezimioszek.github.io/GK2/polityka-prywatnosci.html |
| [bezpieczenstwo-danych.md](bezpieczenstwo-danych.md) | Odpowiedzi: bezpieczeństwo danych, ocena treści, grupa docelowa, uprawnienia |
| `grafiki/icon-512.png` | Ikona 512 × 512 |
| `grafiki/feature-1024x500.png` | Grafika promocyjna 1024 × 500 |
| `grafiki/zrzuty/*.png` | 7 zrzutów ekranu telefonu 1080 × 2160 |

---

## Krok 1. Klucz przesyłania (jednorazowo)

```bash
./tools/utworz-klucz.sh
```

Skrypt pyta o nazwę wydawcy i hasło (niewidoczne), tworzy `~/klucze/gk2-upload.jks`
(RSA 4096, ważny 10 000 dni, alias `gk2-upload`) i `keystore.properties` w katalogu repozytorium
(oba pliki tylko do odczytu dla właściciela; `*.jks` i `keystore.properties` są w `.gitignore`).

**Kopia zapasowa:** plik `~/klucze/gk2-upload.jks` na nośnik zewnętrzny, hasło do menedżera haseł.
Utratę klucza przesyłania można naprawić tylko wnioskiem o reset w Konsoli Play (trwa kilka dni).

Na CI zamiast pliku `keystore.properties`: zmienne `GK2_KEYSTORE_FILE`, `GK2_KEYSTORE_PASSWORD`,
`GK2_KEY_ALIAS`, `GK2_KEY_PASSWORD`.

## Krok 2. Zbudowanie i sprawdzenie pakietu

```bash
./gradlew test :app:bundleRelease
```

Wynik: `app/build/outputs/bundle/release/app-release.aab`. Sprawdzenie podpisu:

```bash
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
```

(właściciel = nazwa podana przy tworzeniu klucza). Kopia gotowego pakietu z numerem wersji trafia też do
`release/GK2-2.0.0-200.aab` (katalog poza repozytorium — w `.gitignore`).

Przed każdym kolejnym wydaniem zwiększ `versionCode` i `versionName` w `app/build.gradle.kts`.

## Krok 3. Konto i aplikacja w Konsoli Play

1. Konto deweloperskie: <https://play.google.com/console/signup> (opłata jednorazowa 25 USD,
   weryfikacja tożsamości). Konto **osobiste** utworzone po listopadzie 2023 musi przed produkcją
   przejść test zamknięty (krok 6).
2. **Utwórz aplikację**: nazwa „GK² Geodezyjny Kalkulator”, język domyślny **polski (pl-PL)**,
   typ **aplikacja**, **bezpłatna**; zaakceptuj zasady programu i przepisy eksportowe USA.

## Krok 4. Konfiguracja aplikacji (Panel → „Skonfiguruj aplikację”)

| Sekcja | Co wpisać |
|---|---|
| Polityka prywatności | `https://rzezimioszek.github.io/GK2/polityka-prywatnosci.html` |
| Dostęp do aplikacji | Wszystkie funkcje dostępne bez ograniczeń |
| Reklamy | Nie zawiera reklam |
| Ocena treści | Kwestionariusz IARC wg [bezpieczenstwo-danych.md](bezpieczenstwo-danych.md) |
| Grupa docelowa | 18+ |
| Bezpieczeństwo danych | wg [bezpieczenstwo-danych.md](bezpieczenstwo-danych.md) |
| Aplikacje rządowe | Nie |
| Usługi finansowe, zdrowie | Nie dotyczy |
| Identyfikator wyświetlania reklam | Nie używa |
| Kategoria i dane kontaktowe | Narzędzia; e-mail kontaktowy (publiczny w sklepie) |

**Polityka prywatności na GitHub Pages:** strona jest w gałęzi `gh-pages` repozytorium GK2
(pliki HTML wygenerowane z [polityka-prywatnosci.md](polityka-prywatnosci.md)) pod adresem
`https://rzezimioszek.github.io/GK2/polityka-prywatnosci.html`. Po zmianie polityki zaktualizuj
datę „Obowiązuje od”, wygeneruj HTML na nowo i wypchnij gałąź `gh-pages`.

## Krok 5. Strona aplikacji w sklepie (Rozwój → „Główna strona aplikacji”)

- Nazwa, krótki i pełny opis — z [opis-w-sklepie.md](opis-w-sklepie.md).
- Ikona: `grafiki/icon-512.png`; grafika: `grafiki/feature-1024x500.png`.
- Zrzuty telefonu: `grafiki/zrzuty/01…08` (w tej kolejności; Play przyjmuje maks. 8). Tablety — opcjonalnie.

## Krok 6. Testy

1. **Testy wewnętrzne** (Testowanie → Testy wewnętrzne): utwórz listę testerów (adresy Gmail),
   **Utwórz wersję** → przy pierwszym wydaniu zaakceptuj **Podpisywanie aplikacji przez Google Play**
   (klucz generowany przez Google — zalecane) → prześlij `app-release.aab` → nazwa wersji `2.0.0`
   → „Co nowego” z [opis-w-sklepie.md](opis-w-sklepie.md) → Zapisz → Sprawdź → Wdróż.
   Testerzy instalują przez link z zakładki „Testerzy”.
2. Przejrzyj **Raport przed opublikowaniem** (automatyczne testy na urządzeniach Google).
3. **Test zamknięty** (wymagany dla nowych kont osobistych): co najmniej **12 testerów**
   z włączonym testem przez **14 dni** bez przerwy; potem w Panelu „Poproś o dostęp do wersji produkcyjnej”.

## Krok 7. Produkcja

Produkcja → Utwórz wersję → „Dodaj z biblioteki” (ten sam AAB z testów) → kraje (np. Polska
lub wszystkie) → Wyślij do sprawdzenia. Pierwsza weryfikacja trwa zwykle od kilku godzin do kilku dni.

## Wydanie aktualizacji

1. W `app/build.gradle.kts` zwiększ `versionCode` (o 1) i `versionName`, uzupełnij „Co nowego” w [opis-w-sklepie.md](opis-w-sklepie.md).
2. `./gradlew test :app:bundleRelease` — pakiet podpisany kluczem z `keystore.properties`; skopiuj go jako `release/GK2-<wersja>-<versionCode>.aab`.
3. Konsola Play → ścieżka, na której jest aplikacja (testy wewnętrzne / zamknięte / produkcja) → **Utwórz wersję** →
   prześlij AAB → „Co nowego” → Zapisz → Sprawdź → Wdróż (dla produkcji: Wyślij do sprawdzenia).
4. Gdy zmieniły się funkcje lub uprawnienia, sprawdź [bezpieczenstwo-danych.md](bezpieczenstwo-danych.md) i politykę prywatności
   (po zmianie polityki zaktualizuj datę i opublikuj stronę na GitHub Pages — gałąź `gh-pages`).
5. Nowe zrzuty i opis: Rozwój → „Główna strona aplikacji” (zmiany strony sklepu też przechodzą przegląd).

Jeśli poprzednia wersja jest jeszcze w przeglądzie, nowa wersja na tej samej ścieżce ją zastępuje i przegląd
dotyczy już nowej — może to wydłużyć oczekiwanie. Można też poczekać na zatwierdzenie i dopiero wtedy wysłać aktualizację.

## Lista kontrolna wydania

- [ ] `./gradlew test` — wszystkie testy przechodzą
- [ ] `versionCode` większy niż w poprzednim wydaniu
- [ ] wersja release sprawdzona na urządzeniu (projekt przykładowy, historia, mapa, eksport PDF)
- [ ] `keytool -printcert -jarfile …aab` pokazuje klucz przesyłania (SHA-256 `A0:38:71:34:…:CE:D1:4C`)
- [x] polityka prywatności opublikowana
- [ ] URL polityki wpisany w Konsoli Play
- [ ] kopia zapasowa klucza i hasła
