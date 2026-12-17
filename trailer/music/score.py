"""Synthesizes the trailer score and its sound effects from src/timeline.json, with numpy only.

Every sound is made here: drones, string pads, an ostinato, a choir, drums, braams, whooshes, risers and
glitches. Hits land on the clip starts the timeline marks. Run: python music/score.py  (writes public/audio/score.wav)
"""
import json
import sys
import wave
from pathlib import Path

import numpy as np

SR = 48000
ROOT = Path(__file__).resolve().parent.parent
rng = np.random.default_rng(124)


# ------------------------------------------------------------------ timeline


def load_timeline():
    data = json.loads((ROOT / "src" / "timeline.json").read_text(encoding="utf-8"))
    fps = data["fps"]
    clips, at = [], 0
    for clip in data["clips"]:
        frames = round(clip["dur"] * fps)
        clips.append(dict(clip, start=at / fps, end=(at + frames) / fps))
        at += frames
    return data, clips, at / fps


# ------------------------------------------------------------------ building blocks


def note_hz(name):
    names = {"C": 0, "C#": 1, "Db": 1, "D": 2, "D#": 3, "Eb": 3, "E": 4, "F": 5, "F#": 6, "Gb": 6, "G": 7, "G#": 8, "Ab": 8, "A": 9, "A#": 10, "Bb": 10, "B": 11}
    pitch, octave = name[:-1], int(name[-1])
    midi = 12 * (octave + 1) + names[pitch]
    return 440.0 * 2 ** ((midi - 69) / 12)


def saw(freq, n, phase0=0.0):
    """Band-limited saw (polyBLEP); freq may be a number or an array of n values."""
    f = np.broadcast_to(np.asarray(freq, dtype=np.float64), (n,))
    dt = f / SR
    phase = (phase0 + np.cumsum(dt)) % 1.0
    out = 2.0 * phase - 1.0
    lo = phase < dt
    hi = phase > 1.0 - dt
    t = phase[lo] / dt[lo]
    out[lo] -= t + t - t * t - 1.0
    t = (phase[hi] - 1.0) / dt[hi]
    out[hi] -= t * t + t + t + 1.0
    return out


def sine(freq, n, phase0=0.0):
    f = np.broadcast_to(np.asarray(freq, dtype=np.float64), (n,))
    return np.sin(2 * np.pi * (phase0 + np.cumsum(f / SR)))


def noise(n):
    return rng.standard_normal(n)


def env(n, points):
    """Piecewise-linear envelope through (seconds, level) points."""
    t = np.arange(n) / SR
    xs, ys = zip(*points)
    return np.interp(t, xs, ys)


def decay(n, seconds, attack=0.002):
    t = np.arange(n) / SR
    a = np.clip(t / attack, 0, 1)
    return a * np.exp(-t / seconds)


def spectral(x, gain):
    """Static filter: multiplies the spectrum by gain(freqs)."""
    spec = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(spec * gain(freqs), len(x))


def lowpass(x, cutoff, order=2):
    return spectral(x, lambda f: 1 / np.sqrt(1 + (f / cutoff) ** (2 * order)))


def highpass(x, cutoff, order=2):
    return spectral(x, lambda f: 1 / np.sqrt(1 + (cutoff / np.maximum(f, 1e-3)) ** (2 * order)))


def bandpass(x, lo, hi):
    return highpass(lowpass(x, hi), lo)


def sweep_filter(x, cutoff_at, kind="low", size=4096, hop=1024):
    """Time-varying filter by short-time spectra: cutoff_at(seconds) gives the cutoff of each frame."""
    n = len(x)
    pad = np.concatenate([np.zeros(size), x, np.zeros(size)])
    window = np.hanning(size)
    out = np.zeros_like(pad)
    norm = np.zeros_like(pad)
    freqs = np.fft.rfftfreq(size, 1 / SR)
    for start in range(0, len(pad) - size, hop):
        frame = pad[start:start + size] * window
        centre = (start + size / 2 - size) / SR
        c = max(20.0, cutoff_at(centre))
        if kind == "low":
            g = 1 / np.sqrt(1 + (freqs / c) ** 4)
        elif kind == "high":
            g = 1 / np.sqrt(1 + (c / np.maximum(freqs, 1e-3)) ** 4)
        else:
            g = np.exp(-0.5 * (np.log2(np.maximum(freqs, 1) / c) / 0.45) ** 2)
        out[start:start + size] += np.fft.irfft(np.fft.rfft(frame) * g, size) * window
        norm[start:start + size] += window * window
    out /= np.maximum(norm, 1e-6)
    return out[size:size + n]


