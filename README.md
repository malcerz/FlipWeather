# Flip Weather 0.9.0

**[Download APK – Releases](https://github.com/malcerz/FlipWeather/releases)**

Niezależna aplikacja Android (8.0+) z widżetem inspirowanym zegarem klapkowym. Własny kod i grafiki. Bez reklam, radaru i abonamentu.

## Użycie
1. Zainstaluj APK, uruchom Flip Weather.
2. Wybierz czarne lub białe klapki. Tekst pogody pozostaje biały. Motyw i lokalizacja są wspólne dla wszystkich instancji widżetu.
3. Wyszukaj miejscowość lub pobierz jednorazowo pozycję telefonu. Domyślna miejscowość: Gdańsk. Lokalizacja nie jest śledzona w tle.
4. Dodaj widżet z menu pulpitu (4×2, można zmieniać rozmiar).
5. Dotknięcie pogody otwiera prognozę godzinową i dzienną z wiatrem, ciśnieniem, wilgotnością i opadami. Zegar otwiera alarmy, data kalendarz, ustawienia są dostępne w prognozie oraz z ikony aplikacji. Godziny, minuty i data są aktualizowane przez Android TextClock. WorkManager odświeża pogodę co około 30 minut. Przy braku sieci zachowuje ostatni odczyt.

## Dostawca
[Open-Meteo](https://open-meteo.com/) – API do użytku niekomercyjnego, prognoza bieżąca i dzienne maks./min. Dostawca otrzymuje współrzędne wybranej lokalizacji. Wyszukiwarka korzysta z geocoding API. Kod WeatherProvider oddziela dostawcę od warstwy widżetu. Eksperymentalny dostawca [ICM / meteo.pl](https://app.meteo.pl/) UM4_60 używa interfejsu JSON, po potwierdzeniu zgody ICM przez użytkownika. Pobiera pełny przebieg tylko po zmianie modelu lub lokalizacji, przechowuje lokalny cache i interpoluje temperaturę godzinową. Dobowe ekstrema z dostępnych temperatur punktowych, bez tyldy. Ikony pogody są heurystyczne; klasyfikacja opadów innych niż deszcz nie jest potwierdzona. Obliczenia doby ICM używają strefy Europe/Warsaw. Domyślnie Open-Meteo.

## Budowa
Java 17, Android SDK 35, Gradle 8.9, AGP 8.7.3. Polecenie: `gradle :app:assembleRelease`.
Workflow Android APK publikuje prerelease na podstawie versionName (np. v0.6.0) po weryfikacji podpisu deweloperskiego. Wymaga KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD. Lokalny build bez klucza używa debug.

## Testy
Sprawdź Nova Launcher, zmianę rozmiaru, oba motywy, zmianę minuty i północy, wyszukiwanie miasta, GPS, temperaturę, tryb offline i restart telefonu. Brak animacji mechanicznego przewracania klapek.

### 0.4.0
Większy zegar dopasowany do wymiarów Nova Launcher, suwak skali 80–140%, ciemny ekran prognozy z wykresami dobowymi, godzinowymi, zachmurzeniem, opadami, wiatrem, wilgotnością, temperaturą odczuwalną i widzialnością. UV jeśli dostawca udostępnia dane. Bez radaru i reklam.

### 0.5.0
Środek widocznej ikony pogody na dolnej krawędzi klapek. Mniejsze minimalne wymiary widżetu; po aktualizacji zmień rozmiar istniejącego widżetu ręcznie w launcherze. Domyślna siatka 4×2 pozostaje, ostateczny rozmiar zależy od launchera.

## Grafiki pogodowe
Oxygen weather icons – copyright KDE / Oxygen Team.
SPDX-License-Identifier: LGPL-3.0-or-later
Copyright 2007 Nuno Pinheiro, David Vignoni, David Miller, Johann Ollivier Lapeyre, Kenneth Wimer, Riccardo Iaconelli.
Official project: https://develop.kde.org/frameworks/oxygen-icons/
Original unmodified PNG assets: https://github.com/pasnox/oxygen-icons-png/tree/d16e14c577b20c8baf7fead0fb92d27f8a797112/oxygen/128x128/status
Upstream source: https://github.com/KDE/oxygen-icons
The exact PNG files are included in app/src/main/res/drawable-nodpi. Their names are prefixed wx_. Transparent margins are cropped at runtime only. Source and APK build instructions are available at https://github.com/malcerz/FlipWeather.

Pełna licencja: [LICENSE.txt](app/src/main/assets/oxygen/LICENSE.txt).

## Automatyczne aktualizacje (od 0.6.0)
- W ustawieniach wybierz **Aktualizacje aplikacji (GitHub)** albo strzałkę ↑ na ekranie prognozy.
- Automatyczne sprawdzanie domyślnie aktywne: WorkManager co około 12 godzin oraz przy otwarciu aplikacji, jeśli od ostatniego sprawdzenia minęło 6 godzin. Android może opóźniać zadania. Powiadomienia wymagają zgody Androida 13+.
- Aktualizator wybiera najwyższą liczbową wersję x.y.z z opublikowanym APK, również prerelease. Pomija wersje robocze, starsze i wydania bez APK. Bez tokenu GitHub.
- Dotknij Pobierz i zainstaluj. Aplikacja weryfikuje rozmiar, SHA-256 jeśli udostępnia GitHub, identyfikator pakietu, wersję i certyfikat podpisu. Android wymaga zezwolenia na instalację z tego źródła oraz potwierdzenia aktualizacji. Bez roota i bez Shizuku.
- Aby publikować kolejne aktualizacje, zwiększ versionCode i versionName w app/build.gradle; workflow sam wyznaczy nazwę APK i tag. Nie zastępuj już opublikowanych wersji. Podpis musi pozostać ten sam.

## 0.7.0
- Zakres temperatur maks./min. bez tyldy i znaków stopnia (np. 6/4, -2/-6), w widżecie i nagłówku prognozy.
- Dotknięcie wiersza źródła pod lokalizacją otwiera listę dostawców. MET Norway Locationforecast 2.0, IMGW ALARO (eksperymentalne, opcjonalny własny token jeśli publiczny dostęp nie działa). Nie mieszamy danych różnych dostawców. Brakujące parametry pozostają niedostępne.
- MET Norway: CC BY 4.0, https://creativecommons.org/licenses/by/4.0/, dane przetworzone. Warunki https://api.met.no/doc/TermsOfService. Identyfikacja klienta, cache Expires/Last-Modified, współrzędne 4 miejsca po przecinku, pobieranie tylko podczas używania aplikacji. Widżet w tle korzysta z ostatniej prognozy. Dla wdrożenia na większą skalę potrzebny cache/proxy serwerowy. Strefa godzinowa MET jest strefą telefonu.
- IMGW: https://meteo.imgw.pl/api/v1/forecast/fcapi, ALARO; brak niezweryfikowanego tokena w kodzie; dostęp i schemat odpowiedzi wymagają testu na urządzeniu. Źródłem pochodzenia danych jest Instytut Meteorologii i Gospodarki Wodnej – Państwowy Instytut Badawczy.
- Dzielnica z systemowego geokodera dla zapisanych współrzędnych, bez śledzenia GPS w tle. Dzielnica pojawia się tylko jeśli geokoder ją zwróci.
- Przycisk ICM otwiera /meteogram/{lat},{lon} w przeglądarce; jeśli brak domyślnej, wybór wyłącznie przeglądarek.

## 0.8.0
Meteogram ICM wyświetlany natywnie w aplikacji na podstawie zapisanych danych UM4_60 (własna wizualizacja, nie oryginalny obraz ICM). Przycisk Pokaż meteogram, powiększanie, przewijanie, odczyt wartości po dotknięciu, czas polski i oznaczenie nocy. Brakujące serie są pomijane. Odświeżanie wykorzystuje dotychczasowe API i cache; w razie braku sieci można wyświetlić zachowaną prognozę. Korzystanie z danych ICM nadal wymaga odpowiedniej zgody ICM.

## 0.9.0
Meteogram ICM: osiem zwartych pasm na wspólnej osi czasu, skale po obu stronach, siatka co trzy godziny, lokalny czas u góry i UTC na dole, cieniowanie nocy, kolorowe wypełnienia ciśnienia i wiatru, strzałki kierunku, podstawy i wierzchołki chmur, zachmurzenie i mgła. Wysokość terenu z danych ICM; wschód i zachód wyliczane z lokalizacji dla pierwszego dnia prognozy. Dane z istniejącego cache/API, bez przeglądarki. Dotknięcie wyświetla wszystkie dostępne parametry godziny. Brak danych nie jest zastępowany fikcyjnymi wartościami. Powiększenie i przewijanie nadal dostępne. Własna wizualizacja, nie obraz ICM; bez zakładki map.
