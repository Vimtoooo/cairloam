"""Start an observed M3 or B4 ridge session with a fresh, isolated save on Windows."""
import argparse
import os
from pathlib import Path
import subprocess

HERE = Path(__file__).resolve().parent
PROMPTS = {
    "m3": "Bring ridgeglass home.",
    "b4": "Harvest four veinstone on the ridge, then return with your chisel ready for another trip.",
}
OBSERVATIONS = {
    "m3": (
        "First cue followed and where the player went",
        "Flint discovered and mined",
        "Pick crafted and used on ridgeglass",
        "Returned to the meadow with ridgeglass",
    ),
    "b4": (
        "Bench crafted, placed and opened (time and soil trips)",
        "Chisel crafted (shale trips and attempted recipes)",
        "Four veinstone obtained (tool switches and when wear was noticed)",
        "Chisel repaired (extra trips, time and ingredients)",
        "Player's account of the costs and four-use lifetime",
    ),
}


def prepare_session(task, folder, seed):
    folder.mkdir(parents=True, exist_ok=False)
    notes = [
        f"# {task.upper()} ridge playtest", "", f"Seed: {seed}", "Build revision:",
        "Prior experience with Cairloam:", "", "## Goal to read to the player",
        "", PROMPTS[task], "", "## Observer notes", "",
        "For each step record elapsed time, the cue or action observed, and any hint given.",
        "Mark unreached steps explicitly. Record the stopping point if the player gives up.",
        "",
    ]
    notes.extend(f"- {item}:" for item in OBSERVATIONS[task])
    (folder / "observations.md").write_text("\n".join(notes) + "\n", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("task", choices=PROMPTS)
    parser.add_argument("session", type=Path, help="new directory for notes and the disposable world")
    parser.add_argument("--seed", type=int, default=41027)
    parser.add_argument("--jdk", type=Path, help="JDK home (21 or newer)")
    args = parser.parse_args()
    if not -(2**31) <= args.seed < 2**31:
        parser.error("seed must fit in a signed 32-bit integer")
    package = HERE / "build/desktop"
    jar = package / "first-trip-1.0.jar"
    if not jar.is_file():
        parser.error("Package the Java desktop client with Maven first")
    folder = args.session.resolve()
    try:
        prepare_session(args.task, folder, args.seed)
    except FileExistsError:
        parser.error("session directory already exists; choose a new directory")
    print(PROMPTS[args.task], flush=True)
    java = args.jdk / "bin/java" if args.jdk else "java"
    subprocess.run([
        java, "--enable-native-access=ALL-UNNAMED", "-cp",
        os.pathsep.join(map(str, (jar, package / "dependency/*"))),
        "TripDesktop", "--seed", str(args.seed),
    ], env={**os.environ, "LOCALAPPDATA": str(folder)}, check=True)


if __name__ == "__main__":
    main()
