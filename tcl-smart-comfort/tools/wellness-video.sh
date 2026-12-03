#!/bin/bash
# Puts one wellness video on the TV or replaces it. No reinstall of the app needed.
#   tools/wellness-video.sh stretching|meditation|nsdr|breathing  VIDEO.mp4
#   tools/wellness-video.sh status
# The source file is never changed. H.264 (8 bit, up to 1080p) with AAC is copied as it is, anything else
# is converted in a temporary folder first. The old video stays until the new one has arrived completely.
set -euo pipefail
TV=${TV:-192.168.178.58:5555}
DIR=/sdcard/Android/data/de.smartcomfort.app/files/wellness
RESERVE_MB=1024
tv() { adb -s "$TV" shell "$@" </dev/null; }

adb connect "$TV" >/dev/null 2>&1 || true
adb -s "$TV" get-state >/dev/null 2>&1 || { echo "Fernseher nicht erreichbar ($TV). Ist er an?"; exit 1; }

if [ "${1:-}" = status ]; then tv "ls -l $DIR; df -h /data | tail -1"; exit; fi
case "${1:-}" in stretching|meditation|nsdr|breathing) ;; *) sed -n '3,4p' "$0"; exit 2 ;; esac
NAME=$1; SRC=${2:?Videodatei fehlt}
[ -f "$SRC" ] || { echo "Nicht gefunden: $SRC"; exit 1; }
probe() { ffprobe -v error -select_streams "$1" -show_entries "stream=$2" -of default=nw=1:nk=1 "$SRC" | head -1; }

V=$(probe v:0 codec_name); PIX=$(probe v:0 pix_fmt); H=$(probe v:0 height); A=$(probe a:0 codec_name)
FMT=$(ffprobe -v error -show_entries format=format_name -of default=nw=1:nk=1 "$SRC")
if [ "$V" = h264 ] && [ "$PIX" = yuv420p ] && [ "$H" -le 1080 ] && [ "$A" = aac ] && [[ "$FMT" == *mp4* ]]; then
  echo "$NAME: H.264/AAC, ${H}p, wird unverändert kopiert"
else
  TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
  echo "$NAME: $V/$PIX/$A, ${H}p, wird in H.264/AAC umgewandelt ..."
  ffmpeg -v error -stats -nostdin -i "$SRC" -map 0:v:0 -map 0:a:0 -vf "scale=-2:'min(1080,ih)'" \
    -c:v libx264 -profile:v high -level 4.1 -pix_fmt yuv420p -preset medium -crf 21 -g 120 \
    -c:a aac -b:a 160k -ac 2 -movflags +faststart "$TMP/v.mp4"
  SRC="$TMP/v.mp4"
fi

SIZE=$(stat -f %z "$SRC")
FREE_KB=$(tv "df -k /data | tail -1" | awk '{print $4}')
if [ $((SIZE / 1024 + RESERVE_MB * 1024)) -gt "$FREE_KB" ]; then
  echo "Zu wenig Platz: Video $((SIZE / 1000000)) MB, frei $((FREE_KB / 1024)) MB (1 GB bleibt immer frei)"; exit 1
fi
# The app must create its folder itself: one made by adb belongs to adb and the app cannot read it.
tv "[ -d $DIR ]" || { echo "Ordner fehlt: erst die Startseite auf dem Fernseher einmal öffnen."; exit 1; }
trap 'tv "rm -f $DIR/$NAME.part" || true; [ -z "${TMP:-}" ] || rm -rf "$TMP"' EXIT
adb -s "$TV" push "$SRC" "$DIR/$NAME.part"
WANT=$(shasum -a 256 "$SRC" | cut -c1-64)
GOT=$(tv "sha256sum $DIR/$NAME.part" | cut -c1-64)
[ "$WANT" = "$GOT" ] || { echo "Übertragung fehlerhaft, das alte Video bleibt."; exit 1; }
tv "chmod 644 $DIR/$NAME.part && mv -f $DIR/$NAME.part $DIR/$NAME.mp4"
echo "$NAME: fertig, $((SIZE / 1000000)) MB, Prüfsumme stimmt"
