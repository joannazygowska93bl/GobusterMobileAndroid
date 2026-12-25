# Gobuster Mobile — projekt Android (PL)

Aplikacja zawiera oryginalny silnik Gobuster skompilowany dla Androida ARM64 i uruchamia go bezpośrednio. Termux nie jest wymagany. Urządzenia o innej architekturze nie są obecnie obsługiwane.

## Funkcje

- Tryb `dir`: URL, wordlista, liczba wątków (1–50) i opcjonalne rozszerzenia.
- Wyniki wyświetlane na bieżąco; skan można zatrzymać w aplikacji.
- Wordlistę można wskazać systemowym selektorem plików albo podać jej ścieżkę.
- Testuj wyłącznie systemy, do których masz upoważnienie.

## Budowanie i instalacja

1. Otwórz repozytorium i zakładkę **Actions**.
2. Wybierz workflow **Build standalone Gobuster APK** i kliknij **Run workflow** albo poczekaj na build po commicie do `main`.
3. Po udanym workflow pobierz artefakt **GobusterMobile-standalone-arm64-apk**.
4. Rozpakuj artefakt i zainstaluj `app-debug.apk` na urządzeniu ARM64.

## Rozwiązywanie problemów

- **Silnik nie uruchamia się:** sprawdź, czy urządzenie używa architektury ARM64.
- **Nie można odczytać wordlisty:** wybierz plik przyciskiem „WYBIERZ WORDLISTĘ” i sprawdź, czy jest czytelny.
- **Skanowanie kończy się błędem:** sprawdź URL, parametry i komunikat wyświetlony w aplikacji.

Gobuster: https://github.com/OJ/gobuster
