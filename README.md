# Gobuster Mobile Android

Aplikacja Android z polskim interfejsem i próbą osadzenia oryginalnego silnika Gobuster dla ARM64. Projekt jest w trakcie budowania i testów; APK nie jest uznawany za działający, dopóki kompilacja oraz uruchomienie na urządzeniu nie zostaną zweryfikowane.

## Budowanie
Uruchom workflow `Build standalone Gobuster APK` w zakładce Actions. Artefakt po udanej kompilacji: `GobusterMobile-standalone-arm64-apk`.

## Uwaga techniczna
Android może blokować uruchamianie pliku wykonywalnego umieszczonego w katalogu bibliotek aplikacji. Jeśli kompilacja przejdzie, wymagane jest sprawdzenie uruchomienia silnika na urządzeniu. Testuj wyłącznie hosty, do których masz upoważnienie.
