# GK2 - Geodezyjna Aplikacja Obliczeniowa

Aplikacja mobilna na system Android przeznaczona dla geodetów, umożliwiająca wykonywanie podstawowych i zaawansowanych obliczeń geodezyjnych bezpośrednio w terenie. Projekt został stworzony w nowoczesnym stosie technologicznym Androida z naciskiem na szybkość działania, przejrzystość interfejsu oraz precyzję obliczeń.

## 🚀 Główne Funkcje

- **Zarządzanie Projektami**: Tworzenie oddzielnych projektów z własnymi ustawieniami jednostek kątowych (stopnie, grady, radiany) oraz precyzji wyświetlania.
- **Baza Punktów**: Centralna baza punktów dla każdego projektu z możliwością dodawania, edycji i podglądu współrzędnych (X, Y, H).
- **Moduły Obliczeniowe**:
    - **Azymut i Odległość**: Obliczanie relacji między dwoma punktami.
    - **Metoda Biegunowa**: Wyznaczanie nowych punktów na podstawie kąta i odległości.
    - **Metoda Ortogonalna (Domiary)**: Obliczenia na liniach pomiarowych.
    - **Wcięcia**: Liniowe, kątowe (Hausbrandt) oraz wstecz (Tienstra).
    - **Pole Powierzchni**: Obliczanie pola wieloboku wzorem Gaussa.
    - **Punkt na prostej**: Wyznaczanie współrzędnych punktu leżącego na zadanej linii.
- **Historia Obliczeń**: Zapisywanie wyników w celu późniejszej weryfikacji.

## 🏗️ Architektura Systemu

Projekt podąża za zasadami **Clean Architecture** oraz wzorcem **MVVM (Model-View-ViewModel)**.

### Struktura Projektu

- `data/`: Warstwa dostępu do danych.
    - `local/`: Implementacja bazy danych Room (DAO, encje, baza danych).
    - `repository/`: Repozytoria łączące źródła danych z domeną.
- `domain/`: Warstwa logiki biznesowej (niezależna od frameworków Androida).
    - `math/`: Rdzeń obliczeniowy (`GeodesyMath.kt`) - serce aplikacji.
    - `model/`: Klasy domenowe (np. `GeoPoint`, `ProjectSettings`).
- `presentation/`: Warstwa UI (Jetpack Compose).
    - Każdy moduł (np. `polar`, `azimuth`) posiada własny `Screen.kt` (widok) i `ViewModel.kt`.
    - `navigation/`: Definicja tras i grafu nawigacji aplikacji.

## 🛠️ Stos Technologiczny

- **Język**: Kotlin
- **UI**: Jetpack Compose
- **Baza danych**: Room Database
- **Nawigacja**: Navigation Compose
- **Asynchroniczność**: Kotlin Coroutines & Flow
- **Dependency Injection**: Factory-based (z planami przejścia na Hilt)

## 📐 Rdzeń Obliczeniowy (GeodesyMath)

Wszystkie obliczenia są scentralizowane w obiekcie `GeodesyMath.kt`. Kluczowe zasady:
- Wewnętrznie obliczenia zawsze wykonywane są na **radianach**.
- Konwersja na jednostki użytkownika (grady/stopnie) następuje na wejściu i wyjściu.
- Aplikacja wspiera polski układ współrzędnych (X=Północ, Y=Wschód).

## 🤝 Jak pomóc?

Będziemy wdzięczni za pomoc w rozwoju projektu! Możesz dołożyć swoją cegiełkę poprzez:
1. **Zgłaszanie błędów**: Twórz "Issues" z opisem problemu i krokami do jego powtórzenia.
2. **Implementacja nowych funkcji**: Wybierz zadanie z listy lub zaproponuj własny moduł obliczeniowy.
3. **Refaktoryzacja**: Poprawa jakości kodu i testowalności (szczególnie w warstwie `GeodesyMath`).
4. **Tłumaczenia**: Pomoc w umiędzynarodowieniu aplikacji.

### Wytyczne dla programistów
- Zachowaj spójność z obecnym stylem kodu.
- Nowe funkcje obliczeniowe powinny trafiać do `GeodesyMath.kt` wraz z odpowiednimi testami jednostkowymi.
- Interfejs użytkownika buduj z wykorzystaniem komponentów z pakietu `presentation/components`.

---
*Projekt GK2 - Tworzony z pasji do geodezji i programowania.*
