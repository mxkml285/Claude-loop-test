#!/bin/bash
# Rebuilds res/raw/huberman_seed.txt, the start list of Huberman Lab episodes built into the app.
# Only needed for a new app version; the TV adds new episodes itself from the channel feed.
# Reads metadata only (id, length, title) with yt-dlp; nothing is downloaded.
# Kept: full uploads of at least 30 minutes, no trailers. Shorts are not on the /videos tab.
set -euo pipefail
cd "$(dirname "$0")/.."
yt-dlp --flat-playlist --print "%(id)s	%(duration)s	%(title)s" "https://www.youtube.com/@hubermanlab/videos" \
  | awk -F'\t' '$2 ~ /^[0-9]+$/ && $2>=1800 && tolower($3) !~ /trailer|teaser/ {print $1"\t"$2}' > res/raw/huberman_seed.txt
echo "$(wc -l < res/raw/huberman_seed.txt | tr -d ' ') Folgen in res/raw/huberman_seed.txt"
