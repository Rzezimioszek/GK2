# Publikacja w Sklepie Google Play

Materiały i instrukcja wydania GK² Geodezyjny Kalkulator 2.0.0.

| Plik | Do czego |
|---|---|
| [opis-w-sklepie.md](opis-w-sklepie.md) | Nazwa, krótki i pełny opis, kategoria, tagi, „Co nowego” |
| [polityka-prywatnosci.md](polityka-prywatnosci.md) | Polityka prywatności — trzeba ją opublikować pod publicznym adresem URL (np. GitHub Pages: `https://rzezimioszek.github.io/…`) |
| [bezpieczenstwo-danych.md](bezpieczenstwo-danych.md) | Odpowiedzi do formularza „Bezpieczeństwo danych”, oceny treści i grupy docelowej |
| `grafiki/icon-512.png` | Ikona aplikacji 512 × 512 |
| `grafiki/feature-1024x500.png` | Grafika promocyjna 1024 × 500 |
| `grafiki/zrzuty/*.png` | Zrzuty ekranu telefonu 1080 × 2160 (projekt przykładowy) |

## 1. Klucz przesyłania (jednorazowo)

Sklep Play podpisuje aplikację własnym kluczem (Podpisywanie aplikacji przez Google Play),
a my podpisujemy pakiet **kluczem przesyłania**. Klucz i hasła trzymaj poza repozytorium
(`*.jks` i `keystore.properties` są w `.gitignore`) i zrób kopię zapasową — bez niego nie
wydasz aktualizacji (można go tylko zresetować przez pomoc Google).

Identyfikator aplikacji: **`io.github.rzezimioszek.gk2`** (odwrócona domena konta GitHub
`rzezimioszek.github.io`) — po pierwszej publikacji nie można go zmienić. Stara aplikacja GK2
(`com.wordpress.swiateklukasz.gk2`, nigdy niepublikowana) to dla systemu inna aplikacja —
obie mogą być zainstalowane jednocześnie.

Utworzenie klucza:

```bash
keytool -genkeypair -v -keystore ~/klucze/gk2-upload.jks -alias gk2-upload -keyalg RSA -keysize 4096 -validity 10000
```

`keystore.properties` w katalogu głównym repozytorium:

```properties
storeFile=/home/…/klucze/gk2-upload.jks
storePassword=…
keyAlias=gk2-upload
keyPassword=…
```

Na CI zamiast pliku: zmienne `GK2_KEYSTORE_FILE`, `GK2_KEYSTORE_PASSWORD`, `GK2_KEY_ALIAS`, `GK2_KEY_PASSWORD`.

## 2. Zbudowanie pakietu

```bash
./gradlew test :app:bundleRelease
```

Wynik: `app/build/outputs/bundle/release/app-release.aab` (podpisany, gdy jest klucz).
Przed każdym wydaniem zwiększ `versionCode` (i `versionName`) w `app/build.gradle.kts`.

Sprawdzenie wersji release (R8) na urządzeniu bez Sklepu Play — z pakietu AAB przez
[bundletool](https://developer.android.com/tools/bundletool) albo `./gradlew :app:assembleRelease`
podpisany kluczem testowym.

## 3. Konsola Play

1. Utwórz aplikację: nazwa „GK² Geodezyjny Kalkulator”, język domyślny polski, aplikacja, bezpłatna.
2. **Konfiguracja aplikacji**: polityka prywatności (URL), dostęp do aplikacji — „wszystkie funkcje
   dostępne bez ograniczeń”, reklamy — „nie”, ocena treści, grupa docelowa, bezpieczeństwo danych,
   aplikacja rządowa — „nie”, usługi finansowe/zdrowie — „nie dotyczy”
   (odpowiedzi: [bezpieczenstwo-danych.md](bezpieczenstwo-danych.md)).
3. **Główna strona aplikacji**: teksty z [opis-w-sklepie.md](opis-w-sklepie.md), grafiki z `grafiki/`.
4. **Testy**: najpierw ścieżka testów wewnętrznych (do 100 testerów, bez weryfikacji) — prześlij
   `app-release.aab`, sprawdź raport przed publikacją (Pre-launch report).
   Nowe konta deweloperów osobistych muszą przed produkcją przeprowadzić test zamknięty
   (co najmniej 12 testerów przez 14 dni).
5. **Produkcja**: utwórz wersję, wgraj AAB, wklej „Co nowego”, wyślij do sprawdzenia.

## Lista kontrolna wydania

- [ ] `./gradlew test` — wszystkie testy przechodzą
- [ ] `versionCode` większy niż w poprzednim wydaniu
- [ ] wersja release uruchomiona na urządzeniu: projekt przykładowy, historia, mapa, eksport PDF
- [ ] polityka prywatności opublikowana i adres wpisany w Konsoli Play
- [ ] kopia zapasowa klucza przesyłania i haseł
