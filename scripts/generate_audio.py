#!/usr/bin/env python3
"""
Synthesize peak-normalized 16-bit mono PCM .wav medieval music (-6.0 dB peak)
and arcade SFX (-0.7 dB peak) for Stone & Siege.
"""
import math
import os
import random
import struct
import wave

SAMPLE_RATE = 22050
REPO_DIR = "/Users/guy/dev/android/games/stone-and-siege"
SFX_DIR = os.path.join(REPO_DIR, "app/src/main/assets/sfx")
MUSIC_DIR = os.path.join(REPO_DIR, "app/src/main/assets/music")
os.makedirs(SFX_DIR, exist_ok=True)
os.makedirs(MUSIC_DIR, exist_ok=True)


def write_wav(path: str, samples: list[float], peak_target: float) -> None:
    peak = max((abs(s) for s in samples), default=1.0)
    scale = (peak_target / peak) if peak > 1e-6 else 1.0
    pcm = bytearray()
    for s in samples:
        v = max(-1.0, min(1.0, s * scale))
        pcm += struct.pack("<h", int(round(v * 32767.0)))
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(bytes(pcm))


def midi_freq(note: int) -> float:
    return 440.0 * (2.0 ** ((note - 69) / 12.0))


def synth_sfx() -> None:
    rng = random.Random(42)

    def make(dur: float, fn) -> list[float]:
        n = int(SAMPLE_RATE * dur)
        return [fn(i / SAMPLE_RATE, dur) for i in range(n)]

    # 1. ui_click
    write_wav(
        os.path.join(SFX_DIR, "ui_click.wav"),
        make(0.06, lambda t, d: math.sin(2 * math.pi * (880 - 300 * t / d) * t) * math.exp(-t * 48)),
        0.90,
    )

    # 2. place_blueprint (chalk tap + wood knock)
    write_wav(
        os.path.join(SFX_DIR, "place_blueprint.wav"),
        make(
            0.12,
            lambda t, d: (
                0.7 * math.sin(2 * math.pi * (320 + 180 * math.exp(-t * 35)) * t)
                + 0.3 * math.sin(2 * math.pi * 640 * t)
            )
            * math.exp(-t * 28),
        ),
        0.92,
    )

    # 3. hammer_tick (stone mason tap)
    write_wav(
        os.path.join(SFX_DIR, "hammer_tick.wav"),
        make(
            0.09,
            lambda t, d: (
                0.65 * math.sin(2 * math.pi * 520 * t)
                + 0.35 * math.sin(2 * math.pi * 1240 * t)
                + 0.25 * (rng.uniform(-1, 1) * math.exp(-t * 80))
            )
            * math.exp(-t * 42),
        ),
        0.90,
    )

    # 4. stone_complete (satisfying masonry lock chord)
    write_wav(
        os.path.join(SFX_DIR, "stone_complete.wav"),
        make(
            0.28,
            lambda t, d: (
                0.5 * math.sin(2 * math.pi * 293.66 * t)
                + 0.4 * math.sin(2 * math.pi * 440.0 * t)
                + 0.35 * math.sin(2 * math.pi * 587.33 * t)
            )
            * math.exp(-t * 10),
        ),
        0.92,
    )

    # 5. coin_tax (bright medieval coin jingle)
    def coin(t: float, d: float) -> float:
        f = 1318.5 if t < 0.09 else 1760.0
        env = math.exp(-(t if t < 0.09 else t - 0.09) * 18)
        return (math.sin(2 * math.pi * f * t) + 0.4 * math.sin(2 * math.pi * f * 2 * t)) * env

    write_wav(os.path.join(SFX_DIR, "coin_tax.wav"), make(0.24, coin), 0.90)

    # 6. horn_raid (deep brass siege horn)
    def horn(t: float, d: float) -> float:
        f = 196.0 if t < 0.26 else 233.08
        attack = min(1.0, t / 0.06)
        decay = max(0.0, 1.0 - max(0.0, t - 0.55) / 0.25)
        vib = 1.0 + 0.008 * math.sin(2 * math.pi * 5.5 * t)
        sig = (
            0.6 * math.sin(2 * math.pi * f * vib * t)
            + 0.35 * math.sin(2 * math.pi * 2 * f * vib * t)
            + 0.22 * math.sin(2 * math.pi * 3 * f * vib * t)
            + 0.12 * math.sin(2 * math.pi * 4 * f * vib * t)
        )
        return sig * attack * decay

    write_wav(os.path.join(SFX_DIR, "horn_raid.wav"), make(0.80, horn), 0.92)

    # 7. bow_twang
    write_wav(
        os.path.join(SFX_DIR, "bow_twang.wav"),
        make(
            0.14,
            lambda t, d: (
                0.7 * math.sin(2 * math.pi * (460 - 240 * t / d) * t)
                + 0.3 * rng.uniform(-1, 1) * math.exp(-t * 36)
            )
            * math.exp(-t * 22),
        ),
        0.90,
    )

    # 8. oil_splash (sizzling cauldron splash)
    write_wav(
        os.path.join(SFX_DIR, "oil_splash.wav"),
        make(
            0.42,
            lambda t, d: (
                0.75 * rng.uniform(-1, 1) * (0.5 + 0.5 * math.sin(2 * math.pi * 18 * t))
                + 0.35 * math.sin(2 * math.pi * (140 - 60 * t / d) * t)
            )
            * min(1.0, t / 0.03)
            * math.exp(-t * 5.2),
        ),
        0.92,
    )

    # 9. ram_thud (heavy timber-on-stone impact)
    write_wav(
        os.path.join(SFX_DIR, "ram_thud.wav"),
        make(
            0.26,
            lambda t, d: (
                0.85 * math.sin(2 * math.pi * (115 - 55 * t / d) * t)
                + 0.45 * rng.uniform(-1, 1) * math.exp(-t * 28)
            )
            * math.exp(-t * 13),
        ),
        0.93,
    )

    # 10. wall_crumble
    write_wav(
        os.path.join(SFX_DIR, "wall_crumble.wav"),
        make(
            0.48,
            lambda t, d: (
                0.65 * rng.uniform(-1, 1)
                + 0.55 * math.sin(2 * math.pi * (95 - 40 * t / d) * t)
            )
            * math.exp(-t * 4.5),
        ),
        0.92,
    )

    # 11. court_fanfare (short trumpet arpeggio)
    def fanfare(t: float, d: float) -> float:
        notes = [(0.0, 0.14, 392.0), (0.14, 0.28, 493.88), (0.28, 0.55, 587.33)]
        val = 0.0
        for s, e, f in notes:
            if s <= t < e:
                lt = t - s
                env = min(1.0, lt / 0.02) * math.exp(-lt * 5.5)
                val += (0.6 * math.sin(2 * math.pi * f * t) + 0.3 * math.sin(2 * math.pi * 2 * f * t)) * env
        return val

    write_wav(os.path.join(SFX_DIR, "court_fanfare.wav"), make(0.56, fanfare), 0.90)

    # 12. victory_chime
    def victory(t: float, d: float) -> float:
        notes = [(0.0, 0.18, 523.25), (0.16, 0.34, 659.25), (0.32, 0.50, 783.99), (0.48, 0.95, 1046.5)]
        val = 0.0
        for s, e, f in notes:
            if s <= t < e:
                lt = t - s
                env = min(1.0, lt / 0.015) * math.exp(-lt * 3.8)
                val += (0.6 * math.sin(2 * math.pi * f * t) + 0.25 * math.sin(2 * math.pi * 2 * f * t)) * env
        return val

    write_wav(os.path.join(SFX_DIR, "victory_chime.wav"), make(0.96, victory), 0.92)


