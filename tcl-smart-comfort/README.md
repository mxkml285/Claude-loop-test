# TCL Smart Comfort

Zeitgesteuerte Helligkeit und Eye Care für den TCL 55P8L (Google TV), als eigenständige App auf dem
Fernseher. Kein Root, kein Bootloader-Unlock, keine Firmware- oder Factory-Menu-Änderung.

**Stand: App 1.0 läuft auf dem TV** (installiert am 26.11.2026). Prüfergebnisse:
[docs/PRUEFERGEBNIS.md](docs/PRUEFERGEBNIS.md).

## Plan
| Zeit | Helligkeit | Eye Care |
|---|---|---|
| 07–17 Uhr | 60 | aus |
| 17–18 Uhr | 20 | aus |
| 18–07 Uhr | 20 | an |

Immer in `Europe/Berlin`. Nur bei Quelle **Google-TV-Apps** (TCL-ID 21) und **Tuner** (1/2). Bei HDMI 1–4
(PS5 = HDMI 2), AV oder unbekannter Quelle ändert die App nichts. Soundbar/CEC/Audio fasst sie nie an.

## So arbeitet die App
- Jede Minute ein nicht weckender Takt (`AlarmManager.RTC`). Er weckt den TV also nie aus dem Standby.
- Angewendet wird nur bei einem **Ereignis**: Planwechsel (07/17/18 Uhr), Quellen- oder Bildmoduswechsel,
  Aufwachen aus Standby, Neustart, „Jetzt anwenden“. Dazwischen bleibt eine Änderung mit der Fernbedienung stehen.
- Werte werden mit `act = EXEC` gesetzt, also nicht in die Bild-Voreinstellungen des TV gespeichert.
- **Firmware-Sperre:** Nur bei Fingerprint `…UTT2.250416.001/AU02…` und SHA-256 der TCL-jar wie geprüft.
  Nach einem TCL-Update zeigt die App „Gesperrt“ und tut nichts, bis `tools/tv-probe.sh` neu gelaufen ist.
- Bedienung in der App: **Pausieren/Einschalten**, **Jetzt anwenden**, Status und letzte Aktionen.

## Bauen und installieren (Mac)
```bash
app/build.sh                                   # testet den Plan, baut app/build/smartcomfort.apk
adb connect <tv-ip>:5555
adb install -r app/build/smartcomfort.apk
adb uninstall de.smartcomfort.app              # restlos entfernen
```

**Einmalig nach der ersten Installation (TCL-Autostart):** TCLs „Sicherheitsschutz“ (TGuard) verhindert, dass
die App nach einem Neustart oder nach dem Beenden wieder anläuft. Dann fallen die Takte und die Home-Taste aus.
Diese Firmware zeigt dafür keinen Schalter, deshalb wird der Autostart per ADB erlaubt, nur für diese App:
```bash
adb shell cmd appops set de.smartcomfort.app AUTO_START allow
adb shell cmd appops set de.smartcomfort.app ASSOC_START allow
# rückgängig: dieselben Befehle mit "default" statt "allow" (oder App deinstallieren)
```
Startseite per Home-Taste: Einstellungen → System → Bedienungshilfen → „Smart Comfort Startseite“ an.
Derselbe Dienst belegt zwei Fernbedienungstasten neu: **Videotaste** (weiß, unter Netflix, Code 4057) →
MediaPlayer IBO, **TV-Taste** (schwarz, unter Home, Code 4001) → HDMI 2 (PS5). Ausschalten macht Home-,
Video- und TV-Taste wieder zu den normalen TCL-/Google-TV-Tasten.

**Ab App 1.3** (ebenfalls über diesen Dienst):
- **123-Taste** (Code 4056): kurz = Eye Care an/aus mit Hinweis oben im Bild (auch beim Spielen),
  lang (0,6 s) = Control Center. Der Nummernblock ist über diese Taste nicht mehr erreichbar.
- **Control Center:** Helligkeit 0–100, Eye Care, Automatik, Sleep-Timer 15/30/60/90 Min, „Bildschirm aus,
  Ton läuft weiter“ (startet TCLs eigenes „Nur Ton“). Erscheint rechts über dem laufenden Bild (IBO, TV und
  PS5 laufen weiter), schließt nach 20 s ohne Taste. Zeigt die echten Werte des Fernsehers. Manuelle
  Änderungen bleiben bis zum nächsten Planwechsel, Quellenwechsel oder Aufwachen.
- **Red Mode (App 1.4):** rote Farbtaste (R, Code 183) = an/aus mit Hinweis oben im Bild; im Control Center
  Schalter (OK) und Intensität 20–100 % (◂ ▸ in derselben Zeile). Nutzt TCLs eigenen „RGB-Modus: Nur Rot“ (Grün und Blau aus, echte
  Kanalsteuerung, wirkt in allen Apps); Intensität = Kontrast. Vorherige Werte werden gespeichert und beim
  Ausschalten zurückgeschrieben, nichts wird in den Bildvoreinstellungen gespeichert. Auf HDMI (PS5) nie aktiv.
  Kein Zeitplan. TCLs Filter wirkt nur aufs Videobild; Startseite, Control Center und Statusanzeige färbt die
  App deshalb selbst rot (Farbmatrix: Helligkeit → Rot, Grün/Blau 0, gleiche Intensität).