def convolve(x, ir):
    n = len(x) + len(ir) - 1
    size = 1 << (n - 1).bit_length()
    y = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)
    return y[:len(x)]


def reverb_ir(seconds, tone=5000, seed=0):
    local = np.random.default_rng(seed)
    n = int(seconds * SR)
    t = np.arange(n) / SR
    ir = local.standard_normal(n) * np.exp(-t / (seconds / 6.9))
    ir = lowpass(ir, tone)
    ir[: int(0.012 * SR)] *= np.linspace(0, 1, int(0.012 * SR))
    return ir / np.sqrt(np.sum(ir ** 2))


class Bus:
    """A stereo buffer that sounds are added into at a time in seconds."""

    def __init__(self, seconds):
        self.n = int(seconds * SR) + SR * 8
        self.l = np.zeros(self.n)
        self.r = np.zeros(self.n)

    def add(self, at, sound, gain=1.0, pan=0.0):
        start = int(at * SR)
        if start < 0:
            sound = sound[-start:]
            start = 0
        end = min(self.n, start + len(sound))
        if end <= start:
            return
        part = sound[: end - start] * gain
        self.l[start:end] += part * np.sqrt(0.5 * (1 - pan))
        self.r[start:end] += part * np.sqrt(0.5 * (1 + pan))

    def add_stereo(self, at, left, right, gain=1.0):
        start = int(at * SR)
        end = min(self.n, start + len(left))
        self.l[start:end] += left[: end - start] * gain
        self.r[start:end] += right[: end - start] * gain


# ------------------------------------------------------------------ instruments


def string_note(freq, seconds, bright=1800, voices=6, attack=0.5, release=1.2):
    n = int((seconds + release) * SR)
    detunes = np.linspace(-0.11, 0.11, voices)
    left = np.zeros(n)
    right = np.zeros(n)
    for i, cents in enumerate(detunes * 100):
        f = freq * 2 ** (cents / 1200) * (1 + 0.0025 * np.sin(2 * np.pi * (4.8 + i * 0.37) * np.arange(n) / SR))
        tone = saw(f, n, rng.random())
        if i % 2:
            left += tone
        else:
            right += tone
    e = env(n, [(0, 0), (attack, 1), (seconds, 0.85), (seconds + release, 0)])
    left = lowpass(left * e, bright)
    right = lowpass(right * e, bright)
    return left / voices, right / voices


def choir_note(freq, seconds, attack=0.8, release=1.6):
    n = int((seconds + release) * SR)
    tone = np.zeros(n)
    for cents in (-9, -3, 4, 11):
        vib = 1 + 0.004 * np.sin(2 * np.pi * 5.2 * np.arange(n) / SR + rng.random() * 6)
        tone += saw(freq * 2 ** (cents / 1200) * vib, n, rng.random())
    formants = [(730, 1.0, 90), (1090, 0.55, 110), (2440, 0.25, 160)]
    tone = spectral(tone, lambda f: 0.08 + sum(g * np.exp(-0.5 * ((f - c) / w) ** 2) for c, g, w in formants))
    e = env(n, [(0, 0), (attack, 1), (seconds, 0.9), (seconds + release, 0)])
    return tone * e * 0.5


def ostinato_hit(freq, length=0.2, bright=1400):
    n = int((length + 0.15) * SR)
    tone = saw(freq, n) + 0.6 * saw(freq * 1.005, n, 0.3) + 0.4 * saw(freq / 2, n, 0.6)
    e = decay(n, length * 0.6, 0.004)
    return lowpass(tone * e, bright) * 0.5


