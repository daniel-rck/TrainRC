# ZugFunk

Web-App, die den LEGO DUPLO Zug 10427/10428 per Bluetooth steuert, gemacht für Kleinkinder: wenige große Knöpfe mit Bildern statt Text.

**[zugfunk.daniel-rck.workers.dev](https://zugfunk.daniel-rck.workers.dev)**

- Vor, zurück und Stopp in drei Geschwindigkeiten: Schildkröte (30 %), Hase (50 %), Rakete (100 %)
- Hupe, Licht in fünf Farben, sechs Klangwelten
- Eine gezeichnete Lok macht mit, was der echte Zug tut
- Der Zug hält an, sobald die App nicht mehr zu sehen ist

## Benutzen

1. Die Seite in Chrome auf Android öffnen. Im Chrome-Menü „App installieren“ wählen, dann läuft sie auch ohne Internet.
2. Die LEGO-App schließen und den Zug mit dem grünen Knopf an der Unterseite wecken.
3. Auf die Lok tippen, den Zug auswählen und die Kopplung bestätigen, falls eine Abfrage kommt.

Das Zahnrad zwei Sekunden gedrückt halten öffnet den Elternbereich mit Anleitung, Protokoll und „Trennen“.

Der Browser muss Web Bluetooth unterstützen. Chrome und Edge am Computer können das auch, Safari und Firefox nicht.

## Entwickeln

Alles liegt in `web/`, ohne Build-Schritt:

| Datei | Inhalt |
| --- | --- |
| `index.html` | Oberfläche und Bluetooth |
| `sw.js` | Offline-Betrieb. Eine neue Fassung erscheint beim nächsten Start nach dem Laden |
| `manifest.webmanifest`, `icon-*.png` | Angaben und Icons für die Installation |

`npx wrangler dev` startet die Seite lokal. Cloudflare Workers veröffentlicht jede Änderung auf `main` automatisch, die Einstellungen dazu stehen in `wrangler.jsonc`.

## Dank

Die Zugbefehle beruhen auf [ha-duplo-train](https://github.com/KostaMadorsky/ha-duplo-train) und [duplo-train-10427-ble2mqtt](https://github.com/micschr0/duplo-train-10427-ble2mqtt), beide MIT-lizenziert.

Dieses Projekt steht in keiner Verbindung zur LEGO Gruppe.

## Lizenz

[MIT](LICENSE)