- **Sprachbefehle (App 1.5):** „Hey Google, aktiviere/deaktiviere Red Mode“, „aktiviere/deaktiviere Eye Care“,
  „öffne Control Center“, „öffne Fernsehen“ (IBO), „mach die PlayStation an“ (HDMI 2; die PS5 wacht per CEC auf,
  wenn sie es erlaubt). Google TV kennt keine eigenen Sprachbefehle für fremde Apps; deshalb liest der
  Bedienungshilfe-Dienst nur den vom Assistant angezeigten erkannten Satz, führt unseren Befehl aus und schließt
  Googles Antwort mit Zurück. Andere Apps werden nicht gelesen, nichts wird gespeichert oder gesendet.
- **Wellness-Karussell (App 1.7):** vier Inhalte unten rechts: Stretching, Meditation, NSDR, Breathing.
  Standard 07–18 Uhr Stretching, 18–07 Uhr Meditation; links/rechts wählt jederzeit alle vier (rechts läuft
  im Kreis, links von der ersten Seite führt zur Nachbarkachel). OK spielt das Video im Vollbild direkt vom
  internen Speicher (Media3 ExoPlayer), ohne Internet, YouTube oder Mac. Im Player: OK Pause, links/rechts
  ±10 s (gedrückt halten: 30-s-Schritte), hoch/runter zeigt die Steuerung, sie blendet nach 4 s aus; Zurück
  oder Videoende = Startseite. Das Control Center zeigt, wie viele Videos vorhanden sind.
- **Ein Video austauschen** (Mac, ohne Neuinstallation; andere Formate werden vorher in H.264/AAC umgewandelt,
  das alte Video bleibt, bis das neue vollständig da ist):
  `tools/wellness-video.sh stretching|meditation|nsdr|breathing VIDEO.mp4`, Übersicht: `tools/wellness-video.sh status`.
  Die Videos liegen im App-Ordner: App-Updates behalten sie, eine Deinstallation löscht sie.
- **Huberman Lab (App 1.8):** fünfte Seite im Wellness-Karussell (rechts nach Breathing). OK öffnet eine
  zufällige Podcast-Folge des offiziellen Kanals @hubermanlab in der YouTube-App (eigenes Konto, Premium).
  Nur Videos ab 30 Minuten, keine Shorts, Trailer oder Clips; gewählte Folgen werden gemerkt und erst wieder
  gezogen, wenn alle einmal dran waren. Zurück während der Folge = Startseite (sonst bleibt Zurück unverändert).
  Kein API-Schlüssel: Die App bringt eine Startliste mit (`res/raw/huberman_seed.txt`, 444 Folgen am
  10.12.2026, neu erzeugen mit `app/tools/youtube-seed.sh huberman`) und liest höchstens alle 12 Stunden den
  öffentlichen Kanal-Feed; die Länge neuer Videos kommt von ihrer YouTube-Seite. Nichts wird heruntergeladen,
  die Liste belegt wenige KB. Dafür braucht die App seit 1.8 die Internet-Berechtigung (nur diese Abfragen;
  der Wellness-Player bleibt offline).
- **kmL Music Sets (App 1.9):** sechste Seite im Wellness-Karussell (rechts nach Huberman Lab). OK spielt ein
  zufälliges DJ-Set vom eigenen Kanal @djkml285 in der YouTube-App, gleiche Regeln wie bei Huberman Lab:
  keine Wiederholung bis alle Sets einmal liefen, neue Uploads kommen über den Kanal-Feed von selbst dazu
  (nur ab 20 Minuten, also keine Shorts oder Teaser), Zurück = Startseite. Startliste: 5 Sets am 10.12.2026,
  neu erzeugen mit `app/tools/youtube-seed.sh kml` (für Huberman: `youtube-seed.sh huberman`).
- **Werte halten:** TCL lädt beim Videostart den im Bildmodus gespeicherten Wert neu. Die App prüft alle 5 s
  und stellt den gewünschten Wert wieder her (nur bei Apps/Tuner, nie bei HDMI). Änderungen im TCL-Bildmenü
  werden dadurch ebenfalls zurückgestellt; zum Ändern das Control Center nehmen.
- **PS5 automatisch:** PS5 an → HDMI 2 (nach 2 s stabil), PS5 Ruhemodus/aus → Startseite (nach 6 s stabil),
  danach gilt wieder der Zeitplan. Erkannt über Androids HDMI-Eingangsstatus, es werden keine CEC-Befehle gesendet.

Der Sleep-Timer braucht einmalig eine Freigabe (ohne sie zeigt das Control Center „keine Berechtigung“):
```bash
adb shell pm grant de.smartcomfort.app android.permission.WRITE_SECURE_SETTINGS
# rückgängig: adb shell pm revoke de.smartcomfort.app android.permission.WRITE_SECURE_SETTINGS
```
Braucht JDK 17 (`brew install openjdk@17`) und das Android-SDK mit `platforms;android-34` und
`build-tools;34.0.0`.

| Pfad | Inhalt |
|---|---|
| `app/` | die TV-App (Quellcode, Plan-Tests, Build-Skript, Banner) |
| `probe-app/` | Prüf-App, die den App-Zugriff auf den TCL-Dienst bestätigt hat |
| `tools/tv-probe.sh` | Prüfskript für den Mac, ändert am TV nichts |
| `docs/GERAETEPRUEFUNG.md` | Wireless ADB einrichten, Prüfablauf |
| `docs/PRUEFERGEBNIS.md` | Ergebnisse am echten TV |
