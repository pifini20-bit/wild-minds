#!/usr/bin/env python3
"""Place music for the landmarks: a short chiptune-ish loop for each family of places. Run: python3 tools/music.py (needs ffmpeg)."""
import math, random, struct, subprocess, tempfile, os, wave

RATE = 32000
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/wildminds/sounds/music")
SECONDS = 24  # keep in step with Music.TRACK_TICKS (24 * 20)

def note(m): return 440.0 * 2 ** ((m - 69) / 12)
MAJ = [0, 2, 4, 7, 9]; MIN = [0, 3, 5, 7, 10]

# name: (bpm, root midi, scale, chord roots (semitones from root, one per bar), lead wave, swing)
THEMES = {
    "cozy":   (84, 60, MAJ, [0, 5, 7, 0, 9, 5, 7, 0], "tri", 0.0),
    "calm":   (66, 57, MIN, [0, 8, 5, 7, 0, 8, 5, 0], "sine", 0.0),
    "breezy": (104, 62, MAJ, [0, 7, 9, 5, 0, 7, 5, 7], "tri", 0.1),
    "bold":   (112, 55, MIN, [0, 0, 5, 7, 0, 0, 8, 7], "sq", 0.0),
    "home":   (76, 60, MAJ, [0, 9, 5, 7, 0, 9, 5, 0], "sine", 0.0),
    "market": (120, 64, MAJ, [0, 5, 0, 7, 0, 5, 7, 0], "sq", 0.12),
}

def osc(kind, ph):
    p = ph % 1.0
    if kind == "sine": return math.sin(2 * math.pi * p)
    if kind == "tri": return 4 * abs(p - 0.5) - 1
    return 0.55 if p < 0.5 else -0.55

def render(name, spec, seed):
    bpm, root, scale, chords, wave_, swing = spec
    rnd = random.Random(seed)
    beat = 60.0 / bpm
    total = int(SECONDS * RATE)
    buf = [0.0] * total
    bars = len(chords)
    bar = SECONDS / bars  # the bars fit the loop exactly, whatever the tempo
    def add(t0, dur, f, kind, g, vib=0.0):
        a = int(t0 * RATE); n = int(dur * RATE); ph = 0.0
        for i in range(n):
            if a + i >= total: break
            t = i / RATE
            ph += (f * (1 + vib * math.sin(2 * math.pi * 5 * t))) / RATE
            env = min(1, t / 0.01) * math.exp(-3.0 * t / dur) * min(1, (dur - t) / 0.03)
            buf[a + i] += osc(kind, ph) * env * g
    steps = 8  # eighth notes a bar, whatever the tempo
    prev = 0
    for b, c in enumerate(chords):
        t0 = b * bar
        # bass: root and fifth
        add(t0, bar * 0.48, note(root - 24 + c), "tri", 0.35)
        add(t0 + bar * 0.5, bar * 0.48, note(root - 24 + c + 7), "tri", 0.28)
        # pad: the chord, soft
        for iv in (0, 4 if scale is MAJ else 3, 7):
            add(t0, bar, note(root - 12 + c + iv), "sine", 0.12)
        # lead: a walk through the scale, resting now and then
        for s in range(steps):
            if rnd.random() < 0.28: continue
            prev = max(0, min(len(scale) * 2 - 1, prev + rnd.choice([-2, -1, -1, 0, 1, 1, 2])))
            deg = scale[prev % len(scale)] + 12 * (prev // len(scale))
            off = swing * bar / steps if s % 2 else 0
            add(t0 + s * bar / steps + off, bar / steps * 0.9, note(root + c + deg), wave_, 0.22, 0.004)
    # a little echo, then a fade at both ends so the loop is clean
    d = int(beat * 0.75 * RATE)
    for i in range(d, total):
        buf[i] += buf[i - d] * 0.28
    for i in range(int(0.05 * RATE)):
        buf[i] *= i / (0.05 * RATE); buf[total - 1 - i] *= i / (0.05 * RATE)
    peak = max(abs(x) for x in buf) or 1
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        w = wave.open(f.name, "wb"); w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(x / peak * 0.7 * 32000)) for x in buf)); w.close()
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", f.name, "-c:a", "libvorbis", "-q:a", "3", os.path.join(OUT, name + ".ogg")], check=True)
    os.unlink(f.name)

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for i, (name, spec) in enumerate(THEMES.items()):
        render(name, spec, 77 + i)
    print(len(THEMES), "tracks")
