"""Verify the legal pages shipped inside the Android and iPhone downloads."""
import sys
from pathlib import Path
from zipfile import ZipFile

legal = Path(__file__).resolve().parents[1] / "docs/legal"
expected = {p.relative_to(legal).as_posix(): p.read_bytes() for p in legal.glob("*/*.md")}
for package in sys.argv[1:]:
    with ZipFile(package) as archive:
        actual = {}
        for entry in archive.infolist():
            _, marker, name = entry.filename.partition("/files/legal/")
            if marker and name.endswith(".md"):
                if name in actual:
                    sys.exit(f"{package}: duplicate legal page {name}")
                actual[name] = archive.read(entry)
        differences = sorted(k for k in expected.keys() | actual.keys() if expected.get(k) != actual.get(k))
        if differences:
            sys.exit(f"{package}: legal pages differ from source: {', '.join(differences)}")
