"""Make the sound effects in res/raw: short synthesised tones, so nothing has to be licensed.

Usage: python make_sounds.py [OUT_DIR]

Running again writes the same bytes.
"""
import math
import struct
import sys
import wave
from pathlib import Path

RATE = 22050
RES = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"


def tone(frequency, seconds, volume=0.5, attack=0.005, overtone=0.25):
    """A soft bell-like tone that dies away."""
    count = int(RATE * seconds)
    samples = []
    for i in range(count):
        t = i / RATE
        envelope = min(1.0, t / attack) * math.exp(-4.0 * t / seconds)
        # The last 5 ms go to silence, so that the end does not click.
        envelope *= min(1.0, (count - i) / (RATE * 0.005))
        value = math.sin(2 * math.pi * frequency * t) + overtone * math.sin(4 * math.pi * frequency * t)
        samples.append(volume * envelope * value / (1 + overtone))
    return samples


def mix(*parts):
    """Each part is (start in seconds, samples)."""
    length = max(int(RATE * start) + len(samples) for start, samples in parts)
    out = [0.0] * length
    for start, samples in parts:
        offset = int(RATE * start)
        for i, value in enumerate(samples):
            out[offset + i] += value
    return out


SOUNDS = {
    # Two rising notes.
    "sfx_correct": mix((0.0, tone(880.0, 0.14, 0.55)), (0.09, tone(1318.5, 0.26, 0.55))),
    # Two low notes going down, soft: it should not feel like a punishment.
    "sfx_wrong": mix((0.0, tone(277.2, 0.14, 0.5, overtone=0.4)), (0.11, tone(207.7, 0.24, 0.5, overtone=0.4))),
    # A short tick.
    "sfx_next": tone(660.0, 0.06, 0.35, attack=0.002),
    # A small fanfare.
    "sfx_finish": mix(
        (0.0, tone(523.3, 0.16, 0.45)),
        (0.11, tone(659.3, 0.16, 0.45)),
        (0.22, tone(784.0, 0.16, 0.45)),
        (0.33, tone(1046.5, 0.45, 0.55)),
    ),
}


def write(path, samples):
    with wave.open(str(path), "wb") as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, s)) * 32767)) for s in samples))


def main():
    folder = Path(sys.argv[1]) if len(sys.argv) > 1 else RES
    folder.mkdir(parents=True, exist_ok=True)
    for name, samples in SOUNDS.items():
        write(folder / f"{name}.wav", samples)


if __name__ == "__main__":
    main()
