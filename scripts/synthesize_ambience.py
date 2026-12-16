"""Generate original seamless wind, rustle and distant two-note evening calls."""
from math import pi, sin
from random import Random
from synthesize_materials import RATE, OUTPUT, wave, struct


def export(name, duration):
    rng = Random(name)
    samples = []
    low = high = 0
    for i in range(duration * RATE):
        t = i / RATE
        phase = 2*pi*t/duration
        noise = rng.uniform(-1, 1)
        low += .038 * (noise-low)
        high += .53 * (noise-high)
        if name == "thunder":
            value = (low*2 + .08*high + .13*sin(2*pi*t*(62-4*t))) * (1-t/duration)**2
        elif name == "rain":
            value = .7*high + (noise-high)*(.23 if rng.random()>.01 else 1.3)
        elif name == "wind":
            value = low * (.65+.24*sin(2*phase)+.1*sin(5*phase))
        elif name == "leaves":
            value = (noise-high) * (.52+.3*sin(4*phase)+.15*sin(11*phase))**3
        else:
            value = 0
            for start, pitch in ((.1, 525), (.55, 379)):
                u = (t-start)/.37
                if 0 < u < 1:
                    value += sin(pi*u)**2 * sin(2*pi*.37*u*(pitch-33*u))
        samples.append(value * min(1, t*60, (duration-t)*60))
    scale = 24000/max(map(abs, samples))
    with wave.open(str(OUTPUT / (name+".wav")), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", ""))
        out.writeframes(struct.pack(f"<{len(samples)}h", *(int(s*scale) for s in samples)))


if __name__ == "__main__":
    OUTPUT.mkdir(parents=True, exist_ok=True)
    export("thunder", 3)
    export("rain", 5)
    export("wind", 9)
    export("leaves", 7)
    export("call", 1)
