"""Make lightweight game cues from the three original offline Sound WAV files."""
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
    with wave.open(f'app/src/main/assets/score{index}.wav', 'wb') as out:
        out.setparams((2, 2, 24000, 0, 'NONE', 'NONE'))
        out.writeframes(raw)


for i, name in enumerate(('first', 'log', 'storm')):
    prepare(Path(sys.argv[1]) / name, i, 13 if i == 2 else 12)


# Isolated map, nib and seal effects are mixed separately so they survive the music toggle.
desk, = (Path(sys.argv[1]) / 'desk').glob('*.wav')
for i, (start,length,boost) in enumerate(((.27,1.42,16),(2.50,1.95,15),(5.33,.61,2))):
    raw = subprocess.check_output([
        'ffmpeg', '-loglevel', 'error', '-ss', str(start), '-i', str(desk), '-t', str(length),
        '-af', f'volume={boost}dB,afade=t=in:st=0:d=0.01,afade=t=out:st={length-.07}:d=0.07',
        '-ar', '24000', '-ac', '1', '-f', 's16le', '-'
    ])
    with wave.open(f'app/src/main/assets/desk{i}.wav', 'wb') as out:
        out.setparams((1, 2, 24000, 0, 'NONE', 'NONE'))
        out.writeframes(raw)
