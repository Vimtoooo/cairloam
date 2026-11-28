"""Measure four disposable replays from an exported Windows release pack."""
import argparse
import json
import math
from pathlib import Path
import subprocess
import sys


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("engine", type=Path, help="Godot 4.5.1 Windows release template executable")
    parser.add_argument("pack", type=Path, help="exported Windows Desktop PCK")
    parser.add_argument("output", type=Path, help="new directory for reports and saves")
    parser.add_argument("--adapter", required=True, help="expected substring in the OpenGL device line")
    parser.add_argument("--memory", action="store_true", help="also record Windows process peak working sets")
    parser.add_argument("--profile", action="store_true", help="measure movement ticks and visible edits")
    args = parser.parse_args()
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)
    graphics = None
    for name in ("warmup", "run1", "run2", "run3"):
        folder = output / name
        folder.mkdir()
        report = folder / "trip.json"
        for mode in ("profile" if args.profile else "benchmark", "reopen"):
            log = folder / f"{mode}.log"
            prefix = [sys.executable, ROOT / "scripts/measure_windows_memory.py",
                      (folder / f"{mode}-memory.json").resolve()] if args.memory else []
            subprocess.run([
                *prefix,
                args.engine.resolve(), "--main-pack", args.pack.resolve(), "--fixed-fps", "60",
                "--audio-driver", "Dummy", "--log-file", log, "--script", "res://replay.gd",
                "--", mode, ROOT / "tests/fixtures/m1-trip.json", folder / "trip.save", report,
            ], cwd=folder, check=True, timeout=180)
            device = next((line for line in log.read_text(encoding="utf-8").splitlines()
                           if "Using Device:" in line), "")
            if args.adapter.lower() not in device.lower() or (graphics and graphics != device):
                sys.exit(f"Unexpected graphics device in {log}: {device}")
            graphics = device
        observed = json.loads(report.read_text())
        restored = json.loads((folder / "trip.json.reopen").read_text())
        observed["inventory_checkpoints"].append(restored["inventory"])
        report.write_text(json.dumps(observed), encoding="utf-8")
        subprocess.run([sys.executable, ROOT / "scripts/check_trip.py", report], check=True)
        samples = sorted(observed["frame_us"])
        if not samples or samples[0] <= 0:
            raise ValueError("Missing or invalid frame intervals")
        summary = [samples[math.ceil(len(samples)*p/100)-1]/1000 for p in (50, 95, 99, 100)]
        print(name, len(samples), "p50/p95/p99/max (ms)", summary, flush=True)


if __name__ == "__main__":
    main()
