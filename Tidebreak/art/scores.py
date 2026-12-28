"""Make lightweight game cues from the original offline Sound WAV files."""
from pathlib import Path
import subprocess
import sys
import wave


def prepare(src, index, seconds):
    file, = src.glob('*.wav')
    raw = subprocess.check_output([
        'ffmpeg', '-loglevel', 'error', '-i', str(file),
        '-af', f'afade=t=in:st=0:d=0.035,afade=t=out:st={seconds - .40}:d=0.40',
        '-ar', '24000', '-ac', '2', '-f', 's16le', '-'
    ])
    if len(raw) != seconds * 24000 * 4:
        raise ValueError('Unexpected opening duration')
    output = 'art/score4-v7.wav' if index == 4 else f'app/src/main/assets/score{index}.wav'
    with wave.open(output, 'wb') as out:
        out.setparams((2, 2, 24000, 0, 'NONE', 'NONE'))
        out.writeframes(raw)


def foley(src, prefix, spans):
    take, = src.glob('*.wav')
    for i, (start, length, boost) in enumerate(spans):
        raw = subprocess.check_output([
            'ffmpeg', '-loglevel', 'error', '-ss', str(start), '-i', str(take), '-t', str(length),
            '-af', f'volume={boost}dB,afade=t=in:st=0:d=0.01,afade=t=out:st={length-.07}:d=0.07',
            '-ar', '24000', '-ac', '1', '-f', 's16le', '-'
        ])
        with wave.open(f'app/src/main/assets/{prefix}{i}.wav', 'wb') as out:
            out.setparams((1, 2, 24000, 0, 'NONE', 'NONE'))
            out.writeframes(raw)


for i, name in enumerate(('first', 'log', 'storm')):
    prepare(Path(sys.argv[1]) / name, i, 13 if i == 2 else 12)


foley(Path(sys.argv[1]) / 'desk', 'desk', ((.27, 1.42, 16), (2.50, 1.95, 15), (5.33, .61, 2)))

if len(sys.argv) > 2:
    folder = Path(sys.argv[2])
    prepare(folder / 'score', 3, 36)
    # Wing beats, taut canvas, passing iron shot, a splintering mast.
    foley(folder / 'foley', 'passage',
          ((.20, 1.43, 12), (3.15, 2.26, 3), (6.31, 1.21, 4), (8.85, 1.59, 4)))
    # Broadside, open water echo, deep concussion under the plume.
    foley(folder / 'guns', 'guns', ((.63, 2.76, 1), (4.02, 3.17, 9), (8.44, 1.97, 2)))

if len(sys.argv) > 3:
    prepare(Path(sys.argv[3]) / "score", 4, 56)
