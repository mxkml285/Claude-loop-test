# Phase 5: Bestandsaufnahme TCL 55P8L (03.12.2026, App 1.7)

Stand der Listen A bis D: vor der Bereinigung, nur gelesen. Größen aus der Tagesstatistik des Fernsehers (`dumpsys diskstats`), RAM aus `dumpsys meminfo`.

## Durchgeführt (03.12.2026, vom Nutzer freigegeben)

- Deinstalliert: Downloader (samt altem IBO-Installer), Disney+, Platzhalter ARTE/ZDF/ARD/Joyn, `de.smartcomfort.probe`.
- Update entfernt und abgeschaltet: `com.google.android.youtube.tvmusic`, `com.google.android.play.games`,
  `com.tcl.magiconnectfree`, `com.amazon.amazonvideo.livingroom`.
- Nicht dauerhaft möglich: `com.tcl.exhibit`. TCLs Update-Dienst `com.tcl.ttvs` hat die App gut eine Minute nach dem
  Neustart wieder installiert und eingeschaltet. So belassen, damit er sie nicht immer wieder neu lädt.
  Bei `com.tcl.magiconnectfree` (ebenfalls TCL) kann das auch noch passieren.
- Google-Werbe-ID gelöscht, Fernseher einmal neu gestartet.

| Wert | Vorher | Nachher |
|---|---|---|
| Pakete installiert (davon abgeschaltet) | 170 (0) | 163 (4) |
| Freier Speicher | 17 460 196 KB | 17 897 476 KB (+427 MB, gemessen mit wieder installiertem T-Exhibition; Teil davon durch den Neustart) |
| RAM verfügbar, nach derselben Startrunde | 655 MB | 794 MB (+139 MB) |
| Auslagerung (zRAM) belegt, nach derselben Startrunde | 85 % | 60 % |
| Kaltstart IBO | 671 / 529 / 530 ms | 660 / 536 / 521 ms |
| Kaltstart YouTube | 930 / 801 / 739 ms | 1013 / 747 / 740 ms |
| Kaltstart Netflix | 825 / 716 / 680 ms | 893 / 680 / 690 ms |
| Kaltstart TCL Channel | 796 / 804 / 633 ms | 916 / 633 / 766 ms |

Direkt vor dem Neustart waren 677 MB RAM verfügbar: Der RAM-Gewinn kommt fast ganz vom Neustart und nimmt mit
der Laufzeit wieder ab. Die Startzeiten sind im Rahmen der Streuung gleich. CPU nicht verglichen (vorher
Bildschirmschoner, nachher Startseite).

Rückgängig: `adb shell pm enable PAKET` für die vier Werksapps, die anderen über den Play Store.
Die IBO-App liegt als Sicherung in `~/Desktop/SmartComfort-Backup/phase5-vorher/ibo/`.

## Vorher-Messung

| Wert | Vorher |
|---|---|
| Interner Speicher | 21 GB, davon 17 GB frei (17 458 688 KB) |
| RAM verfügbar | 655–733 MB von 2,39 GB |
| Auslagerung (zRAM) belegt | 83–85 % |
| Laufzeit seit letztem Neustart | 6 Tage 18 Std. |
| CPU im Bildschirmschoner | 23 %, davon Hey Google rund 26 % eines Kerns |
| Kaltstart IBO (3 Messungen) | 671 / 529 / 530 ms |
| Kaltstart YouTube | 930 / 801 / 739 ms |
| Kaltstart Netflix | 825 / 716 / 680 ms |
| Kaltstart TCL Channel | 796 / 804 / 633 ms |

Kaltstart = Zeit bis zum ersten Bild (`am start -W` nach `force-stop`), nicht bis alle Inhalte geladen sind.

## Installationsreste

`Android/data/com.tech.downloader/files/Downloader/…iboupdate.apk`, 82 MB: alter IBO-Installer vom 26.11. Weitere APK-Reste: keine gefunden.

## Datenschutz

- Google-Werbe-ID ist aktiv und löschbar.
- TCL-Programm für Nutzungserfahrung: `tcl_uxp_status = 0`, also nicht zugestimmt. Der Dienst `com.tcl.ttvs` enthält trotzdem Statistik-Bausteine; was er sendet, wurde nicht gemessen.
- Google „Nutzung & Diagnose“: Status per adb nicht lesbar.

## Rückweg

