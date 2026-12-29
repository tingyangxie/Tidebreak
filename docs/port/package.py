"""Build the offline menu and a clean submission ZIP from tracked game source and four artifacts."""
import argparse
import base64
from pathlib import Path
import re
import shutil
import subprocess
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
GAME = ROOT / "Tidebreak"
FILES = {
    "Tidebreak.apk": "Game/Tidebreak.apk",
    "Tidebreak.jar": "Game/Tidebreak.jar",
    "Walkthrough.mp4": "Videos/Walkthrough.mp4",
    "Trailer.mp4": "Videos/Trailer.mp4",
}


def source_paths():
    paths = subprocess.check_output(["git", "ls-files", "-z", "--", "Tidebreak/"], cwd=ROOT)
    for path in paths.decode().strip("\0").split("\0"):
        src = ROOT / path
        relative = src.relative_to(GAME)
        if not src.is_file() or src.is_symlink() or not src.resolve().is_relative_to(GAME):
            raise ValueError(f"Invalid game source path {relative}")
        yield src, Path("Source") / relative


def index():
    css = (HERE / "port.css").read_text(encoding="utf-8")
    font = base64.b64encode((HERE / "Harbor.ttf").read_bytes()).decode("ascii")
    css = css.replace('url("Harbor.ttf")', f'url("data:font/ttf;base64,{font}")')
    page = (HERE / "menu.html.in").read_text(encoding="utf-8")
    page = page.replace('<link rel="stylesheet" href="port.css">', f"<style>\n{css}</style>")
    for name in ("voyage", "harbor", "port"):
        js = (HERE / (name + ".js")).read_text(encoding="utf-8")
        page = page.replace(f'<script src="{name}.js"></script>', f"<script>\n{js}</script>")
    return page


def build(folder, artifacts, preview_only):
    # An existing directory could contain personal saves, IDE state or older release files.
    if not preview_only and folder.exists():
        raise FileExistsError(f"Choose a fresh output directory, already exists: {folder}")
    if not preview_only:
        for src, rel in list(source_paths()) + [(artifacts / k, v) for k, v in FILES.items()]:
            out = folder / rel
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, out)
    page = index()
    (folder / "index.html").write_text(page, encoding="utf-8")
    for target in re.findall(r'(?:src=|href=|url\()"([^"]+)"', page):
        if not target.startswith("data:") and not (folder / target).exists():
            raise FileNotFoundError(target)


def compress(folder):
    archive = folder.with_suffix(".zip")
    with zipfile.ZipFile(archive, "x") as z:
        for f in sorted(folder.rglob("*")):
            if not f.is_file():
                continue
            method = zipfile.ZIP_STORED if f.suffix in (".apk", ".jar", ".mp4") else zipfile.ZIP_DEFLATED
            z.write(f, f.relative_to(folder.parent).as_posix(), compress_type=method)
    with zipfile.ZipFile(archive) as z:
        bad_file = z.testzip()
        if bad_file:
            raise ValueError(f"CRC check failed for {bad_file}")
    print(archive, archive.stat().st_size, "bytes")


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("artifacts", type=Path)
    p.add_argument("output", type=Path)
    p.add_argument("--preview-only", action="store_true", help="Refresh only index.html in an existing preview")
    args = p.parse_args()
    target = args.output / "Tidebreak"
    build(target, args.artifacts, args.preview_only)
    if not args.preview_only:
        compress(target)
