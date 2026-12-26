"""Generate original mono effects using filtered noise and pitch sweeps."""
import math, random, struct, wave
rng = random.Random(412)
rate = 22050
for k, duration in enumerate([.43, .19, .82, .32, .38, .78, .85, .082]):
    samples = bytearray()
    low = phase = 0
    for n in range(int(duration * rate)):
        u = n / (duration * rate)
        noise = rng.uniform(-1, 1)
        low += (noise - low) * [.11, .32, .055, .15, .23, .1, .13, .5][k]
        freq = [125-91*u, 260-155*u, 93-58*u, 90+380*u,
                370+650*u, 310+670*u, 270-198*u, 680-280*u][k]
        phase += 2 * math.pi * freq / rate
        tone = math.sin(phase)
        value = [2.8*low + tone*.51 + noise*.25, low*1.6 + tone*.3,
                 4*low + tone*.45 + noise*.12, (2*low+.14*tone)*math.sin(u*math.pi),
                 tone*.43, .41*tone+.24*math.sin(phase*2.01)+low*.38,
                 .45*tone+low, low*.3+.36*tone][k]
        env = min(1,n/65) * (1-u)**(2.5 if k<3 else 1)
        samples += struct.pack('<h', int(math.tanh(value*env)*23800))
    with wave.open('app/src/main/assets/fx%d.wav' % k,'wb') as out:
        out.setparams((1, 2, rate, 0, 'NONE', ''))
        out.writeframes(samples)

# Breaking surf and the gun crew's short mechanical ready click.
for k,duration in [(8,.86),(9,.105)]:
    low=slow=0
    samples=bytearray()
    for n in range(int(rate*duration)):
        t=n/rate
        f=t/duration
        low+=(rng.uniform(-1,1)-low)*(.18+.38*f)
        slow+=(low-slow)*.035
        if k==8:
            v=(low+slow*4)*min(1,f*12)*(1-f)**1.6
        else:
            v=(.8*low+.26*math.sin(t*6440))*math.exp(-55*(t%.055))
        samples+=struct.pack('<h',int(math.tanh(v)*19400))
    with wave.open('app/src/main/assets/fx%d.wav'%k,'wb') as out:
        out.setparams((1,2,rate,0,'NONE',''))
        out.writeframes(samples)


# Independent non-musical cues. A salvo has three short transients that line
# up with release ticks, so a missed shot is audible even off the screen.
for k, duration in [(10, .72), (11, .54), (12, 1.45)]:
    samples = bytearray()
    low = rumble = 0
    for n in range(int(rate * duration)):
        t = n / rate
        noise = rng.uniform(-1, 1)
        low += .24 * (noise - low)
        rumble += .026 * (low - rumble)
        if k == 10:
            value = 0
            for delay, factor in [(0, 1), (.05, .65), (.084, .49)]:
                q = t - delay
                if q >= 0:
                    snap = noise * .37 * math.exp(-q * 85)
                    boom = (low * 1.25 + rumble * 2.4 +
                            .44 * math.sin(2 * math.pi * (50*q + 2.6*(1-math.exp(-39*q)))))
                    value += factor * (snap + boom * math.exp(-q * 8.5)) * min(1, q * 480)
        elif k == 11:
            # Wet rope through a block and a metal catch seating.
            value = low * math.sin(math.pi * min(1, t / .28)) * .54
            for strike in [0, .065, .117, .163, .25]:
                q = t - strike
                if q >= 0:
                    value += (.32 * noise + .21 * math.sin(q * 4900)) * math.exp(-q * 117)
            q = t - .25
            if q >= 0:
                value += (.285 * math.sin(q * 8720) + .13 * math.sin(q * 14718)) * math.exp(-q * 14)
        else:
            # Crack followed by a short, irregular roll.
            swell = .67 + .22 * math.cos(t * 42) + .11 * math.sin(t * 28)
            value = (low * 1.85 * math.exp(-16*t) +
                     6.8 * rumble * swell * math.exp(-1.96*t) + .31 * noise * math.exp(-30*t))
        edge = min(1, t * 500, (duration - t) * 20)
        samples += struct.pack('<h', int(math.tanh(value * edge) * 21500))
    with wave.open('app/src/main/assets/fx%d.wav' % k, 'wb') as out:
        out.setparams((1, 2, rate, 0, 'NONE', ''))
        out.writeframes(samples)