- Vor jedem Schritt: `adb shell pm list packages -d` sichern, danach nur eine App je Schritt.
- Abgeschaltete App wieder einschalten: `adb shell pm enable PAKET`.
- Werksapps: `pm uninstall-system-updates PAKET` entfernt nur das Update; die Werksversion bleibt auf dem Fernseher, Updates kommen aus dem Play Store bzw. von TCL.
- Selbst installierte Apps: Neuinstallation aus dem Play Store (Anmeldung nötig).
- Werbe-ID: unter derselben Einstellung neu erzeugbar.

## A: Sicher entfernbar (11)

| App | Paket | App MB | Daten MB | davon Cache MB | RAM MB | Hinweis |
|---|---|---|---|---|---|---|
| ARTE | `tv.arte.plus7` | 0 | 0 | 0 | 0 | archivierter Platzhalter |
| ZDF | `com.zdf.android.mediathek` | 0 | 0 | 0 | 0 | archivierter Platzhalter |
| Prime Video | `com.amazon.amazonvideo.livingroom` | 27 | 1 | 1 | 0 | nie benutzt |
| ARD Mediathek | `de.swr.avp.ard.tv` | 0 | 0 | 0 | 0 | archivierter Platzhalter |
| YouTube Music | `com.google.android.youtube.tvmusic` | 5 | 0 | 0 | 0 | nie benutzt |
|  | `de.smartcomfort.probe` | 0 | 0 | 0 | 0 | unsere alte Test-App, Rest im zweiten Profil |
| Joyn | `de.prosiebensat1digital.seventv` | 1 | 0 | 0 | 0 | archivierter Platzhalter |
| MagiConnect | `com.tcl.magiconnectfree` | 25 | 0 | 0 | 0 | TCL-Handyverbindung, nie gestartet |
| T-Exhibition | `com.tcl.exhibit` | 86 | 0 | 0 | 0 | Vorführmodus für Läden, nie gestartet |
| Google Play Games | `com.google.android.play.games` | 20 | 1 | 0 | 0 | nie benutzt |
| Downloader | `com.tech.downloader` | 82 | 101 | 13 | 0 | Downloader; hat nur den IBO-Installer geholt, aus dem Play Store jederzeit wieder ladbar |

## B: Deine Entscheidung (4)

| App | Paket | App MB | Daten MB | davon Cache MB | RAM MB | Hinweis |
|---|---|---|---|---|---|---|
| AirPlayLaunchService | `com.tcl.airplay2` | 0 | 0 | 0 | 8 | AirPlay vom iPhone/Mac |
|  | `com.mediatek.airplaydaemon` | 0 | 33 | 0 | 6 | AirPlay vom iPhone/Mac |
|  | `com.mediatek.AirplayAPK` | 0 | 0 | 0 | 0 | AirPlay vom iPhone/Mac |
| Disney+ | `com.disney.disneyplus` | 71 | 15 | 8 | 0 | einmal 16 s geöffnet; Anmeldung ginge verloren |

## C: Abschaltbar, aber ohne Gewinn (13)

| App | Paket | App MB | Daten MB | davon Cache MB | RAM MB | Hinweis |
|---|---|---|---|---|---|---|
| Showmode | `com.tcl.esticker` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| MoPA Ginga Service | `tv.mopa.ginga` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Market Feedback Agent | `com.google.android.feedback` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Funktioniert mit Alexa | `com.tcl.smartalexa` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Basic Daydreams | `com.android.dreams.basic` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Logkit | `com.tcl.logkit` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Diagnosis | `com.tcl.repairguide` | 0 | 1 | 1 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Druck-Spooler | `com.android.printspooler` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Google Kalender-Synchronisierung | `com.google.android.syncadapters.calendar` | 7 | 1 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Bedienungsanleitung | `com.tcl.ocean.instructions` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| Gallerie | `com.tcl.gallery` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| T-Solo | `com.tcl.t_solo` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |
| TCL Home Passive | `com.tcl.tv.tclhome_passive` | 0 | 0 | 0 | 0 | läuft nicht, liegt in der schreibgeschützten Systempartition: Abschalten brächte nichts |

## D: Erhalten (System, gewünschte Apps oder Abhängigkeiten) (142)

