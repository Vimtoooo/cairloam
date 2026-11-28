"""Check repository-local Markdown file links. Run from any directory."""

import re
import sys
from pathlib import Path
from urllib.parse import unquote, urlsplit


ROOT = Path(__file__).resolve().parents[1]


def main():
    errors = []
    documents = sorted(ROOT.glob("*.md")) + sorted((ROOT / "docs").rglob("*.md"))
    for document in documents:
        for number, line in enumerate(document.read_text(encoding="utf-8").splitlines(), 1):
            for target in re.findall(r"\]\(([^)]+)\)", line):
                url = urlsplit(target.strip("<>"))
                if url.scheme or url.netloc or not url.path:
                    continue
                destination = (document.parent / unquote(url.path)).resolve()
                if not destination.is_relative_to(ROOT) or not destination.is_file():
                    errors.append(f"{document.relative_to(ROOT)}:{number} -> {target}")
    if errors:
        print("\n".join(errors), file=sys.stderr)
        return 1
    print(f"Local Markdown file links verified across {len(documents)} documents.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
