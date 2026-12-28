# ZugFunk

Android-App, die den LEGO DUPLO Zug 10427/10428 per Bluetooth steuert.

- Vor, zurück, Stopp und Tempo von 30 bis 100 %
- Hupe und Licht in fünf Farben
- Sechs Klangwelten für den lila Stein: Standard, Strand, Café, Schlaflied, Geburtstag, Wetter
- Anzeige des Akkustands
- Der Zug hält an, sobald die App nicht mehr zu sehen ist

## Installieren

Voraussetzung ist ein Handy mit Android 6 oder neuer und Bluetooth LE.

1. `ZugFunk.apk` aus dem [neuesten Release](https://github.com/daniel-rck/ZugFunk/releases/latest) auf dem Handy herunterladen.
2. Eine ältere Version der App vorher deinstallieren, falls Android die Installation sonst ablehnt.
3. Die Datei öffnen und die Installation aus dieser Quelle erlauben, wenn Android danach fragt.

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
| `web/` | Browser-Version für Kinder (Versuch, Web Bluetooth in Chrome): [zugfunk.daniel-rck.workers.dev](https://zugfunk.daniel-rck.workers.dev) |
| `wrangler.jsonc` | Veröffentlicht `web/` als Cloudflare Worker (`npx wrangler deploy`) |
| `res/` | Icons und Farben |
| `build.sh` | Baut die APK ohne Gradle |

Zum Bauen braucht es ein JDK, `zip` und das Android-SDK mit `platforms;android-34` und `build-tools;35.0.0`:

```sh
export ANDROID_HOME=/pfad/zum/sdk
VERSION=1.2.3 ./build.sh
```

Das Ergebnis liegt in `build/ZugFunk.apk`. Ohne `KEYSTORE_FILE` und `KEYSTORE_PASSWORD` signiert das Skript mit einem Wegwerfschlüssel. Eine solche APK lässt sich nicht über eine bereits installierte Version installieren.

Jeder Pull Request baut ebenfalls eine Test-APK. Sie liegt als Artefakt `ZugFunk-Test` am Actions-Lauf.

## Veröffentlichen

Jede Änderung an der App auf `main` erzeugt automatisch ein Release: Die Pipeline erhöht die Patch-Version des letzten Tags, baut und signiert die APK und hängt sie an. Reine Doku-Änderungen lösen nichts aus.

Für eine neue Minor- oder Major-Version unter *Actions → release → Run workflow* die Stufe auswählen.

### Eigener Signaturschlüssel (optional)

Ohne weitere Einrichtung signiert die Pipeline jedes Release mit einem neuen Wegwerfschlüssel. Vor der Installation einer neuen Version muss die alte dann deinstalliert werden.

Damit sich neue Versionen direkt über die alte installieren lassen, unter *Settings → Secrets and variables → Actions* zwei Secrets anlegen:

- `KEYSTORE_BASE64`: Signaturschlüssel, kodiert mit `base64 -w0 zug.keystore`
- `KEYSTORE_PASSWORD`: Passwort des Schlüssels

Der Schlüssel gehört nicht ins Repository und sollte zusätzlich gesichert werden.

## Dank

Die Zugbefehle beruhen auf [ha-duplo-train](https://github.com/KostaMadorsky/ha-duplo-train) und [duplo-train-10427-ble2mqtt](https://github.com/micschr0/duplo-train-10427-ble2mqtt), beide MIT-lizenziert.

Dieses Projekt steht in keiner Verbindung zur LEGO Gruppe.
