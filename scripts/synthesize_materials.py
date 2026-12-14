"""Render Cairloam's original dry impacts from noise grains and damped resonances."""
from math import exp, pi, sin
from pathlib import Path
from random import Random
import struct
import wave

OUTPUT = Path(__file__).resolve().parents[1] / "prototypes/libgdx/content/sounds"
RATE = 22050


def render(material, action, variant):
    rng = Random(f"{material}/{action}/{variant}")
    breaking = action == "break"
    step = action == "step"
    length = .36 if breaking else .22
    samples = [0.] * int(RATE * length)
    # Each impact has a low body, a band of friction noise and irregular loose grains.
    modes, cutoff, grain_count = {
        "soil": ((83, 127), .19, 47),
        "stone": ((155, 861, 1637), .85, 11),
        "wood": ((145, 339, 551), .48, 6),
    }[material]
    for i in range(grain_count * (2 if breaking else 1) + 1):
        onset = 0 if not i else rng.random() ** 2 * (length - .1)
        gain = 1 if not i else rng.uniform(.06, .32) * (1 - onset / length)
        decay = (.032 if step else .043) if not i else rng.uniform(.002, .014)
        pitch = rng.uniform(.91, 1.09) * (1 if not i else rng.uniform(1.1, 3))
        if action == "place":
            pitch *= .78
        low = body = 0.
        for j in range(int(onset * RATE), len(samples)):
            t = j / RATE - onset
            if t > 7 * decay:
                break
            low += cutoff * (rng.uniform(-1, 1) - low)
            body += .055 * (low - body)
            tone = sum(sin(2*pi*t*pitch*f) / (k+1) for k, f in enumerate(modes))
            impact = (.23 if material == "soil" else .38) * tone
            noise = (low - body) * (1.5 if material == "soil" else .72)
            samples[j] += gain * min(1, t*1800) * exp(-t/decay) * (impact + noise)
    peak = max(map(abs, samples))
    with wave.open(str(OUTPUT / f"{material}-{action}{variant}.wav"), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", ""))
        out.writeframes(struct.pack(f"<{len(samples)}h", *(int(24500*s/peak) for s in samples)))


if __name__ == "__main__":
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for material in ("soil", "stone", "wood"):
        for action in ("step", "break", "place"):
            for variant in range(3):
                render(material, action, variant)