def kick(level=1.0, low=48):
    n = int(0.9 * SR)
    t = np.arange(n) / SR
    f = low + 120 * np.exp(-t / 0.035)
    body = sine(f, n) * np.exp(-t / 0.32)
    click = lowpass(noise(n) * np.exp(-t / 0.004), 4000) * 0.4
    return np.tanh((body + click) * 1.6) * level


def taiko(level=1.0, pitch=72):
    n = int(1.6 * SR)
    t = np.arange(n) / SR
    f = pitch + 90 * np.exp(-t / 0.05)
    body = sine(f, n) * np.exp(-t / 0.45)
    skin = lowpass(noise(n) * np.exp(-t / 0.03), 1800) * 0.5
    return np.tanh((body + skin) * 1.4) * level


def snare(level=1.0):
    n = int(0.6 * SR)
    t = np.arange(n) / SR
    rattle = bandpass(noise(n), 900, 7000) * np.exp(-t / 0.16)
    tone = sine(185 + 40 * np.exp(-t / 0.02), n) * np.exp(-t / 0.08)
    return (rattle * 0.8 + tone * 0.6) * level


def tick(level=1.0):
    n = int(0.08 * SR)
    t = np.arange(n) / SR
    return highpass(noise(n), 6500) * np.exp(-t / 0.012) * level


def impact(size=2):
    """A trailer hit: a sub boom, a crack of noise and, at size 3, a braam on top."""
    seconds = 3.5 if size >= 2 else 1.6
    n = int(seconds * SR)
    t = np.arange(n) / SR
    boom = sine(30 + 70 * np.exp(-t / 0.09), n) * np.exp(-t / (0.9 if size >= 2 else 0.4))
    crack = lowpass(noise(n), 3200) * np.exp(-t / 0.08)
    out = np.tanh(boom * 1.8) * 0.9 + crack * 0.5 + fit(taiko(1.0, 55), n) * 0.7
    if size >= 3:
        out = out + fit(braam(2.8), n) * 0.8
    return out


def fit(x, n):
    return x[:n] if len(x) >= n else np.pad(x, (0, n - len(x)))


def braam(seconds=2.5, root="D1"):
    n = int(seconds * SR)
    t = np.arange(n) / SR
    tone = np.zeros(n)
    for name, g in ((root, 1.0), ("D2", 0.8), ("A2", 0.5), ("D3", 0.35)):
        f = note_hz(name)
        for cents in (-8, 0, 7):
            tone += saw(f * 2 ** (cents / 1200), n, rng.random()) * g
    tone = np.tanh(tone * 0.9)
    cutoff = lambda s: 180 + 2600 * min(1, s / 0.25) * np.exp(-max(0, s - 0.25) / 0.9)
    tone = sweep_filter(tone, cutoff)
    e = env(n, [(0, 0), (0.03, 1), (seconds * 0.4, 0.7), (seconds, 0)])
    return tone * e * 0.35


def whoosh(seconds=0.7, up=True):
    n = int(seconds * SR)
    x = noise(n)
    lo, hi = (300, 5000) if up else (5000, 300)
    x = sweep_filter(x, lambda s: lo * (hi / lo) ** min(1, max(0, s / seconds)), kind="band", size=2048, hop=512)
    e = env(n, [(0, 0), (seconds * 0.75, 1), (seconds, 0)])
    return x * e * 0.9


def riser(seconds):
    n = int(seconds * SR)
    t = np.arange(n) / SR
    p = t / seconds
    hiss = sweep_filter(noise(n), lambda s: 400 * (12000 / 400) ** min(1, s / seconds), kind="high", size=4096, hop=1024)
    pitch = np.zeros(n)
    for k in range(4):
        f = 110 * 2 ** (k + 2.0 * p)
        pitch += saw(f, n, rng.random()) * np.sin(np.pi * np.clip((k + 2.0 * p) / 6, 0, 1))
    pitch = lowpass(pitch, 3500)
    e = p ** 2.2
    return (hiss * 0.7 + pitch * 0.22) * e


