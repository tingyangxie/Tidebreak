"""Tidebreak's recording edit list. Run in Tidebreak, with the local source folder as argument.
A normal game build uses the supplied edits directly. Without an argument this checks the bank.
"""
from pathlib import Path
import sys
import wave

OUT = Path("app/src/main/assets")
RATE = 24000
# Keep aligned with the named events and variant counts in Soundscape.
COUNTS = [4, 4, 3, 3, 2, 2, 2, 3, 4, 3, 6, 2, 2, 4, 3, 2, 3, 2, 1, 1, 1, 1]


def filename(group, variant):
    return OUT / ("fx%d%s.wav" % (group, ("" if variant == 0 else chr(97 + variant))))


def check():
    for group, count in enumerate(COUNTS):
        for variant in range(count):
            with wave.open(str(filename(group, variant)), "rb") as src:
                assert (src.getnchannels(), src.getsampwidth(), src.getframerate()) == (1, 2, RATE)
                assert src.getnframes() > 750
    print(sum(COUNTS), "mono PCM samples verified, including four environmental loops.")


if len(sys.argv) == 1:
    check()
    sys.exit(0)

import numpy as np
from scipy import signal
import subprocess
from functools import lru_cache

SOURCES = Path(sys.argv[1])


@lru_cache(maxsize=24)
def load(name):
    command = ["ffmpeg", "-v", "error", "-i", str(SOURCES / (name + ".mp3")), "-t", "124", "-ac", "1",
               "-ar", str(RATE), "-f", "f32le", "-"]
    return np.frombuffer(subprocess.check_output(command), dtype="<f4")


