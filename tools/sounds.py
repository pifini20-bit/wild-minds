#!/usr/bin/env python3
"""The Wild Folk's voices: short synthesized vocalisations (a breathy "hm", a gasp, a cheer), written as ogg.
Run: python3 tools/sounds.py   (needs ffmpeg)"""
import math, random, struct, subprocess, tempfile, os, wave

RATE = 32000
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/wildminds/sounds/folk")
# vowel formants (Hz): a, e, i, o, u, and a closed "mm"
V = {"a": (800, 1200), "e": (500, 1800), "i": (300, 2300), "o": (500, 900), "u": (320, 800), "m": (250, 1100)}

def voice(notes, seed, breath=0.12, vib=5.0):
    """notes: list of (seconds, f0_start, f0_end, vowel, gain). Returns samples."""
    rnd = random.Random(seed)
    out = []
    phase = 0.0
    lp = 0.0
    for dur, f0a, f0b, vow, gain in notes:
        n = int(dur * RATE)
        f1, f2 = V[vow]
        for i in range(n):
            t = i / n
            f0 = f0a + (f0b - f0a) * t + 3 * math.sin(2 * math.pi * vib * i / RATE)
            phase += 2 * math.pi * f0 / RATE
            s = 0.0
            for h in range(1, 24):
                hf = f0 * h
                if hf > 5000:
                    break
                # two formant bumps over a falling spectrum
                g = (math.exp(-((hf - f1) / 180) ** 2) + 0.6 * math.exp(-((hf - f2) / 260) ** 2) + 0.08) / h
                s += g * math.sin(phase * h)
            n_ = rnd.uniform(-1, 1)
            lp += 0.3 * (n_ - lp)
            s = s * 0.55 + breath * lp
            env = min(1.0, i / (0.012 * RATE)) * min(1.0, (n - i) / (0.05 * RATE))
            out.append(s * env * gain)
    peak = max(abs(x) for x in out) or 1
    return [x / peak * 0.8 for x in out]

def save(name, samples):
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        w = wave.open(f.name, "wb"); w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, x)) * 32000)) for x in samples)); w.close()
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", f.name, "-c:a", "libvorbis", "-q:a", "4", os.path.join(OUT, name + ".ogg")], check=True)
    os.unlink(f.name)

S = {
    # idle murmurs: a soft "hm", a thoughtful "hmm-oh", a little hum
    "ambient1": [(0.16, 210, 230, "m", 0.9), (0.2, 230, 190, "o", 1.0)],
    "ambient2": [(0.14, 190, 200, "m", 0.8), (0.14, 230, 250, "e", 1.0), (0.18, 250, 200, "u", 0.8)],
    "ambient3": [(0.3, 200, 215, "m", 0.9), (0.15, 215, 180, "a", 0.9)],
    "hurt1": [(0.07, 330, 400, "a", 1.0), (0.14, 400, 260, "o", 0.9)],
    "hurt2": [(0.06, 300, 380, "e", 1.0), (0.16, 380, 240, "a", 0.9)],
    "death": [(0.12, 320, 380, "a", 1.0), (0.45, 380, 120, "o", 0.9), (0.2, 120, 90, "u", 0.5)],
    "yes1": [(0.1, 220, 250, "m", 0.8), (0.17, 250, 320, "e", 1.0)],
    "yes2": [(0.1, 230, 240, "u", 0.8), (0.12, 260, 300, "a", 1.0), (0.14, 300, 340, "e", 0.9)],
    "no": [(0.1, 280, 250, "m", 0.8), (0.18, 250, 170, "o", 1.0)],
    "trade": [(0.1, 240, 270, "e", 0.9), (0.1, 270, 300, "i", 1.0), (0.12, 300, 270, "a", 0.8)],
    "celebrate": [(0.1, 260, 330, "a", 1.0), (0.1, 330, 400, "i", 1.0), (0.2, 400, 440, "a", 1.0)],
    "hello": [(0.12, 240, 290, "e", 1.0), (0.2, 290, 260, "o", 0.9)],
}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for i, (name, notes) in enumerate(S.items()):
        save(name, voice(notes, 1000 + i))
    print(len(S), "sounds")