def reverse_swell(seconds=1.6):
    n = int(seconds * SR)
    t = np.arange(n) / SR
    cym = highpass(noise(n), 2500) * np.exp(-t / 0.5)
    return cym[::-1] * 0.7


def sub_drop(seconds=2.0):
    n = int(seconds * SR)
    t = np.arange(n) / SR
    return sine(70 * np.exp(-t / 0.9) + 22, n) * np.exp(-t / 0.9) * 0.9


def glitch_burst(seconds=0.35):
    n = int(seconds * SR)
    x = noise(n)
    hold = int(SR / rng.uniform(300, 1200))
    x = np.repeat(x[::hold], hold)[:n]
    x = np.sign(x) * (np.abs(x) > 0.6)
    gate = (rng.random(n // 512 + 1) > 0.35).repeat(512)[:n]
    return bandpass(x * gate, 200, 9000) * env(n, [(0, 1), (seconds * 0.7, 0.6), (seconds, 0)]) * 0.35


# ------------------------------------------------------------------ the score


CHORDS = {
    "Dm": ["D3", "F3", "A3", "D4"],
    "Bb": ["Bb2", "F3", "Bb3", "D4"],
    "F": ["F2", "C3", "A3", "C4"],
    "C": ["C3", "G3", "C4", "E4"],
    "Gm": ["G2", "D3", "Bb3", "D4"],
    "A": ["A2", "E3", "A3", "C#4"],
}
CALM = ["Dm", "Bb", "F", "C"]
CLIMAX = ["Dm", "Bb", "Gm", "A"]
BASS = {"Dm": "D2", "Bb": "Bb1", "F": "F1", "C": "C2", "Gm": "G1", "A": "A1"}

# How much of each layer plays in each section, 0 to 1.
MIX = {
    "open": dict(drone=1.0, pad=0.35, bright=700, ost=0.0, drums=0.0, choir=0.0, ticks=0.0),
    "title": dict(drone=0.8, pad=0.5, bright=1100, ost=0.0, drums=0.0, choir=0.0, ticks=0.0),
    "capitol": dict(drone=0.35, pad=0.85, bright=1800, ost=0.5, drums=0.45, choir=0.0, ticks=0.0),
    "systems": dict(drone=0.25, pad=0.75, bright=2200, ost=0.75, drums=0.65, choir=0.0, ticks=0.6),
    "action": dict(drone=0.25, pad=0.7, bright=2600, ost=0.8, drums=1.0, choir=0.0, ticks=0.3),
    "drop": dict(drone=0.7, pad=0.0, bright=600, ost=0.0, drums=0.0, choir=0.0, ticks=0.0),
    "copies": dict(drone=0.35, pad=0.85, bright=3400, ost=0.6, drums=0.85, choir=0.7, ticks=0.0),
    "bosses": dict(drone=0.45, pad=1.0, bright=4200, ost=1.0, drums=1.0, choir=1.0, ticks=0.0),
    "end": dict(drone=0.8, pad=0.5, bright=900, ost=0.0, drums=0.0, choir=0.35, ticks=0.0),
}


def section_at(clips, t):
    for clip in clips:
        if clip["start"] <= t < clip["end"]:
            return clip.get("section", "capitol")
    return "end"


def build(total, clips, bpm):
    beat = 60.0 / bpm
    bar = beat * 4
    music = Bus(total)
    drums = Bus(total)
    fx = Bus(total)
    hits = Bus(total)

    # Drone under everything: D and A an octave apart, breathing slowly.
    n = int((total + 4) * SR)
    t = np.arange(n) / SR
    level = np.array([MIX[section_at(clips, x)]["drone"] for x in np.arange(0, total + 4, 0.25)])
    level = np.interp(t, np.arange(len(level)) * 0.25, level)
    level = lowpass(level, 1.5)
    drone = (sine(note_hz("D1"), n) * 0.9 + sine(note_hz("A1"), n) * 0.35 + lowpass(saw(note_hz("D2"), n), 260) * 0.35)
    drone *= (0.8 + 0.2 * np.sin(2 * np.pi * t / 7.0)) * level * env(n, [(0, 0), (2.5, 1), (n / SR, 1)])
    rumble = lowpass(noise(n), 70) * 0.6 * level
    music.add(0, drone * 0.3 + rumble * 0.1)

    # Chords every two bars; the climax sections use the darker turn to A major.
    t0 = 0.0
    index = 0
    while t0 < total:
        section = section_at(clips, t0 + 0.01)
        mix = MIX[section]
        progression = CLIMAX if section in ("copies", "bosses") else CALM
        name = progression[index % 4]
        length = bar * 2
        if mix["pad"] > 0:
            for k, note in enumerate(CHORDS[name]):
                left, right = string_note(note_hz(note), length, bright=mix["bright"], attack=0.6 if section != "bosses" else 0.25)
                music.add_stereo(t0, left, right, 0.34 * mix["pad"] * (1.0 if k else 1.2))
            bl, br = string_note(note_hz(BASS[name]), length, bright=500, voices=4)
            music.add_stereo(t0, bl, br, 0.14 * mix["pad"])
            if section in ("copies", "bosses", "action"):
                # An octave of shimmer over the top once things open up.
                for note in CHORDS[name][1:]:
                    hl, hr = string_note(note_hz(note) * 2, length, bright=mix["bright"] * 1.5, voices=4, attack=0.8)
                    music.add_stereo(t0, hr, hl, 0.1 * mix["pad"])
        if mix["choir"] > 0:
            for note in CHORDS[name][1:]:
                music.add(t0, choir_note(note_hz(note) * 2, length), 0.16 * mix["choir"], pan=rng.uniform(-0.4, 0.4))
        t0 += length
        index += 1

    # Ostinato in eighths (sixteenths at the bosses), on the bass note of the current chord.
    step = beat / 2
    k = 0
    pattern = [0, 0, 12, 0, 0, 12, 0, 7]
    x = 0.0
    while x < total:
        section = section_at(clips, x + 0.001)
        mix = MIX[section]
        if mix["ost"] > 0:
            chord_index = int(x // (bar * 2))
            progression = CLIMAX if section in ("copies", "bosses") else CALM
            name = progression[chord_index % 4]
            freq = note_hz(BASS[name]) * 2 * 2 ** (pattern[k % 8] / 12)
            accent = 1.0 if k % 4 == 0 else 0.7
            music.add(x, ostinato_hit(freq, 0.16, mix["bright"] * 0.7), 0.42 * mix["ost"] * accent, pan=-0.25 if k % 2 else 0.25)
            if section == "bosses":
                music.add(x + step / 2, ostinato_hit(freq, 0.1, mix["bright"] * 0.6), 0.2 * mix["ost"], pan=0.3)
        if mix["ticks"] > 0:
            drums.add(x, tick(), 0.25 * mix["ticks"], pan=0.4)
            drums.add(x + step / 2, tick(0.6), 0.25 * mix["ticks"], pan=-0.4)
        x += step
        k += 1

    # Drums: a big half-time groove, thinned out in the quieter sections.
    b = 0
    x = 0.0
    while x < total:
        section = section_at(clips, x + 0.001)
        d = MIX[section]["drums"]
        if d > 0:
            pos = b % 8
            if pos in (0, 3) or (d > 0.6 and pos == 6):
                drums.add(x, kick(), 0.55 * d)
            if pos == 4 and d > 0.3:
                drums.add(x, snare(), 0.32 * d)
            if d > 0.6 and pos in (1, 2, 5, 7):
                drums.add(x, taiko(0.6, 90 if pos % 2 else 70), 0.3 * d, pan=0.3 if pos % 2 else -0.3)
            if section == "bosses" and pos in (6, 7):
                drums.add(x + beat / 2, taiko(0.7, 110), 0.28, pan=0.2)
        x += beat
        b += 1

    # Hits and transitions on the cuts the timeline marks.
    previous = None
    for i, clip in enumerate(clips):
        at = clip["start"]
        hit = clip.get("hit", 0)
        kind = clip.get("in", "cut")
        section = clip.get("section", "capitol")
        if hit >= 2:
            hits.add(at, impact(hit), 0.72 if hit == 2 else 0.9)
            fx.add(at - 1.6, reverse_swell(1.6), 0.35 if hit == 2 else 0.55)
        elif hit == 1:
            hits.add(at, taiko(1.0, 62), 0.5)
        if kind == "whip":
            fx.add(at - 0.55, whoosh(0.7, up=i % 2 == 0), 0.45, pan=-0.5 if i % 2 else 0.5)
        if kind == "glitch":
            fx.add(at - 0.05, glitch_burst(0.4), 0.55, pan=rng.uniform(-0.6, 0.6))
        if kind == "flash" and hit < 2:
            fx.add(at - 0.4, whoosh(0.5), 0.3)
        if section == "drop" and (previous is None or previous.get("section") != "drop"):
            hits.add(at, sub_drop(2.4), 0.9)
        if previous is not None and section != previous.get("section") and section in ("copies", "title", "end"):
            lead = min(6.0, max(2.0, previous["end"] - previous["start"] + 1.0))
            fx.add(at - lead, riser(lead), 0.55)
        previous = clip
    return music, drums, fx, hits, beat


def master(total, music, drums, fx, hits):
    irs = [reverb_ir(3.2, 4500, 1), reverb_ir(3.2, 4500, 2)]
    big = [reverb_ir(5.5, 3000, 3), reverb_ir(5.5, 3000, 4)]
    out = []
    # The hits push the rest down for a moment, so they land.
    duck_src = np.abs(hits.l) + np.abs(hits.r)
    duck = lowpass(np.minimum(duck_src, 1.5), 6)
    duck = 1 - 0.45 * np.clip(duck / (np.max(duck) + 1e-9) * 2.2, 0, 1)
    for ch, (m, d, f, h) in enumerate(((music.l, drums.l, fx.l, hits.l), (music.r, drums.r, fx.r, hits.r))):
        wet = convolve(m * 0.9 + f * 0.5, irs[ch]) * 0.28 + convolve(h * 0.8 + d * 0.25, big[ch]) * 0.22
        mix = (m + f * 0.9) * duck + d * 0.9 + h + wet
        # Tame the sub a little and lift the presence, so the strings and hits read on small speakers too.
        mix = spectral(mix, lambda fr: np.clip(fr / 28, 0, 1) ** 2 * (0.6 + 0.4 * np.clip(fr / 140, 0, 1))
                       * (1 + 0.35 * np.exp(-0.5 * (np.log2(np.maximum(fr, 1) / 3200) / 0.9) ** 2)))
        out.append(mix)
    left, right = out
    n = int((total + 3.0) * SR)
    left, right = left[:n], right[:n]
    fade = env(n, [(0, 1), (total - 0.5, 1), (total + 3.0, 0)])
    left *= fade
    right *= fade
    peak = max(np.max(np.abs(left)), np.max(np.abs(right)))
    left, right = left / peak * 1.6, right / peak * 1.6
    left, right = np.tanh(left) * 0.93, np.tanh(right) * 0.93
    total_n = int(total * SR)
    return np.stack([left[:total_n], right[:total_n]], axis=1)


def write_wav(path, stereo):
    path.parent.mkdir(parents=True, exist_ok=True)
    data = (np.clip(stereo, -1, 1) * 32767).astype("<i2")
    with wave.open(str(path), "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())


def main():
    data, clips, total = load_timeline()
    music, drums, fx, hits, _ = build(total, clips, data.get("bpm", 120))
    stereo = master(total, music, drums, fx, hits)
    target = ROOT / "public" / "audio" / "score.wav"
    write_wav(target, stereo)
    print(f"wrote {target} ({total:.1f} s)")


if __name__ == "__main__":
    sys.exit(main())