def synth_music_loop(
    filename: str,
    bpm: float,
    melody: list[int],
    bass: list[int],
    drums: bool = False,
) -> None:
    step_sec = 60.0 / bpm / 2.0  # eighth notes
    total_steps = len(melody)
    total_samples = int(round(total_steps * step_sec * SAMPLE_RATE))
    buf = [0.0] * total_samples
    rng = random.Random(99)

    for idx in range(total_steps):
        start = int(round(idx * step_sec * SAMPLE_RATE))
        end = min(total_samples, int(round((idx + 1) * step_sec * SAMPLE_RATE)))
        mn = melody[idx]
        bn = bass[idx % len(bass)]
        for i in range(start, end):
            lt = (i - start) / SAMPLE_RATE
            val = 0.0
            if mn > 0:
                f = midi_freq(mn)
                # Lute / harpsichord pluck envelope
                env = min(1.0, lt / 0.012) * math.exp(-lt * 6.0)
                val += 0.42 * (
                    math.sin(2 * math.pi * f * lt)
                    + 0.40 * math.sin(2 * math.pi * 2 * f * lt)
                    + 0.18 * math.sin(2 * math.pi * 3 * f * lt)
                ) * env
            if bn > 0:
                fb = midi_freq(bn)
                benv = min(1.0, lt / 0.015) * math.exp(-lt * 3.5)
                val += 0.34 * (
                    math.sin(2 * math.pi * fb * lt)
                    + 0.25 * math.sin(2 * math.pi * 2 * fb * lt)
                ) * benv
            if drums:
                if idx % 4 == 0:
                    val += 0.35 * math.sin(2 * math.pi * (95 - 45 * min(1.0, lt / 0.08)) * lt) * math.exp(-lt * 22)
                elif idx % 4 == 2:
                    val += 0.18 * rng.uniform(-1, 1) * math.exp(-lt * 35)
            buf[i] += val

    write_wav(os.path.join(MUSIC_DIR, filename), buf, 0.50)  # -6.0 dB peak


def main() -> None:
    synth_sfx()
    # D Dorian medieval castle-builder march
    synth_music_loop(
        "build_march.wav",
        bpm=108.0,
        melody=[
            62, 0, 65, 67, 69, 0, 67, 65,
            64, 0, 62, 60, 62, 0, 0, 0,
            69, 0, 71, 72, 74, 0, 72, 69,
            67, 65, 64, 62, 62, 0, 0, 0,
        ],
        bass=[
            50, 0, 50, 0, 57, 0, 57, 0,
            48, 0, 48, 0, 50, 0, 50, 0,
            53, 0, 53, 0, 55, 0, 55, 0,
            57, 0, 55, 0, 50, 0, 50, 0,
        ],
        drums=True,
    )
    # Urgent D minor siege war drums
    synth_music_loop(
        "siege_drums.wav",
        bpm=132.0,
        melody=[
            62, 62, 65, 62, 69, 0, 67, 65,
            62, 62, 65, 69, 70, 69, 67, 65,
            69, 69, 72, 69, 74, 0, 72, 70,
            69, 67, 65, 64, 62, 0, 62, 0,
        ],
        bass=[
            38, 0, 38, 0, 45, 0, 38, 0,
            38, 0, 41, 0, 46, 0, 45, 0,
            45, 0, 48, 0, 50, 0, 46, 0,
            45, 0, 43, 0, 38, 0, 38, 0,
        ],
        drums=True,
    )
    print("Generated 12 SFX and 2 music loops.")


if __name__ == "__main__":
    main()
