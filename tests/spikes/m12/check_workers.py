"""Exercise background surface preparation, render-thread publication and silent audio playback."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile
import wave


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("godot", type=Path, help="Godot 4.5.1 console executable")
    parser.add_argument("jdk", type=Path)
    parser.add_argument("desktop", type=Path, help="packaged Java build/desktop directory")
    parser.add_argument("--adapter", default="RTX 3050")
    args = parser.parse_args()
    desktop = args.desktop.resolve()
    with tempfile.TemporaryDirectory(prefix="m12-workers-") as directory:
        temp = Path(directory)
        wav = temp / "silence.wav"
        with wave.open(str(wav), "wb") as audio:
            audio.setparams((1, 2, 22050, 0, "NONE", "raw"))
            audio.writeframes(bytes(2 * 44100))
        classpath = os.pathsep.join(map(str, [temp, desktop / "first-trip-1.0.jar", desktop / "dependency/*"]))
        subprocess.run([args.jdk / "bin/javac", "--release", "21", "-cp", classpath,
                        "-d", temp, HERE / "WorkerProbe.java"], check=True)
        for command, marker in [
            ([args.godot.resolve(), "--path", ROOT / "prototypes/godot", "--log-file", temp / "godot.log",
              "--script", HERE / "worker_probe.gd", "--", wav], "worker publication=true audio playback=true"),
            ([args.jdk / "bin/java", "--enable-native-access=ALL-UNNAMED", "-cp", classpath,
              "WorkerProbe", wav], "Worker publication and audio playback passed."),
        ]:
            result = subprocess.run(command, cwd=temp, capture_output=True, text=True, timeout=60)
            log = result.stdout + result.stderr
            print(log, flush=True)
            if result.returncode or marker not in log or args.adapter not in log or "SCRIPT ERROR" in log:
                raise RuntimeError("Worker, audio or adapter check failed")


if __name__ == "__main__":
    main()
