# TrainRC

Zugführer: Android-App (ab Android 6), die den LEGO DUPLO Zug 10427/10428 per Bluetooth steuert.

## Bauen

`VERSION=1.2.3 ./build.sh` erzeugt `build/Zugfuehrer.apk`. Die Voraussetzungen stehen im Skript.

## Release

release-please pflegt einen Release-PR aus den Commits auf `main` (`feat:`, `fix:`). Wird er gemergt, baut die Pipeline die APK und hängt sie an das Release.

Dafür nötige Actions-Secrets:

- `KEYSTORE_BASE64`: Signaturschlüssel, kodiert mit `base64 -w0 zug.keystore`
- `KEYSTORE_PASSWORD`: Passwort des Schlüssels
