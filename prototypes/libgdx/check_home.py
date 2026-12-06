"""Run the packaged home screen against a disposable player directory."""
import os
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
PACKAGE = ROOT / "prototypes/libgdx/build/desktop"
with tempfile.TemporaryDirectory() as folder:
    cp = os.pathsep.join(map(str, [folder, PACKAGE / "first-trip-1.0.jar", PACKAGE / "dependency/*"]))
    subprocess.run(["javac", "--release", "21", "-cp", cp, "-d", folder,
                    ROOT / "tests/HomeDesktopCheck.java"], check=True)
    subprocess.run(["java", "--enable-native-access=ALL-UNNAMED", "-cp", cp,
                    "HomeDesktopCheck", str(Path(folder) / "worlds")], check=True, timeout=120)
