# Zugführer

Android-App, die den LEGO DUPLO Zug 10427/10428 per Bluetooth steuert.

- Vor, zurück, Stopp und Tempo von 30 bis 100 %
- Hupe und Licht in fünf Farben
- Sechs Klangwelten für den lila Stein: Standard, Strand, Café, Schlaflied, Geburtstag, Wetter
- Anzeige des Akkustands
- Der Zug hält an, sobald die App nicht mehr zu sehen ist

## Installieren

Voraussetzung ist ein Handy mit Android 6 oder neuer und Bluetooth LE.

1. `Zugfuehrer.apk` aus dem [neuesten Release](https://github.com/daniel-rck/TrainRC/releases/latest) auf dem Handy herunterladen.
2. Die Datei öffnen und die Installation aus dieser Quelle erlauben, wenn Android danach fragt.

## Verbinden

1. Die LEGO-App schließen.
2. Den Zug mit dem grünen Knopf an der Unterseite wecken.
3. In der App auf **Verbinden** tippen und die Bluetooth-Berechtigung sowie die Kopplung bestätigen. Bis Android 11 fragt das System stattdessen nach dem Standort, weil die Bluetooth-Suche ihn dort voraussetzt.

Klappt es nicht, den Zug aus- und wieder einschalten und es noch einmal versuchen.

## Entwickeln

| Pfad | Inhalt |
| --- | --- |
| `src/` | Android-Teil: `MainActivity.java` (WebView, Berechtigungen) und `Train.java` (Bluetooth) |
| `assets/index.html` | Oberfläche und Zugbefehle |
| `res/` | Icons und Farben |
| `build.sh` | Baut die APK ohne Gradle |

Zum Bauen braucht es ein JDK, `zip` und das Android-SDK mit `platforms;android-34` und `build-tools;35.0.0`:

```sh
export ANDROID_HOME=/pfad/zum/sdk
VERSION=1.2.3 ./build.sh
```

Das Ergebnis liegt in `build/Zugfuehrer.apk`. Ohne `KEYSTORE_FILE` und `KEYSTORE_PASSWORD` signiert das Skript mit einem Wegwerfschlüssel. Eine solche APK lässt sich nicht über eine installierte Release-Version installieren.

Jeder Pull Request baut ebenfalls eine Test-APK. Sie liegt als Artefakt `Zugfuehrer-Test` am Actions-Lauf.

## Veröffentlichen

[release-please](https://github.com/googleapis/release-please) leitet Version und Changelog aus den Commits auf `main` ab: `fix:` erhöht die Patch-, `feat:` die Minor-Version. Es pflegt daraus einen Release-PR. Wird dieser gemergt, baut und signiert die Pipeline die APK und hängt sie an das Release.

Einmalig einzurichten:

- *Settings → Actions → General*: „Allow GitHub Actions to create and approve pull requests“ aktivieren
- *Settings → Secrets and variables → Actions*: zwei Secrets anlegen
  - `KEYSTORE_BASE64`: Signaturschlüssel, kodiert mit `base64 -w0 zug.keystore`
  - `KEYSTORE_PASSWORD`: Passwort des Schlüssels

Der Schlüssel gehört nicht ins Repository. Geht er verloren, sind keine Updates für bereits installierte Apps mehr möglich.

## Dank

Die Zugbefehle beruhen auf [ha-duplo-train](https://github.com/KostaMadorsky/ha-duplo-train) und [duplo-train-10427-ble2mqtt](https://github.com/micschr0/duplo-train-10427-ble2mqtt), beide MIT-lizenziert.

Dieses Projekt steht in keiner Verbindung zur LEGO Gruppe.
