"""Run a disposable desktop playtest with a separate observer worksheet."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess

HERE = Path(__file__).resolve().parent
PROMPTS = {
    "stage-f": "Prepare for a trip, explore a cistern, restore an observatory and find your way home.",
    "m3": "Bring ridgeglass home.",
    "b4": "Harvest four veinstone on the ridge, then return with your chisel ready for another trip.",
}
OBSERVATIONS = {
    "stage-f": (
        "First plan, supplies sought and uses of the journal, recipes or cabinet search",
        "First injury, source recognized, meal choice and time to recovery",
        "Cistern entrance, ladder placement, descent and exit",
        "Landmark discovery, repair, reward and bearings",
        "Return route, compass use and whether F3 was needed",
    ),
    "m3": (
        "First cue followed and where the player went",
        "Flint discovered and mined",
        "Pick crafted and used on ridgeglass",
        "Returned to the meadow with ridgeglass",
        "Time to first leaves and first meal, if reached",
        "Food remaining at return or stop, unintended deaths and their causes",
        "Any pauses at the hunger warning, weather cue or tool requirement",
    ),
    "b4": (
        "Bench crafted, placed and opened (time and soil trips)",
        "Chisel crafted (shale trips and attempted recipes)",
        "Four veinstone obtained (tool switches and when wear was noticed)",
        "Chisel repaired (extra trips, time and ingredients)",
        "Player's account of the costs and four-use lifetime",
    ),
}


def prepare_session(task, folder, seed, build=""):
    folder.mkdir(parents=True, exist_ok=False)
    notes = [
        f"# {task.upper()} ridge playtest", "", f"Seed: {seed}", "Build revision:", f"Packaged JAR SHA-256: {build}",
        "Prior experience with Cairloam:", "", "## Goal to read to the player",
        "", PROMPTS[task], "", "## Observer notes", "",
        "For each step record elapsed time, the cue or action observed, and any hint given.",
        "Mark unreached steps explicitly. Record the stopping point if the player gives up.",
        "",
    ]
    notes.extend(f"- {item}:" for item in OBSERVATIONS[task])
    if task == "m3":
        notes.extend([
            "", "## After the discovery task only", "",
            "Finish recording the unaided outcome before asking questions. Keep names out of notes.",
            "- What felt comfortable or uncomfortable about the camera and movement?",
            "- What did you expect when you released the mining button or changed targets?",
            "- Which sounds helped, repeated too often or masked another action?",
            "- What did you notice about food, health and changes in speed?",
            "", "## Separate guided follow-up", "",
            "Mark skipped checks as unobserved. Keep these results separate from discovery.",
            "- Compare walking, digging and placing soil, stone and alder. Record confusing pairs.",
            "- Compare rain in the open, under a roof and underwater. Return to title and check silence.",
            "- Try the lake at X 16, Z -32. Record visibility, diving, surfacing and exit attempts.",
            "- Cross the river around Z 29. Record drift, control and any trapped positions.",
        ])
    if task == "stage-f":
        notes.extend([
            "", "## Guided follow-up only after the unaided trip", "",
            "Record help, missed cues and skipped steps. Keep names out of these notes.",
            "- In Pause > World Settings enable roaming threats or choose Challenging before testing a prowler at night.",
            "- Try an early, late and successful guard. Record the warning, shove and recovery timing.",
            "- Compare injury, blocked hits and hunger with details hidden, sound muted and reduced motion on.",
            "- Check 100%, 125% and 150% icons and numeric meters at 768 x 576 and 1280 x 720.",
            "- Rebind each action, restart, type in search, cabinet and pin fields, then reset controls.",
            "- Track a furnishing, plan three windows with one glass staged and dismiss all three planning aids.",
            "", "## Separate disposable shared world", "",
            "- Repeat control checks on both seats. Have one player recover while the other takes hits.",
            "- Move clay from a named cabinet. Check the other player sees updated stock on reopening.",
            "- Rejoin on a ladder and try removing a rung beneath the climber. Return without F3.",
            "- Record session length, cabinet count, navigation problems and any unexpected save or input behavior.",
        ])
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
        with jar.open("rb") as source:
            build = hashlib.sha256(source.read()).hexdigest()
        prepare_session(args.task, folder, args.seed, build)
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
