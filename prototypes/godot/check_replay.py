"""Run the first trip and reopen its disposable save in a second Godot process."""

import argparse
import json
import subprocess
import sys
import tempfile
from pathlib import Path


PROJECT = Path(__file__).resolve().parent
ROOT = PROJECT.parents[1]
FIXTURE = ROOT / "tests/fixtures/m1-trip.json"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("godot", help="path to the Godot 4.5.1 console executable")
    parser.add_argument("--rendered", action="store_true", help="show the replay window")
    parser.add_argument("--mesh-order", action="store_true", help="exercise delayed mesh publication in the rendered replay")
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix="cairloam-trip-") as directory:
        temp = Path(directory)
        report = temp / "report.json"
        engine = [args.godot, "--path", str(PROJECT), "--log-file", str(temp / "trip.log"),
                  "--fixed-fps", "60"]
        if not (args.rendered or args.mesh_order):
            engine.append("--headless")
        for mode in ("mesh-order" if args.mesh_order else "run", "reopen"):
            command = [
                *engine, "--script", "res://replay.gd", "--", mode,
                str(FIXTURE), str(temp / "trip.save"), str(report),
            ]
            subprocess.run(command, check=True, timeout=120)
        observed = json.loads(report.read_text(encoding="utf-8"))
        reopened = json.loads((temp / "report.json.reopen").read_text(encoding="utf-8"))
        observed["inventory_checkpoints"].append(reopened["inventory"])
        report.write_text(json.dumps(observed), encoding="utf-8")
        print(json.dumps(observed, sort_keys=True))
        subprocess.run([sys.executable, ROOT / "scripts/check_trip.py", report], check=True)
        recovery = [args.godot, "--headless", "--path", str(PROJECT), "--log-file", str(temp / "recovery.log"),
                    "--script", "res://check_recovery.gd", "--"]
        save = str(temp / "recovery.save")
        subprocess.run([*recovery, "baseline", save], check=True, timeout=30)
        interrupted = subprocess.run([*recovery, "interrupt", save], timeout=30,
                                     stdout=subprocess.PIPE, text=True)
        # Godot terminates its Windows process with status 0. A normal return
        # from the attempted save takes the script's explicit failure exit (2).
        if (interrupted.returncode not in (0, -9)
                or "InterruptedWorld reached pre-rename boundary" not in interrupted.stdout):
            raise RuntimeError(f"Missing pre-rename termination (status {interrupted.returncode})")
        for mode in ("recover", "verify_retry"):
            subprocess.run([*recovery, mode, save], check=True, timeout=30)
        print("Pre-commit interruption restored the baseline. Retried mine and save survived restart.")


if __name__ == "__main__":
    main()
