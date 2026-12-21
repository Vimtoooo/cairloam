"""Verify observer isolation and the unprompted M3 goal without starting a player session."""
from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
from unittest.mock import patch

import playtest


def main():
    with TemporaryDirectory() as tmp:
        root = Path(tmp)
        session = root / "first"
        jar = root / "build/desktop/first-trip-1.0.jar"
        jar.parent.mkdir(parents=True)
        jar.write_bytes(b"test build")
        args = ["playtest.py", "m3", str(session), "--seed", "-17"]
        output = StringIO()
        with patch.object(playtest, "HERE", root), patch.object(sys, "argv", args), \
                patch.object(playtest.subprocess, "run") as run, redirect_stdout(output):
            playtest.main()
            assert output.getvalue() == "Bring ridgeglass home.\n"
            assert run.call_args.args[0][-3:] == ["TripDesktop", "--seed", "-17"]
            assert Path(run.call_args.kwargs["env"]["LOCALAPPDATA"]) == session.resolve()
            notes = session / "observations.md"
            text = notes.read_text(encoding="utf-8")
            assert "Food remaining" in text and "After the discovery task only" in text
            assert len(text.split("SHA-256: ")[1].splitlines()[0]) == 64
            notes.write_text("observer edits", encoding="utf-8")
            with redirect_stderr(StringIO()):
                try:
                    playtest.main()
                except SystemExit as error:
                    assert error.code == 2
                else:
                    raise AssertionError("Existing session reused")
            assert notes.read_text(encoding="utf-8") == "observer edits"
            run.assert_called_once()
        playtest.prepare_session("b4", root / "bench", 17)
        assert "ridgeglass" not in (root / "bench/observations.md").read_text(encoding="utf-8")
        playtest.prepare_session("stage-f", root / "trail", 41027)
        text = (root / "trail/observations.md").read_text(encoding="utf-8")
        assert text.index("find your way home") < text.index("Guided follow-up") < text.index("roaming threats")
        assert "Separate disposable shared world" in text and "F3" in text
    print("Goal, disposable path, observer worksheet and reuse rejection passed.")


if __name__ == "__main__":
    main()
