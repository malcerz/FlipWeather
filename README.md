# Flip Weather 0.4.0

**[Download APK – Releases](https://github.com/malcerz/FlipWeather/releases)**

Niezależna aplikacja Android (8.0+) z widżetem inspirowanym zegarem klapkowym. Własny kod i grafiki. Bez reklam, radaru i abonamentu.

## Użycie
1. Zainstaluj APK, uruchom Flip Weather.
2. Wybierz czarne lub białe klapki. Tekst pogody pozostaje biały. Motyw i lokalizacja są wspólne dla wszystkich instancji widżetu.
3. Wyszukaj miejscowość lub pobierz jednorazowo pozycję telefonu. Domyślna miejscowość: Gdańsk. Lokalizacja nie jest śledzona w tle.
4. Dodaj widżet z menu pulpitu (4×2, można zmieniać rozmiar).
5. Dotknięcie pogody otwiera prognozę godzinową i dzienną z wiatrem, ciśnieniem, wilgotnością i opadami. Zegar otwiera alarmy, data kalendarz, ustawienia są dostępne w prognozie oraz z ikony aplikacji. Godziny, minuty i data są aktualizowane przez Android TextClock. WorkManager odświeża pogodę co około 30 minut. Przy braku sieci zachowuje ostatni odczyt.

## Dostawca
[Open-Meteo](https://open-meteo.com/) – API do użytku niekomercyjnego, prognoza bieżąca i dzienne maks./min. Dostawca otrzymuje współrzędne wybranej lokalizacji. Wyszukiwarka korzysta z geocoding API. Kod WeatherProvider oddziela dostawcę od warstwy widżetu. Eksperymentalny dostawca [ICM / meteo.pl](https://app.meteo.pl/) UM4_60 używa interfejsu JSON, po potwierdzeniu zgody ICM przez użytkownika. Pobiera pełny przebieg tylko po zmianie modelu lub lokalizacji, przechowuje lokalny cache i interpoluje temperaturę godzinową. Dobowe ekstrema z temperatur punktowych, znak ~ oznacza niepełną dobę. Ikony pogody są heurystyczne; klasyfikacja opadów innych niż deszcz nie jest potwierdzona. Obliczenia doby ICM używają strefy Europe/Warsaw. Domyślnie Open-Meteo.

## Budowa
Java 17, Android SDK 35, Gradle 8.9, AGP 8.7.3. Polecenie: `gradle :app:assembleRelease`.
Workflow Android APK publikuje prerelease v0.4.0 po weryfikacji podpisu deweloperskiego. Wymaga KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD. Lokalny build bez klucza używa debug.

## Testy
Sprawdź Nova Launcher, zmianę rozmiaru, oba motywy, zmianę minuty i północy, wyszukiwanie miasta, GPS, temperaturę, tryb offline i restart telefonu. Brak animacji mechanicznego przewracania klapek.

### 0.4.0
Większy zegar dopasowany do wymiarów Nova Launcher, suwak skali 80–140%, ciemny ekran prognozy z wykresami dobowymi, godzinowymi, zachmurzeniem, opadami, wiatrem, wilgotnością, temperaturą odczuwalną i widzialnością. UV jeśli dostawca udostępnia dane. Bez radaru i reklam.