| App | Paket | App MB | Daten MB | davon Cache MB | RAM MB | Hinweis |
|---|---|---|---|---|---|---|
| MediaPlayerIbo | `com.ibostore.meplayerib4k` | 135 | 51 | 51 | 128 |  |
| YouTube | `com.google.android.youtube.tv` | 86 | 11 | 9 | 127 |  |
| Google TV | `com.google.android.apps.tv.launcherx` | 52 | 42 | 38 | 96 | Google-TV-Systemrollen, Knopf auf unserer Startseite |
| Netflix | `com.netflix.ninja` | 109 | 2 | 1 | 93 |  |
| Google Play Store | `com.android.vending` | 66 | 21 | 9 | 85 |  |
| Google Play-Dienste | `com.google.android.gms` | 144 | 73 | 9 | 85 |  |
| Google | `com.google.android.katniss` | 51 | 15 | 12 | 69 | Hey Google |
| Einstellungen | `com.android.tv.settings` | 56 | 2 | 2 | 64 |  |
|  | `de.smartcomfort.app` | 1 | 22 | 13 | 54 |  |
| Ambient Mode | `com.google.android.apps.tv.dreamx` | 36 | 13 | 1 | 51 | Bildschirmschoner, mit Assistant und Google TV verbunden |
| System-UI | `com.android.systemui` | 0 | 1 | 1 | 39 |  |
| TV | `com.tcl.tv` | 36 | 7 | 7 | 27 |  |
| TCSCore | `com.tcl.ttvs` | 49 | 6 | 1 | 24 | TCL-Kerndienst, von rund 30 Apps inkl. Einstellungen und TCL Channel benutzt, enthält App-Updates |
| Google Cast | `com.google.android.apps.mediashell` | 203 | 3 | 2 | 22 | Google Cast; der Google Assistant ist damit verbunden |
|  | `com.android.providers.media.module` | 0 | 2 | 0 | 21 |  |
| TvInputService | `com.tcl.tvinput` | 0 | 0 | 0 | 15 |  |
| T_IME | `com.tcl.inputmethod.international` | 0 | 0 | 0 | 15 |  |
|  | `com.android.bluetooth` | 0 | 1 | 0 | 14 |  |
| TCL_TIAS | `com.tcl.interactive` | 0 | 0 | 0 | 10 | HbbTV, von der TV-App benutzt |
|  | `com.google.android.permissioncontroller` | 1 | 0 | 0 | 10 |  |
| Setup-Assistent | `com.google.android.tungsten.setupwraith` | 34 | 3 | 1 | 9 | hält die Systemrolle HOME |
| Android TV Remote Service | `com.google.android.tv.remote.service` | 7 | 0 | 0 | 8 |  |
| TclServerBackUp | `com.tcl.systemserver` | 0 | 0 | 0 | 8 |  |
| User Center | `com.tcl.usercenter` | 0 | 0 | 0 | 8 | von fast allen TCL-Apps inkl. Einstellungen benutzt |
| Einstellungsspeicher | `com.tcl.providers.config` | 0 | 0 | 0 | 7 |  |
|  | `com.google.android.ext.services` | 0 | 0 | 0 | 7 |  |
| Quick Panel | `com.tcl.suspension` | 21 | 6 | 6 | 7 | TCL Quick Panel, mit der TV-App verbunden |
| TCL Home | `com.tcl.dashboard` | 0 | 1 | 0 | 6 | TCL-Meldungen, vom System referenziert, nur rund 6 MB |
| Miracast | `com.tcl.miracast` | 0 | 0 | 0 | 6 | mit System-Framework und Systemoberfläche verbunden, nur rund 6 MB |
|  | `com.mediatek.backgrounddetection` | 0 | 0 | 0 | 6 |  |
| Google Partner Setup | `com.google.android.partnersetup` | 0 | 0 | 0 | 5 |  |
|  | `com.mediatek.android.tv.mdns.offload` | 0 | 0 | 0 | 5 |  |
|  | `com.android.keychain` | 0 | 0 | 0 | 5 |  |
|  | `com.android.tv.mdnsoffloadmanager` | 0 | 0 | 0 | 5 |  |
| SpeakerService | `com.mediatek.speakerservice` | 0 | 0 | 0 | 5 |  |
|  | `com.dolby.android.audio.calibration` | 7 | 0 | 0 | 5 |  |
|  | `com.dolby.android.audio.service` | 0 | 0 | 0 | 4 |  |
|  | `com.android.se` | 0 | 0 | 0 | 4 |  |
| Wifi monitor service | `com.mediatek.network` | 0 | 0 | 0 | 4 |  |
|  | `com.mediatek.android.tv.mdns.offload.overlay` | 0 | 0 | 0 | 0 |  |
|  | `com.android.connectivity.resources` | 0 | 0 | 0 | 0 |  |
| Sicherheitsschutz | `com.tcl.guard` | 0 | 1 | 1 | 0 |  |
| tvos-framework-res | `com.tvos` | 0 | 0 | 0 | 0 |  |
|  | `com.android.proxyhandler` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.packageinstaller` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tv.settings.mediatek.resoverlay.subatomic` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.onetimeinitializer` | 0 | 0 | 0 | 0 |  |
|  | `com.android.captiveportallogin` | 0 | 0 | 0 | 0 |  |
|  | `com.android.settings.intelligence` | 0 | 0 | 0 | 0 |  |
| Gboard | `com.google.android.inputmethod.latin` | 39 | 2 | 1 | 0 |  |
|  | `com.android.tv.settings.google.resoverlay` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.overlay.modules.ext.services` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.webview` | 100 | 0 | 0 | 0 | Webansichten vieler Apps |
|  | `com.android.wifi.dialog` | 0 | 0 | 0 | 0 |  |
| Soundeffekte | `com.tcl.hearaid` | 0 | 0 | 0 | 0 | Soundeffekte/Audio |
|  | `android.auto_generated_rro_vendor__` | 0 | 0 | 0 | 0 |  |
| Mitteilungsfenster | `com.tcl.messagebox` | 14 | 0 | 0 | 0 |  |
|  | `com.android.federatedcompute.services` | 0 | 0 | 0 | 0 |  |
|  | `com.android.pacprocessor` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.overlay.modules.permissioncontroller` | 0 | 0 | 0 | 0 |  |
|  | `com.android.managedprovisioning` | 0 | 0 | 0 | 0 |  |
|  | `com.android.nearby.halfsheet` | 0 | 0 | 0 | 0 |  |
|  | `com.android.shell` | 0 | 0 | 0 | 0 |  |
|  | `com.android.providers.userdictionary` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.ext.shared` | 0 | 0 | 0 | 0 |  |
|  | `com.android.cts.priv.ctsshim` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.overlay.modules.permissioncontroller.forframework` | 0 | 0 | 0 | 0 |  |
| Live TV | `com.tcl.channelplus` | 13 | 1 | 1 | 0 | mit TV-App und Einstellungen verbunden |
| Overseaeva | `com.tcl.eva` | 0 | 0 | 0 | 0 |  |
|  | `com.android.networkstack.tethering` | 0 | 0 | 0 | 0 |  |
| Token Manager | `com.netflix.tokenmanager` | 0 | 0 | 0 | 0 |  |
|  | `com.android.providers.settings` | 0 | 0 | 0 | 0 |  |
|  | `com.android.systemui.auto_generated_rro_vendor__` | 0 | 0 | 0 | 0 |  |
| Medienspieler | `com.tcl.ui_mediaCenter` | 0 | 1 | 1 | 0 |  |
|  | `com.android.certinstaller` | 0 | 0 | 0 | 0 |  |
| FactorySettings | `com.tcl.factory.view` | 0 | 0 | 0 | 0 |  |
| Spielassistent | `com.tcl.gamebar` | 0 | 0 | 0 | 0 | Spielassistent, mit TV-App und HDMI-Dienst verbunden |
|  | `com.android.ondevicepersonalization.services` | 0 | 0 | 0 | 0 |  |
| Erstinstallation | `com.tcl.initsetup` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.modulemetadata` | 0 | 0 | 0 | 0 |  |
|  | `com.android.dynsystem` | 0 | 0 | 0 | 0 |  |
|  | `com.mediatek.support.webview` | 0 | 0 | 0 | 0 |  |
|  | `com.android.externalstorage` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.overlay.modules.modulemetadata.forframework` | 0 | 0 | 0 | 0 |  |
|  | `com.tcl.systemui.plugin` | 0 | 0 | 0 | 0 |  |
|  | `com.android.cts.ctsshim` | 0 | 0 | 0 | 0 |  |
|  | `com.android.healthconnect.controller` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tv.settings.vendor.resoverlay` | 0 | 0 | 0 | 0 |  |
| TCL Channel | `com.tcl.waterfall.overseas` | 46 | 11 | 5 | 0 |  |
|  | `com.android.providers.contacts` | 0 | 1 | 0 | 0 |  |
|  | `com.android.providers.media` | 0 | 0 | 0 | 0 |  |
| Google Services Framework | `com.google.android.gsf` | 0 | 0 | 0 | 0 |  |
|  | `com.android.uwb.resources` | 0 | 0 | 0 | 0 |  |
|  | `com.android.statementservice` | 0 | 1 | 0 | 0 |  |
|  | `android.autoinstalls.config.google.gtvpai` | 0 | 0 | 0 | 0 |  |
| Android für Barrierefreiheit | `com.google.android.marvin.talkback` | 0 | 0 | 0 | 0 |  |
|  | `com.android.sdksandbox` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tv.frameworkpackagestubs` | 0 | 0 | 0 | 0 |  |
|  | `com.tcl.globalkeyoverlay` | 0 | 0 | 0 | 0 |  |
|  | `android.auto_generated_rro_product__` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.overlay.gtvsconfigx` | 0 | 0 | 0 | 0 |  |
| Tv Feedback Consent | `com.android.tv.feedbackconsent` | 0 | 0 | 0 | 0 |  |
|  | `com.android.wifi.resources` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tv.overlay.wifi.resources` | 0 | 0 | 0 | 0 |  |
|  | `com.tpa.kb` | 0 | 0 | 0 | 0 |  |
|  | `com.android.hotspot2.osulogin` | 0 | 0 | 0 | 0 |  |
|  | `com.tcl.partnercustomizer` | 0 | 1 | 0 | 0 |  |
|  | `com.android.backupconfirm` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tethering.overlay.gsi` | 0 | 0 | 0 | 0 |  |
|  | `com.android.location.fused` | 0 | 0 | 0 | 0 |  |
|  | `com.android.wallpaperbackup` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tv.overlay.networkstack` | 0 | 0 | 0 | 0 |  |
|  | `com.android.providers.settings.auto_generated_rro_vendor__` | 0 | 0 | 0 | 0 |  |
| AutoPair | `com.tcl.autopair` | 0 | 0 | 0 | 0 |  |
|  | `com.android.htmlviewer` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.overlay.gtvssettingsprovider` | 0 | 0 | 0 | 0 |  |
|  | `com.android.providers.settings.auto_generated_rro_product__` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.overlay.googlewebview` | 0 | 0 | 0 | 0 |  |
|  | `com.google.android.safetycenter.resources` | 0 | 0 | 0 | 0 |  |
|  | `com.android.providers.tv` | 0 | 3 | 0 | 0 |  |
| Android System | `com.android.adservices.api` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tethering.overlay` | 0 | 0 | 0 | 0 |  |
|  | `com.android.companiondevicemanager` | 0 | 0 | 0 | 0 |  |
|  | `com.android.rkpdapp` | 0 | 1 | 0 | 0 |  |
|  | `com.android.health.connect.backuprestore` | 0 | 0 | 0 | 0 |  |
|  | `com.android.intentresolver` | 0 | 0 | 0 | 0 |  |
| Kalenderspeicher | `com.android.providers.calendar` | 0 | 0 | 0 | 0 |  |
| UpdatePeripheral | `com.tcl.UpdatePeripheral` | 0 | 0 | 0 | 0 |  |
| DeviceLockController | `com.android.devicelockcontroller` | 0 | 1 | 0 | 0 |  |
| Speech Recognition and Synthesis from Google | `com.google.android.tts` | 103 | 236 | 1 | 0 | Spracherkennung und Sprachausgabe |
|  | `android` | 0 | 0 | 0 | 0 |  |
| Android System WebView | `com.tcl.android.webview` | 2 | 0 | 0 | 0 |  |
|  | `com.android.networkstack` | 0 | 0 | 0 | 0 |  |
|  | `com.android.virtualmachine.res` | 0 | 0 | 0 | 0 |  |
|  | `com.android.sharedstoragebackup` | 0 | 0 | 0 | 0 |  |
|  | `com.android.vpndialogs` | 0 | 0 | 0 | 0 |  |
| User Agreement | `com.tcl.useragreement` | 50 | 0 | 0 | 0 |  |
|  | `com.android.localtransport` | 0 | 0 | 0 | 0 |  |
|  | `com.android.tv.settings.gms.resoverlay` | 0 | 0 | 0 | 0 |  |
|  | `com.android.inputdevices` | 0 | 0 | 0 | 0 |  |
|  | `com.android.cameraextensions` | 0 | 0 | 0 | 0 |  |
|  | `com.android.providers.downloads` | 0 | 0 | 0 | 0 |  |
