#!/bin/bash
# Rebuilds the start lists of the YouTube shuffle pages built into the app:
#   tools/youtube-seed.sh huberman   -> res/raw/huberman_seed.txt (@hubermanlab, at least 30 minutes)
#   tools/youtube-seed.sh kml        -> res/raw/kml_seed.txt      (@djkml285, at least 20 minutes)
# Only needed for a new app version; the TV adds new uploads itself from the channel feed.
# Reads metadata only (id, length, title) with yt-dlp; nothing is downloaded.
# Kept: uploads of the minimum length, no trailers. Shorts are not on the /videos tab.
set -euo pipefail
cd "$(dirname "$0")/.."
case "${1:-}" in
  huberman) handle=hubermanlab; min=1800 ;;
  kml) handle=djkml285; min=1200 ;;
  *) echo "Aufruf: $0 huberman|kml"; exit 1 ;;
esac
out="res/raw/${1}_seed.txt"
yt-dlp --flat-playlist --print "%(id)s	%(duration)s	%(title)s" "https://www.youtube.com/@$handle/videos" \
  | awk -F'\t' -v min="$min" '$2 ~ /^[0-9]+$/ && $2>=min && tolower($3) !~ /trailer|teaser/ {print $1"\t"$2}' > "$out"
echo "$(wc -l < "$out" | tr -d ' ') Videos in $out"
