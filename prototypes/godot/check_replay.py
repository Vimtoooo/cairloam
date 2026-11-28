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
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix="cairloam-trip-") as directory:
        temp = Path(directory)
        report = temp / "report.json"
        engine = [args.godot, "--path", str(PROJECT), "--fixed-fps", "60"]
        if not args.rendered:
            engine.append("--headless")
        for mode in ("run", "reopen"):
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


if __name__ == "__main__":
    main()
