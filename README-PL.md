# Gobuster Mobile — projekt Android (PL)

## Dodane uprawnienia

- Dostęp sieciowy: `INTERNET` i `ACCESS_NETWORK_STATE`.
- Dostęp do plików i storage: `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` oraz `MANAGE_EXTERNAL_STORAGE`.
- Administracja urządzeniem: aktywowane wyłącznie przez standardowy ekran Android Device Admin. Obsługiwane polityki: blokada urządzenia, hasło, ograniczenia haseł i aparat.

Aplikacja GUI sterująca **oryginalnym Gobusterem uruchomionym w Termux**. Nie zawiera kopii silnika Gobustera, dlatego wymaga osobnej instalacji Termux i Gobustera. Projekt APK można zbudować z telefonu przez GitHub Actions.

## Status i ograniczenia

- Wersja 1.0 obsługuje tryb `dir`: URL, wordlistę, liczbę wątków i rozszerzenia.
- Wynik pojawia się po zakończeniu polecenia, a nie strumieniowo.
- Termux musi być zainstalowany i skonfigurowany; APK nie jest samodzielnym pakietem Gobustera.
- Testuj wyłącznie systemy, do których masz upoważnienie.
- To projekt źródłowy, nie gotowy APK. Kompilacja musi przejść w GitHub Actions.

## 1. Zainstaluj silnik w Termux

Zainstaluj Termux z oficjalnego źródła: https://github.com/termux/termux-app

W Termux uruchom:

```sh
pkg update && pkg upgrade
pkg install golang git
go install github.com/OJ/gobuster/v3@latest
mkdir -p ~/wordlists
printf 'admin\nlogin\nrobots.txt\nbackup\n' > ~/wordlists/common.txt
```

Sprawdź `~/go/bin/gobuster version`. Jeśli nie ma go w PATH:

```sh
mkdir -p $PREFIX/bin
ln -sf ~/go/bin/gobuster $PREFIX/bin/gobuster
```

## 2. Zezwól na uruchamianie poleceń

W Termux utwórz/edytuj `~/.termux/termux.properties` i dodaj:

```text
allow-external-apps=true
```

Zamknij i uruchom ponownie Termux. Po instalacji APK nadaj Gobuster Mobile dodatkowe uprawnienie „Uruchamianie poleceń w środowisku Termux”, jeśli Android o nie poprosi.

## 3. Zbuduj APK z telefonu

1. Otwórz repozytorium i zakładkę **Actions**.
2. Wybierz **Buduj Gobuster Mobile APK**.
3. Kliknij **Run workflow** albo poczekaj na automatyczny build po commicie do `main`.
4. Po udanym workflow pobierz artefakt **GobusterMobile-debug-apk**.
5. Rozpakuj ZIP artefaktu i zainstaluj `app-debug.apk`.

## 4. Pierwsze uruchomienie

Wpisz URL serwera testowego, do którego masz upoważnienie, np. własnego serwera lokalnego. Podaj istniejącą ścieżkę wordlisty w Termux. Wynik pojawi się po zakończeniu zadania.

## Rozwiązywanie problemów

- **Gobuster not found:** sprawdź `~/go/bin/gobuster` i link w `$PREFIX/bin`.
- **Permission denied:** sprawdź `allow-external-apps=true` i uprawnienie RUN_COMMAND.
- **Wordlist not found:** sprawdź dokładną ścieżkę do pliku.
- **Brak wyników w GUI:** uruchom polecenie bezpośrednio w Termux i sprawdź logi.

Gobuster: https://github.com/OJ/gobuster  
Termux RUN_COMMAND API: https://github.com/termux/termux-app/wiki/RUN_COMMAND-Intent
