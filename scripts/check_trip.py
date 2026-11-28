"""Check M1 candidate JSON output against the shared behavioral fixture."""

import argparse
import json
from pathlib import Path


FIXTURE = Path(__file__).resolve().parents[1] / "tests/fixtures/m1-trip.json"


def compare_results(report, fixture):
    expected = {
        "coordinates": [
            [row["block"], row["section"], row["local"]] for row in fixture["coordinates"]
        ],
        "inventory_checkpoints": [step["expect"] for step in fixture["steps"]],
    }
    failures = []
    for key, value in expected.items():
        # JSON comparison also distinguishes a boolean from the integer 0 or 1.
        if json.dumps(report.get(key)) != json.dumps(value):
            failures.append(f"{key} differs from {fixture['scenario']}")
    return failures


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("report", type=Path, help="candidate's observed results")
    args = parser.parse_args()
    fixture = json.loads(FIXTURE.read_text(encoding="utf-8"))
    report = json.loads(args.report.read_text(encoding="utf-8"))
    failures = compare_results(report, fixture)
    if failures:
        parser.exit(1, "\n".join(failures) + "\n")
    print("Coordinate and inventory checkpoints passed.")
