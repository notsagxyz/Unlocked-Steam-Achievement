"""Synthesizes the built-in fallback chime (an original sound, MIT like the rest of the mod).

Two soft bell notes going up a fifth, with a little shimmer. Output: 44.1 kHz 16-bit mono WAV.
Run from the repository root: python tools/make_chime.py
"""
import wave
from pathlib import Path

import numpy as np

RATE = 44100
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/unlocked/sounds/unlock.wav"


def bell(freq: float, start: float, length: float, total: float, gain: float) -> np.ndarray:
    t = np.arange(int(total * RATE)) / RATE
    local = t - start
    env = np.where(local >= 0, np.exp(-np.clip(local, 0, None) * 5.5), 0.0)
    attack = np.clip(local / 0.006, 0, 1)
    env *= attack * (local < length)
    tone = (np.sin(2 * np.pi * freq * local)
            + 0.45 * np.sin(2 * np.pi * freq * 2.0 * local) * np.exp(-np.clip(local, 0, None) * 9)
            + 0.18 * np.sin(2 * np.pi * freq * 3.01 * local) * np.exp(-np.clip(local, 0, None) * 14))
    return gain * env * tone


def main() -> None:
    total = 1.1
    sig = bell(880.00, 0.00, 1.0, total, 0.55)      # A5
    sig += bell(1318.51, 0.11, 1.0, total, 0.60)    # E6
    sig += bell(2637.02, 0.11, 0.5, total, 0.08)    # sparkle
    fade = np.clip((total - np.arange(len(sig)) / RATE) / 0.15, 0, 1)
    sig *= fade
    sig /= np.max(np.abs(sig)) / 0.85
    pcm = (sig * 32767).astype("<i2")
    OUT.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUT), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(pcm.tobytes())
    print(f"wrote {OUT} ({OUT.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
