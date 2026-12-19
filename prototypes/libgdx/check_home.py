"""Run the packaged home screen against a disposable player directory."""
import json
import os
from pathlib import Path
import subprocess
import socket
from contextlib import ExitStack
import tempfile

ROOT = Path(__file__).resolve().parents[2]
PACKAGE = ROOT / "prototypes/libgdx/build/desktop"
with tempfile.TemporaryDirectory() as folder:
    cp = os.pathsep.join(map(str, [folder, PACKAGE / "first-trip-1.0.jar", PACKAGE / "dependency/*"]))
    subprocess.run(["javac", "--release", "21", "-cp", cp, "-d", folder,
                    ROOT / "tests/CrackCheck.java", ROOT / "tests/SupplyPreview.java", ROOT / "tests/HomeDesktopCheck.java", ROOT / "tests/HomeSharedCheck.java",
                    ROOT / "tests/TrailMarkerDesktopCheck.java", ROOT / "tests/ExpeditionCheck.java", ROOT / "tests/PixelCheck.java"], check=True)
    subprocess.run(["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp,
                    "PixelCheck", folder], check=True, timeout=90)
    subprocess.run(["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp,
                    "PixelCheck", folder, "wide"], check=True, timeout=90)
    subprocess.run(["java", "-cp", cp, "ExpeditionCheck", ROOT / "tests/fixtures/m1-trip.json", folder],
                   check=True, timeout=60)
    for launch in ("seed", "join"):
        subprocess.run(["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp,
                        "HomeDesktopCheck", str(Path(folder) / launch), launch], check=True, timeout=120)
    print("Direct seed and guest settings passed.")
    for scale, display in [("invalid", "true"), ("NaN", "false"), ("1.5", "invalid")]:
        preferences = Path(folder) / "preferences"
        preferences.mkdir(exist_ok=True)
        (preferences / "settings.properties").write_text(
            f"lookScale={scale}\nfullscreen={display}\n", encoding="utf-8")
        subprocess.run(["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp,
                        "HomeDesktopCheck", str(preferences), "settings", scale, display], check=True, timeout=120)
    print("Settings recovery passed for malformed sensitivity, NaN and invalid display mode.")
    subprocess.run(["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp,
                    "HomeDesktopCheck", str(Path(folder) / "worlds")], check=True, timeout=120)
    subprocess.run(["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp,
                    "HomeDesktopCheck", str(Path(folder) / "worlds"), "reopen"], check=True, timeout=120)
    marker = ["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp, "TrailMarkerDesktopCheck"]
    subprocess.run([*marker, str(Path(folder) / "marker")], check=True, timeout=120)
    # Override only the content resource for a second launch of the same packaged code.
    recipe = json.loads((PACKAGE.parents[1] / "content/workbench-recipes.json").read_text())
    recipe[0]["pattern"] = [["Soil", "Masonry", "Ridgeglass"]]
    (Path(folder) / "workbench-recipes.json").write_text(json.dumps(recipe), encoding="utf-8")
    subprocess.run([*marker, str(Path(folder) / "alternate-marker"), "alternate"], check=True, timeout=120)
    (Path(folder) / "workbench-recipes.json").unlink()
    print("Both marker expeditions passed crafting, distant cap visibility and Continue.")
    for mode in ("explicit", "random"):
        signals = Path(folder) / mode
        signals.mkdir()
        with socket.socket() as probe:
            probe.bind(("127.0.0.1", 0))
            port = str(probe.getsockname()[1])
        with ExitStack() as stack:
            clients = []
            for role in ("owner", "guest"):
                client = stack.enter_context(subprocess.Popen(["java", "--enable-native-access=ALL-UNNAMED",
                    "-cp", cp, "HomeSharedCheck", str(signals), role, port, mode]))
                stack.callback(client.kill)
                clients.append(client)
            for client in clients:
                if client.wait(timeout=100):
                    raise RuntimeError("Shared menu check failed")
        print(f"Two-window hosting and B-first recovery passed with {mode} seed.")
