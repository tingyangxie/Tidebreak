#!/usr/bin/env bash
# Export features with a live landing, or the three short films and their reel.
set -euo pipefail
cd "$(dirname "$0")/.."
lang=${1:-zh}
which=${2:-all}
case "$which" in
    all|showcase|gale|shorts) ;;
    *) echo 'Usage: bash tests/films.sh [zh|en] [all|showcase|gale|shorts]' >&2; exit 2 ;;
esac
case "$lang" in
    zh|en) ;;
    *) echo 'Usage: bash tests/films.sh [zh|en] [all|showcase|gale|shorts]' >&2; exit 2 ;;
esac
out="build/films/$lang"
mkdir -p "$out"
sh desktop/build.sh --test
encode() {
    local prefix="$out/$2" fps=30 mix=anull
    local cuts=()
    if [[ $2 == showcase ]]; then cuts=(-force_key_frames 36); fi
    # Let the sea continue through the handoff. Only the recording needs a tail fade.
    if [[ $2 == showcase || $2 == gale ]]; then
        fps=60
        mix=afade=t=out:st=37.32:d=0.68
    fi
    java -Djava.awt.headless=true -cp build/Tidebreak.jar:build/desktop-tests \
        io.tidebreak.FilmReel "$1" 1920 1080 0 "$prefix" "$lang" normal "$fps" | \
        ffmpeg -v error -y -f rawvideo -pixel_format bgr24 -video_size 1920x1080 -framerate "$fps" \
        -i pipe:0 -c:v libx264 -threads 6 -preset medium -crf 16 -pix_fmt yuv420p \
        -vf scale=in_range=pc:out_range=tv:out_color_matrix=bt709 \
        ${cuts[@]+"${cuts[@]}"} -colorspace bt709 -color_primaries bt709 -color_trc bt709 "$prefix-silent.mp4"
    ffmpeg -v error -y -i "$prefix-silent.mp4" -f s16le -ar 48000 -ac 2 -i "$prefix.pcm" \
        -c:v copy -af "$mix" -c:a aac -b:a 224k -movflags +faststart "$prefix.mp4"
    echo "Saved $prefix.mp4"
    if [[ $2 == showcase ]]; then
        # A closed GOP at landfall keeps the menu out of the standalone trailer.
        ffmpeg -v error -y -i "$prefix-silent.mp4" -c:v copy -frames:v 2160 "$out/trailer-silent.mp4"
        ffmpeg -v error -y -i "$out/trailer-silent.mp4" -f s16le -ar 48000 -ac 2 -t 36 -i "$prefix.pcm" \
            -c:v copy -af afade=t=out:st=35.32:d=0.68 -c:a aac -b:a 224k -movflags +faststart "$out/trailer.mp4"
        echo "Saved $out/trailer.mp4"
    fi
}
if [[ $which == all || $which == showcase ]]; then encode 4 showcase; fi
if [[ $which == showcase ]]; then exit 0; fi
if [[ $which != shorts ]]; then encode 3 gale; fi
if [[ $which == gale ]]; then exit 0; fi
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
