# Pokrycie obliczeń: A. Jagielski, „Geodezja I” (wyd. II, 2005), rozdz. 6–12

Stan na 14.12.2026. Legenda: ✅ obsługiwane (rdzeń + ekran), 🟡 tylko w rdzeniu / pośrednio, ❌ brak.
Rozdział 8 sprawdzony wcześniej na przykładach liczbowych (tab. 8.2, rys. 8.15) — testy `TextbookExamplesTest`.

## Rozdz. 6 — Pomiar kątów poziomych i pionowych
| Zagadnienie | Stan | Uwagi |
|---|---|---|
| 6.10 Wpływ błędów (pionowość osi, kolimacja, inklinacja) — wzory 6.15–6.20 | ❌ | wzory teoretyczne, ew. kalkulator „wpływ błędu” |
| 6.11.3–4 Dziennik kąta z dwóch położeń lunety (średnie, kąt = P − L) | ❌ | dziennik pomiaru kątów |
| 6.11.5 Metoda repetycyjna — β = (O″ − O′ + m·360°)/r (6.23) | ❌ | |
| 6.11.6 Metoda kierunkowa — kierunki zredukowane, odchyłka zamknięcia horyzontu, v = −ω/n | ❌ | dziennik kierunkowy |
| 6.11.7 Metoda Schreibera (wyrównanie wszystkich kombinacji) | 🟡 | `linearLeastSquares` (Gargula s. 17), brak ekranu |
| 6.12 Dokładność pomiaru kątów (m_β, mimośrody 6.27–6.31) | ❌ | |
| 6.13 Kąty pionowe: z = (O_I − O_II + 360°)/2, błąd indeksu μ (6.33–6.40) | ❌ | |

## Rozdz. 7 — Pomiary azymutów
| Zagadnienie | Stan | Uwagi |
|---|---|---|
| 7.1.4 Azymut magnetyczny, deklinacja, dziennik busolowy | ❌ | |
| 7.1.5 Ciągi busolowe (błąd poprzeczny 7.2) | ❌ | wymaga ciągu z azymutami |

## Rozdz. 8 — Rachunek współrzędnych
| Zagadnienie | Stan | Uwagi |
|---|---|---|
| 8.4 Azymut i długość | ✅ | |
| 8.6 Kąt ze współrzędnych | 🟡 | `horizontalAngle`, brak osobnego kalkulatora |
| 8.7 Punkt na prostej, domiary, grupa punktów, biegunowa | ✅ | |
| 8.8.1 Przecięcie boku z ramką sekcyjną | 🟡 | szczególny przypadek `lineIntersection` |
| 8.8.2 Przecięcie prostych | 🟡 | `lineIntersection`, brak ekranu |
| 8.9.2 Ciąg wiszący | ❌ | |
| 8.9.3 Ciąg obustronnie nawiązany | ✅ | |
| 8.9.4 Ciąg z nawiązaniem niepełnym (jednostronnym kątowo) | ❌ | |
| 8.9.5 Ciąg zamknięty | ❌ | |
| 8.10 Wcięcia (kątowe, liniowe) | ✅ | |
| 8.11 Domiary ze współrzędnych | 🟡 | `lineOffsets`, brak ekranu |

## Rozdz. 9 — Pola powierzchni
| Zagadnienie | Stan | Uwagi |
|---|---|---|
| 9.2 Pola figur prostych (trójkąt, trapez, czworokąt) | ❌ | |
| 9.3.1 Pole z podziału na trójkąty, dopuszczalna różnica ΔP (9.15) | ❌ | |
| 9.3.2 Pole z rzędnych i odciętych (wprost z domiarów) | 🟡 | pośrednio: domiary → punkty → pole |
| 9.3.3 Pole z miar biegunowych (9.16) | 🟡 | pośrednio: biegunowa → punkty → pole |
| 9.3.4 Pole ze współrzędnych (Gauss) | ✅ | |
| 9.6 Deformacja podkładu (skurcz s%, P%, poprawki 9.37–9.44) | ❌ | |
| 9.7 Dokładność pól, odchyłki dopuszczalne (9.45–9.47), wyrównanie pól składowych (9.48) | ❌ | |

## Rozdz. 10 — Niwelacja
| Zagadnienie | Stan | Uwagi |
|---|---|---|
| 10.2.2 Niwelacja trygonometryczna | 🟡 | wysokość stanowiska i linia o spadku w rdzeniu, brak ekranu |
| 10.4 Krzywizna Ziemi i refrakcja (0,87·d²/2R) | ❌ | |
| 10.12 Poprawka komparacji łat (10.18–10.19) | ❌ | |
| 10.13 Dziennik niwelacji reperów (tam/powrót, odchyłki dopuszczalne) | ❌ | |
| Wyrównanie sieci niwelacyjnej | ✅ | ponad zakres książki (Gargula) |
| 10.14.6 Niwelacja przekrojów: wysokości wiążących (rozrzucenie f_h), pośrednich przez wysokość osi celowej | ❌ | |
| 10.15 Niwelacja siatkowa, bilans mas | 🟡 | `fitPlane`, `gridEarthworks` w rdzeniu, brak ekranu |
| 10.16 Punkty rozproszone (D = k·l + c, H = H_c − s) | ❌ | |
| 10.18 Interpolacja warstwic rachunkowa (10.31) | ❌ | |
| 10.20 Wysokość między warstwicami, spadek, kierunek o zadanym spadku (10.32–10.35) | ❌ | |
| 10.21.1 Punkt o zadanej wysokości (p = H_c − H_B) | ❌ | |
| 10.21.2 Linia o zadanym spadku niwelatorem (p_i = t − i·d_i) | ❌ | wersja trygonometryczna w rdzeniu |
| 10.21.3 Przenoszenie wysokości na zadany poziom (10.38) | ❌ | |
| 10.22 Przeniesienie wysokości przez przeszkodę wodną | ❌ | |

## Rozdz. 11 — Pomiary sytuacyjne
| Zagadnienie | Stan | Uwagi |
|---|---|---|
| 11.3.1–2 Metoda ortogonalna i biegunowa | ✅ | |
| 11.3.4 Wcięcie liniowe domiarów (11.3) | 🟡 | `linearIntersection` + `lineOffsets` |
| 11.3.5 Miary kontrolne: czołówki, podpórki, miary przekątne | ❌ | porównanie pomierzonej i obliczonej miary |

## Rozdz. 12 — Mapa
| Zagadnienie | Stan | Uwagi |
|---|---|---|
| 12.2 Skala mapy, przeliczanie skal (12.2), dokładność graficzna Δ = 0,1 mm·M | ❌ | proste przeliczniki |
| 12.3 Podziałki liniowe i transwersalne | ❌ | zagadnienie kreślarskie |

## Poza zakresem obliczeń
6.1–6.9 (budowa i rektyfikacja teodolitu), 6.14, 7.2, 10.5–10.11 (sprzęt), 11.1, 11.4–11.8, 12.1, 12.4–12.11 — opisowe.
