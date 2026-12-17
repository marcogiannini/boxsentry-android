#!/usr/bin/env python3
"""Genera CHANGELOG.md dalle note di rilascio in .github/release-notes/vX.Y.Z.md.

La data di ogni versione è quella del commit che ha aggiunto le sue note (oggi se non è ancora
nel repository). Uso: python3 tools/gen_changelog.py
"""
import datetime
import os
import re
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
NOTES = os.path.join(ROOT, ".github", "release-notes")
REPO = "https://github.com/marcogiannini/boxsentry-android"


def version_key(name):
    return tuple(int(x) for x in re.findall(r"\d+", name))


def added_on(path):
    try:
        out = subprocess.run(["git", "log", "--diff-filter=A", "--format=%cs", "--", path], cwd=ROOT, capture_output=True, text=True).stdout.split()
        if out:
            return out[-1]
    except OSError:
        pass
    return datetime.date.today().isoformat()


files = sorted((f for f in os.listdir(NOTES) if re.fullmatch(r"v\d+\.\d+\.\d+\.md", f)), key=version_key, reverse=True)
out = [
    "# Changelog",
    "",
    "Novità di ogni versione di BoxSentry per Android. Gli APK firmati sono nelle [Release](" + REPO + "/releases).",
    "",
    "<!-- File generato da tools/gen_changelog.py: modifica le note in .github/release-notes/ -->",
    "",
]
for f in files:
    v = f[1:-3]
    body = open(os.path.join(NOTES, f), encoding="utf-8").read().strip()
    out += [f"## [{v}]({REPO}/releases/tag/v{v}) — {added_on(os.path.join('.github', 'release-notes', f))}", "", body, ""]
open(os.path.join(ROOT, "CHANGELOG.md"), "w", encoding="utf-8").write("\n".join(out))
print("CHANGELOG.md:", len(files), "versioni")
