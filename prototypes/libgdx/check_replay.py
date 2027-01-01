"""Compile the Java candidate and exercise independent JVMs with disposable saves."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
from urllib.request import urlopen

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
VERSION = "1.13.1"
SHA256 = "d5860eaf5787a4083e14183ae47da99d3e6908029ca99691947bbd0852b49264"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jdk", type=Path, help="JDK home (21 or newer)")
    parser.add_argument("--rendered", action="store_true", help="also replay with the Windows desktop launcher")
    parser.add_argument("--mesh-order", action="store_true", help="exercise delayed mesh publication in the desktop replay")
    args = parser.parse_args()
    build = HERE / "build"
    build.mkdir(exist_ok=True)
    jar = build / f"gdx-{VERSION}.jar"
    if not jar.exists():
        url = f"https://repo.maven.apache.org/maven2/com/badlogicgames/gdx/gdx/{VERSION}/{jar.name}"
        with urlopen(url, timeout=60) as response:
            data = response.read()
        if hashlib.sha256(data).hexdigest() != SHA256:
            raise ValueError("Downloaded libGDX checksum differs")
        jar.write_bytes(data)
    if hashlib.sha256(jar.read_bytes()).hexdigest() != SHA256:
        raise ValueError(f"Unexpected libGDX checksum in {jar}")
    java = args.jdk / "bin/java" if args.jdk else "java"
    javac = args.jdk / "bin/javac" if args.jdk else "javac"
    fixture = ROOT / "tests/fixtures/m1-trip.json"
    with tempfile.TemporaryDirectory() as directory:
        temp = Path(directory)
        (temp / "workbench-recipes.json").write_bytes((HERE / "content/workbench-recipes.json").read_bytes())
        subprocess.run([javac, "--release", "21", "-cp", jar, "-d", temp, HERE / "Livestock.java",
                        HERE / "RegionalFauna.java", HERE / "GroundMotion.java", HERE / "Outposts.java", HERE / "Seasons.java",
                        HERE / "DeepCaves.java", HERE / "Underground.java", HERE / "Habitat.java", HERE / "Wildlife.java", HERE / "WorldRules.java", HERE / "StageE.java", HERE / "FieldBag.java", HERE / "WildTerrain.java", HERE / "Survey.java", HERE / "Pieces.java", HERE / "Joinery.java", HERE / "Dynamics.java", HERE / "Storm.java", HERE / "Runoff.java", HERE / "RiverMap.java", HERE / "RiverSupply.java", HERE / "Resident.java", HERE / "Frontier.java", HERE / "Vault.java", HERE / "Pasture.java", HERE / "Encounters.java", HERE / "Workshop.java", HERE / "Combat.java", HERE / "Ferry.java", HERE / "Freight.java", HERE / "Bucket.java", HERE / "Barge.java", HERE / "Fishing.java", HERE / "Skiff.java", HERE / "Meadow.java", HERE / "ReedHare.java", HERE / "TripWorld.java", HERE / "TripReplay.java",
                        ROOT / "tests/StrataCheck.java", ROOT / "tests/LandscapeCheck.java", ROOT / "tests/ExplorationCheck.java", ROOT / "tests/CraftingCheck.java",
                        ROOT / "tests/SurvivalCheck.java", ROOT / "tests/BlockInteractionCheck.java",
                        ROOT / "tests/PlayerMovementCheck.java", ROOT / "tests/StorageCheck.java",
                        ROOT / "tests/WorkbenchCheck.java", ROOT / "tests/FieldBagCheck.java"], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str,[temp,jar])),
                        "StrataCheck", fixture, temp / "shaft.save"],check=True)
        landscape = [java, "-cp", os.pathsep.join(map(str, [temp, jar])), "LandscapeCheck", fixture]
        samples = [subprocess.check_output([*landscape, order], text=True) for order in ("forward", "reverse")]
        assert samples[0] == samples[1], "Terrain differed across JVMs or generation orders"
        print(samples[0], end="")
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "FieldBagCheck", fixture, temp / "pack.save"], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "WorkbenchCheck", fixture, temp / "workbench.save"], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "StorageCheck", fixture, temp / "storage.save"], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "PlayerMovementCheck", fixture, temp / "movement.save"], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "BlockInteractionCheck", fixture, temp / "building.save"], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "SurvivalCheck", fixture, temp / "survival.save"], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "ExplorationCheck", fixture], check=True)
        subprocess.run([java, "-cp", os.pathsep.join(map(str, [temp, jar])),
                        "CraftingCheck", fixture, temp / "crafting.save"], check=True)
        replay = [java, "-cp", os.pathsep.join(map(str, [temp, jar])), "TripReplay"]
        report = temp / "report.json"
        for mode in ("run", "reopen"):
            subprocess.run([*replay, mode, fixture, temp / "trip.save", report], check=True)
        subprocess.run([sys.executable, ROOT / "scripts/check_trip.py", report], check=True)
        recovery = [fixture, temp / "recovery.save", report]
        interrupted = subprocess.run([*replay, "interrupt", *recovery])
        if interrupted.returncode != 73:
            raise RuntimeError(f"Commit interruption returned {interrupted.returncode}")
        subprocess.run([*replay, "recover", *recovery], check=True)
        print("Five route stops, restored edits and position, and pre-commit recovery passed.")
        if args.rendered or args.mesh_order:
            env = os.environ.copy()
            if args.jdk:
                env["JAVA_HOME"] = str(args.jdk.resolve())
            desktop_report = temp / "desktop.json"
            for mode in ("mesh-order" if args.mesh_order else "run", "reopen"):
                subprocess.run([HERE / "play.cmd", mode, temp / "desktop.save", desktop_report],
                               env=env, check=True, timeout=180)
            if json.loads(report.read_text()) != json.loads(desktop_report.read_text()):
                raise RuntimeError("Desktop and headless reports differ")
            print("Desktop and headless coordinates, inventory checkpoints and position agree.")
            runtime = os.pathsep.join(map(str, [HERE / "build/desktop/classes", HERE / "build/desktop/dependency/*", temp]))
            subprocess.run([javac, "--release", "21", "-cp", runtime, "-d", temp,
                            ROOT / "tests/SupplyPreview.java", ROOT / "tests/MobDesktopCheck.java",
                            ROOT / "tests/PackDesktopCheck.java", ROOT / "tests/LandscapeDesktopCheck.java"], check=True)
            subprocess.run([java, "--enable-native-access=ALL-UNNAMED", "-cp", runtime,
                            "LandscapeDesktopCheck", temp], check=True, timeout=90)
            subprocess.run([java, "--enable-native-access=ALL-UNNAMED", "-cp", runtime,
                            "MobDesktopCheck", temp], check=True, timeout=90)
            subprocess.run([java, "--enable-native-access=ALL-UNNAMED", "-cp", runtime,
                            "PackDesktopCheck", temp], check=True, timeout=90)
            subprocess.run([java, "--enable-native-access=ALL-UNNAMED", "-cp", runtime,
                            "PackDesktopCheck", temp, "first-trip"], check=True, timeout=90)
            subprocess.run([java, "--enable-native-access=ALL-UNNAMED", "-cp", runtime,
                            "PackDesktopCheck", temp, "flint"], check=True, timeout=90)
            subprocess.run([java, "--enable-native-access=ALL-UNNAMED", "-cp", runtime,
                            "PackDesktopCheck", temp, "skiff"], check=True, timeout=90)
            subprocess.run([java, "--enable-native-access=ALL-UNNAMED", "-cp", runtime,
                            "PackDesktopCheck", temp, "river"], check=True, timeout=90)


if __name__ == "__main__":
    main()
