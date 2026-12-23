import array
import math
from pathlib import Path
import random
import shutil
import subprocess
import tempfile
import wave


def main():
    encoder = shutil.which("ffmpeg")
    if not encoder:
        raise SystemExit("ffmpeg with libvorbis is required")
    rate = 44100
    duration = 8.0
    rng = random.Random(281406)
    samples = array.array("h")
    phase = 0.0
    noise = 0.0
    for frame in range(int(rate * duration)):
        t = frame / rate
        rise = min(1.0, t / 4.5)
        phase += math.tau * (78.0 + 440.0 * rise ** 3) / rate
        noise = noise * 0.87 + rng.uniform(-1.0, 1.0) * 0.13
        attack = min(1.0, t / 0.7)
        release = min(1.0, max(0.0, (duration - t) / 2.0))
        breath = 0.8 + 0.2 * math.sin(math.tau * t * 0.65)
        drone = math.sin(math.tau * 55.0 * t) * 0.17
        drone += math.sin(math.tau * 82.43 * t) * 0.1
        riser = (math.sin(phase) + 0.3 * math.sin(phase * 1.997)) * 0.13 * rise
        wind = noise * (0.10 + 0.26 * rise) * breath
        bloom = max(0.0, t - 4.5)
        chime = 0.0
        if t >= 4.5:
            for frequency, detune in ((329.63, 0.0), (493.88, 0.7), (659.26, -0.8)):
                chime += math.sin(math.tau * (frequency + detune) * bloom) * math.exp(-bloom * 0.95) * 0.09
        envelope = attack * release
        for channel in range(2):
            pan = 1.0 + (0.12 if channel else -0.12) * math.sin(t * 0.9)
            value = (drone + riser + wind + chime) * envelope * pan
            samples.append(round(math.tanh(value * 1.15) * 26000))
    destination = Path(__file__).resolve().parents[1] / "src/main/resources/assets/agartha/sounds/ritual.ogg"
    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="agartha-ritual-") as directory:
        wav = Path(directory) / "ritual.wav"
        with wave.open(str(wav), "wb") as output:
            output.setnchannels(2)
            output.setsampwidth(2)
            output.setframerate(rate)
            output.writeframes(samples.tobytes())
        subprocess.run([encoder, "-hide_banner", "-loglevel", "error", "-y", "-i", str(wav),
                        "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", str(destination)], check=True)
        subprocess.run([encoder, "-hide_banner", "-loglevel", "error", "-y", "-ss", "4.5", "-i", str(wav),
                        "-t", "2", "-af", "afade=t=in:d=0.08,afade=t=out:st=0.8:d=1.2",
                        "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1",
                        str(destination.with_name("arrival.ogg"))], check=True)
    print(f"Generated {destination}: {duration:.1f}s original synthesized stereo ritual, {destination.stat().st_size} bytes")


if __name__ == "__main__":
    main()
