#!/bin/sh
set -eu
mkdir -p "$2"
for title in Playthrough Trailer; do
  case $title in
    Playthrough) rate=2550k; buffer=4250k; gop=60 ;;
    Trailer) rate=9500k; buffer=16500k; gop=120 ;;
  esac
  ffmpeg -nostdin -n -hide_banner -v error -i "$1/$title.mp4" \
    -map 0:v:0 -map 0:a:0 -map '0:s?' -map_chapters 0 -c:a copy -c:s copy \
    -c:v libx264 -preset medium -crf 18 -maxrate "$rate" -bufsize "$buffer" \
    -g "$gop" -threads 6 -pix_fmt yuv420p -movflags +faststart "$2/$title.mp4"
  ffprobe -v error -show_entries stream=codec_name,width,height,nb_frames:format=duration,size -of compact "$2/$title.mp4"
done