def cut(source, start, end, speed=1., high=55, low=9900, fade=.09, attack=.003):
    x = load(source)[round(start * RATE):round(end * RATE)]
    sos = signal.butter(2, [high, low], btype="bandpass", fs=RATE, output="sos")
    x = signal.sosfilt(sos, x)
    if speed != 1:
        x = signal.resample_poly(x, 100, round(speed * 100))
    x = x / max(1e-5, np.max(np.abs(x)))
    a = min(round(RATE * attack), len(x) // 3)
    f = min(round(RATE * fade), len(x) // 2)
    if a:
        x[:a] *= np.linspace(0, 1, a)
    if f:
        x[-f:] *= np.linspace(1, 0, f)**1.35
    return x


def edit(group, variant, layers, drive=1.35):
    # Layers are (start delay, relative level, isolated recording).
    size = max(round(t * RATE) + len(part) for t, _, part in layers)
    x = np.zeros(size)
    for t, gain, part in layers:
        i = round(t * RATE)
        x[i:i + len(part)] += part * gain
    x = np.tanh(x * drive)
    x *= .86 / np.max(np.abs(x))
    with wave.open(str(filename(group, variant)), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", ""))
        out.writeframes((x * 32767).round().astype("<i2").tobytes())


def loop(group, name, start, length, high, low):
    # Rotate through the overlap. The end is contiguous with the first sample.
    n = round(.85 * RATE)
    x = cut(name, start, start + length + .85, high=high, low=low, fade=0, attack=0)
    fade = np.linspace(0, np.pi / 2, n)
    x[-n:] = np.cos(fade) * x[-n:] + np.sin(fade) * x[:n]
    edit(group, 0, [(0, 1, x[n:])], drive=1.2)


# Select the isolated attack of each historical cannon before the crowd reacts.
# Neighbouring guns are dry transients. Only the main shot carries the long outdoor tail.
blasts = [69.797, 76.072, 87.427, 121.257]
reports = [3.292, 53.790, 69.590, 17.873]
fractures = [1.98, 4.36, 9.62, 16.57]
planks = [10.69, 24.18, 36.70, 28.92]
plunges = [7.835, 10.762, 2.625, 4.997]
waves = [26.46, 45.88, 41.22, 55.36]
clicks = [.412, 12.412, 7.805]
catches = [4.721, 10.455, 6.657]


def fire(index, speed=1):
    t = blasts[index % 4]
    return cut("fort", t - .009, t + .175, speed, 65, 8800, .066)


def distant(index, speed=1):
    t = reports[index % 4]
    return cut("boom", t - .014, t + 1.46, speed, 42, 5200, .45)


def crack(index, speed=1):
    t = fractures[index % 4]
    return cut("crack", t - .057, t + .193, speed, 150, 8500, .06)


def plank(index, speed=1):
    t = planks[index % 4]
    x = cut("wood", t - .032, t + .58, speed, 145, 7200, .125)
    return x * np.exp(-4 * np.maximum(0, np.arange(len(x)) / RATE - .115))


def impact(index, speed=1):
    # Keep the short low-end report below the voice of the splintering planks.
    t = reports[index % 4]
    return cut("boom", t - .012, t + .58, speed, 55, 930, .36)


def splash(index, speed=1):
    t = plunges[index % 4]
    return cut("water", t - .023, t + 1.02, speed, 110, 9400, .24)


def wash(index, speed=1):
    t = waves[index % 4]
    return cut("surf", t - .215, t + 1.39, speed, 80, 8300, .45, .085)


def latch(index, speed=1):
    t = catches[index % 3]
    return cut("latch", t - .018, t + .126, speed, 120, 7900, .04)


def lock(index, speed=1):
    t = clicks[index % 3]
    return cut("lock", t - .012, t + .170, speed, 105, 8000, .065)


def bell(speed, length):
    return cut("bell", .086, .086 + length, speed, 240, 8200, length * .38)


def creak(index, speed=1):
    t = [19.68, 48.9, 37.82][index % 3]
    return cut("timber", t, t + .92, speed, 95, 5200, .29, .056)


for i in range(4):
    edit(0, i, [(0, .86, distant(i, .94 + .035 * i)), (.045, .34, fire(i + 2, .89)),
                (.14 + .014 * i, .27, distant(i + 1, 1.13))])
    edit(1, i, [(0, .87, crack(i, .69)), (.011, .65, plank(i, .73 + .035 * i)),
                (.043, .48, crack(i + 1, .57)), (.003, .62, impact(i, .9)),
                (.092, .18, splash(i, 1.23))])
    edit(8, i, [(0, .96, wash(i, .95 + .033 * i)), (.045, .49, splash(i + 1, .87)),
                (.12, .245, creak(i, 1.04))])
    edit(13, i, [(0, .95, splash(i, 1.16)), (.024, .32, wash(i, 1.45))])


# Six different volleys. Vary the first muzzle, the spacing at the battery,
# and the balance between the sharp report, open-air decay and the carriage.
for i in range(6):
    t = .14 if i % 2 == 0 else 6.38
    speed = [.96, .92, 1.11, 1.09, 1.03, .98][i]
    main = cut("gun", t, t + (1.94 if i % 2 == 0 else 1.08), speed, 44, 8800, .32)
    short = [.042, .046, .075, .025, .051, .088][i]
    delay = [.086, .103, .128, .084, .137, .161][i]
    level = [.84, .75, .4, .34, .60, .58][i]
    edit(10, i, [(0, level, main), (.012, .93 - level * .46, fire(i, .83 + i * .04)),
                 (short, .73, fire(i + 1, .91)), (delay, .62, fire(i + 2, 1.05)),
                 (.026, .87 - level * .48, distant(i, speed)),
                 (delay + .009, .23, distant(i + 3, .96)), (.23, .13, creak(i))], 1.21)

for i in range(3):
    edit(2, i, [(0, .86, plank(i, .75)), (.07, .67, distant(i, .78)),
                (.18, .44, crack(i + 2)), (.355, .52, splash(i, .67)), (.49, .35, wash(i, .87))])
    edit(3, i, [(0, .82, splash(i, .87)), (.065, .5, wash(i, 1.5)),
                (.12, .24, creak(i, 1.23))])
    edit(7, i, [(0, .73, latch(i, .78)), (.006, .27, lock(i, 1.24))])
    edit(9, i, [(0, .78, lock(i, .87)), (.048, .72, latch(i + 1, 1.17))])
    edit(14, i, [(0, .83, creak(i, 1.06 + .12 * i))])
    edit(16, i, [(0, .78, impact(i, .74)), (.005, .89, plank(i, .71)),
                 (.009, .61, crack(i + 1, .78)), (.086, .45, crack(i, .72)),
                 (.08, .32, creak(i, 1.2)), (.159, .27, splash(i, 1.09))])


for i in range(2):
    edit(4, i, [(0, .7, lock(i, .91)), (.09, .52, plank(i, 1.3)), (.18, .24, bell(1.11, .56))])
    edit(5, i, [(0, .5, wash(i, .91)), (.11, .57, bell(.78, 2.45)),
                (.44, .29, bell(.81, 1.73))])
    edit(6, i, [(0, .78, creak(i, .79)), (.115, .62, plank(i + 1, .71)),
                (.34, .58, wash(i + 2, .66))])
    edit(11, i, [(0, .47, cut("pulley", 27.38, 28.28, .88 + .12 * i, 155, 4600, .22, .03)),
                 (.06, .43, splash(i, 1.35)), (.43, .67, latch(i, .74)), (.50, .3, bell(1.08, .9))])
    edit(17, i, [(0, .53, splash(i + 1)), (.064, .45, lock(2 - i)),
                 (.156, .36, bell(.89 + .05 * i, .85))])
edit(12, 0, [(0, 1, cut("sky", .56, 4.15, 1., 41, 8600, 1.4))])
edit(12, 1, [(0, 1, cut("bolt", .70, 4.47, .97, 40, 8200, 1.37))])
edit(15, 0, [(0, 1, cut("gulls", .29, 1.74, .96, 280, 5500, .24, .13))])
edit(15, 1, [(0, 1, cut("gulls", 1.9, 3.42, .88, 280, 5600, .27, .09))])
loop(18, "sea", 1.42, 18.12, 82, 8900)
loop(19, "deck", 2.0, 13.13, 88, 8300)
loop(20, "breeze", 12.3, 12.66, 74, 4900)
loop(21, "downpour", 2.8, 14.67, 100, 8400)
check()
