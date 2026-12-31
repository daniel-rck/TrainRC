# ZugFunk

Web-App für Kleinkinder, die den LEGO DUPLO Zug 10427/10428 per Web Bluetooth steuert. Bedienung, Dateien und Veröffentlichung stehen in `README.md`. Oberfläche, Logik und Bluetooth stecken ohne Build und ohne Abhängigkeiten in `web/index.html`.

- **Jeder Push auf `main` ist sofort live** (Cloudflare Workers Builds, nur statische Dateien). Es gibt keine CI und keine Tests.
- **Sicherheit des Kindes:** Der Zug hält an, sobald die Seite nicht mehr zu sehen ist, und „Trennen“ hält ihn vorher an. Das muss jede Änderung an `drive`, `send` oder der Verbindung erhalten.
- **Kinder können nicht lesen:** Knöpfe zeigen Bilder, Text steht nur in `aria-label`, in der Statuszeile und im Elternbereich. Der Elternbereich öffnet erst nach zwei Sekunden Halten.
- **Web Bluetooth verträgt nur einen Vorgang gleichzeitig.** Befehle an den verbundenen Zug gehen deshalb durch `send()`.
- Die Befehls-Bytes stammen aus den beiden Projekten unter „Dank“ in der README. Ob ein neuer Befehl funktioniert, zeigt nur der echte Zug.
- `sw.js` liefert erst aus dem Cache und holt die neue Fassung im Hintergrund: Eine Änderung ist auf einem Gerät erst beim zweiten Start zu sehen. Eine neue Datei in `web/` gehört in `FILES`, sonst fehlt sie offline.

Ohne Zug lässt sich der Ablauf im Browser prüfen, wenn ein Skript vor dem Laden `navigator.bluetooth.requestDevice` durch ein nachgebautes Gerät ersetzt.

Oberfläche, Kommentare und README sind Deutsch, Commits Englisch nach Conventional Commits.
