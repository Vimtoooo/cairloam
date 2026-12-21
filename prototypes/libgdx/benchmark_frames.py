"""Measure render callback intervals for four independent runs of the packaged first trip."""
import argparse
import json
import math
import os
from pathlib import Path
import subprocess
import sys


HERE = Path(__file__).resolve().parent
PACKAGE = HERE / "build/desktop"


def expedition(args, java, classpath):
    javac = args.jdk / "bin/javac" if args.jdk else "javac"
    fixture = "StageFProfile" if args.stage_f else "ExpeditionProfile"
    tests = HERE.parents[1] / "tests"
    sources = [tests / f"{fixture}.java"]
    if args.stage_f:
        sources.extend([tests / "TrailCheck.java", tests / "StageFCampCheck.java"])
    subprocess.run([javac, "--release", "21", "-cp", classpath, "-d", args.output, *sources], check=True)
    for name in ("run1", "run2"):
        folder = args.output / name
        memory = folder / "memory.json"
        prefix = [sys.executable, HERE.parents[1] / "scripts/measure_windows_memory.py",
                  memory] if args.memory else []
        result = subprocess.run([*prefix, java, "--enable-native-access=ALL-UNNAMED",
                                 "-cp", os.pathsep.join((classpath, str(args.output))),
                                 fixture, folder], text=True, capture_output=True, timeout=180)
        (args.output / f"{name}.log").write_text(result.stdout + result.stderr, encoding="utf-8")
        result.check_returncode()
        if not any(line.startswith("Graphics: ") and args.adapter.lower() in line.lower()
                   for line in result.stdout.splitlines()):
            sys.exit(f"Unexpected graphics adapter in {name}")
        print(name, result.stdout, end="")
        if args.memory:
            print(memory.read_text(encoding="utf-8"))
    if args.stage_f:
        subprocess.run([java, "-cp", os.pathsep.join((classpath, str(args.output))),
                        "StageFCampCheck", args.output / "shared"], check=True, timeout=150)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, help="new directory for disposable saves and raw timings")
    parser.add_argument("--jdk", type=Path, help="JDK home (21 or newer)")
    parser.add_argument("--adapter", default="", help="expected substring in the reported OpenGL renderer")
    parser.add_argument("--memory", action="store_true", help="also record Windows process peak working sets")
    parser.add_argument("--profile", action="store_true", help="measure movement ticks and visible edits")
    parser.add_argument("--stage-f", action="store_true", help="profile the populated camp and expedition twice")
    parser.add_argument("--expedition", action="store_true", help="profile mining, weather, food and swimming with audio")
    parser.add_argument("--ridge", action="store_true", help="repeat the M2 out-and-back route twice")
    parser.add_argument("--mesh-edge", type=int, choices=(8, 16), help="ridge terrain mesh width in blocks")
    parser.add_argument("--cull", action="store_true", help="skip ridge columns outside the camera frustum")
    args = parser.parse_args()
    if sum((args.expedition, args.stage_f, args.profile, args.ridge)) > 1:
        parser.error("Choose only one benchmark route")
    if (args.mesh_edge or args.cull) and not args.ridge:
        parser.error("--mesh-edge and --cull require --ridge")
    jar = PACKAGE / "first-trip-1.0.jar"
    if not jar.is_file():
        parser.error("Build the desktop package with Maven first.")
    java = args.jdk / "bin/java" if args.jdk else "java"
    classpath = os.pathsep.join(map(str, [jar, PACKAGE / "dependency/*"]))
    args.output.mkdir(parents=True, exist_ok=False)
    if args.expedition or args.stage_f:
        return expedition(args, java, classpath)
    graphics = None
    if args.ridge and args.profile:
        parser.error("--profile measures the first trip")
    for name in (("run1", "run2") if args.ridge else ("warmup", "run1", "run2", "run3")):
        folder = args.output / name
        folder.mkdir()
        frames = folder / "frames-ns.txt"
        report = folder / "trip.json"
        for mode in (("ridge",) if args.ridge else ("run", "reopen")):
            prefix = [sys.executable, HERE.parents[1] / "scripts/measure_windows_memory.py",
                      (folder / f"{mode}-memory.json").resolve()] if args.memory else []
            result = subprocess.run([
                *prefix,
                java, "--enable-native-access=ALL-UNNAMED", f"-Dcairloam.frameTimes={frames}",
                f"-Dcairloam.meshEdge={args.mesh_edge or 16}", f"-Dcairloam.cull={str(args.cull).lower()}",
                f"-Dcairloam.profile={str(args.profile).lower()}", "-cp", classpath,
                "TripDesktop", mode, folder / "trip.save", frames if args.ridge else report,
            ], capture_output=True, text=True, timeout=180)
            (folder / f"{mode}.log").write_text(result.stdout + result.stderr, encoding="utf-8")
            if result.returncode:
                sys.exit(f"{name} {mode} failed. See {folder / (mode + '.log')}")
            renderer = next((line for line in result.stdout.splitlines() if line.startswith("Graphics: ")), None)
            if (renderer is None or args.adapter.lower() not in renderer.lower()
                    or (graphics is not None and renderer != graphics)):
                sys.exit(f"{name} {mode} has missing or inconsistent graphics metadata")
            graphics = renderer
        if not args.ridge:
            subprocess.run([sys.executable, HERE.parents[1] / "scripts/check_trip.py", report], check=True)
        samples = sorted(int(line) for line in frames.read_text().splitlines())
        if not samples or samples[0] <= 0:
            raise ValueError(f"Invalid frame interval in {frames}")
        summary = {f"p{p}_ms": round(samples[math.ceil(len(samples)*p/100)-1]/1e6, 3)
                   for p in (50, 95, 99, 100)}
        print(name, len(samples), json.dumps(summary), flush=True)


if __name__ == "__main__":
    main()
