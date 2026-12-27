#!/usr/bin/env bash
# Reproduce the three in-game sequences without the skip button. No profile or audio device needed.
set -euo pipefail
cd "$(dirname "$0")/.."
lang=${1:-zh}
case "$lang" in
    zh|en) ;;
    *) echo 'Usage: bash tests/films.sh [zh|en]' >&2; exit 2 ;;
esac
out="build/films/$lang"
mkdir -p "$out"
sh desktop/build.sh --test
encode() {
    local prefix="$out/$2"
    java -Djava.awt.headless=true -cp build/Tidebreak.jar:build/desktop-tests \
        io.tidebreak.FilmReel "$1" 1920 1080 0 "$prefix" "$lang" | \
        ffmpeg -v error -y -f rawvideo -pixel_format bgr24 -video_size 1920x1080 -framerate 30 \
        -i pipe:0 -c:v libx264 -threads 6 -preset fast -crf 15 -pix_fmt yuv420p \
        -vf scale=in_range=pc:out_range=tv:out_color_matrix=bt709 \
        -colorspace bt709 -color_primaries bt709 -color_trc bt709 "$prefix-silent.mp4"
    ffmpeg -v error -y -i "$prefix-silent.mp4" -f s16le -ar 48000 -ac 2 -i "$prefix.pcm" \
        -c:v copy -c:a aac -b:a 224k -movflags +faststart "$prefix.mp4"
    echo "Saved $prefix.mp4"
}
encode 0 first
encode 1 log
encode 2 storm

# Join the raw audio before compression so AAC padding cannot interrupt a transition.
cd "$out"
printf "file '%s-silent.mp4'\n" first log storm > cuts.txt
cat first.pcm log.pcm storm.pcm | ffmpeg -v error -y -f concat -safe 1 -i cuts.txt \
    -f s16le -ar 48000 -ac 2 -i pipe:0 -map 0:v:0 -map 1:a:0 \
    -c:v copy -c:a aac -b:a 224k -movflags +faststart reel.mp4
echo "Saved $out/reel.mp4"
