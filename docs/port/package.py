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
ARCHIVE = "解汀阳_1230019461_移動應用程序開發_个人项目作业_浪间齐射.zip"
# Keep the Gradle project path ASCII even when the ZIP has a Chinese display name.
FOLDER = "XieTingyang_1230019461_Tidebreak"
ENTRY = "00_从这里开始.html"
PROGRAMS = "01_游戏程序"
VIDEOS = "02_演示视频"
SOURCE = "03_AndroidStudio_Source"
FILES = {
    "apk": ("Tidebreak-Android.apk", PROGRAMS + "/Tidebreak-Android.apk"),
    "jar": ("Tidebreak-Desktop.jar", PROGRAMS + "/Tidebreak-Desktop.jar"),
    "walkthrough": ("Tidebreak-Walkthrough.mp4", VIDEOS + "/01_完整通关演示.mp4"),
    "trailer": ("Tidebreak-Trailer.mp4", VIDEOS + "/02_独立宣传片_四海航迹.mp4"),
}


def source_paths():
    paths = subprocess.check_output(["git", "ls-files", "-z", "--", "Tidebreak/"], cwd=ROOT)
    for path in paths.decode().strip("\0").split("\0"):
        src = ROOT / path
        relative = src.relative_to(GAME)
        if not src.is_file() or src.is_symlink() or not src.resolve().is_relative_to(GAME):
            raise ValueError(f"Invalid game source path {relative}")
        yield src, Path(SOURCE) / relative


def index():
    css = (HERE / "port.css").read_text(encoding="utf-8")
    font = base64.b64encode((HERE / "Harbor.ttf").read_bytes()).decode("ascii")
    css = css.replace('url("Harbor.ttf")', f'url("data:font/ttf;base64,{font}")')
    page = (HERE / "menu.html.in").read_text(encoding="utf-8")
    page = page.replace('<link rel="stylesheet" href="port.css">', f"<style>\n{css}</style>")
    for name in ("voyage", "harbor", "port"):
        js = (HERE / (name + ".js")).read_text(encoding="utf-8")
        page = page.replace(f'<script src="{name}.js"></script>', f"<script>\n{js}</script>")
    paths = {"entry": ENTRY, "game": PROGRAMS, "source": SOURCE}
    for token, (_, dest) in FILES.items():
        paths[token] = dest
        paths[token + "_name"] = Path(dest).name
    return re.sub(r"\{\{(\w+)\}\}", lambda m: paths[m[1]], page)


def build(folder, artifacts, preview_only):
    # An existing directory could contain personal saves, IDE state or older release files.
    if not preview_only:
        for target in (folder, folder.parent / ARCHIVE):
            if target.exists():
                raise FileExistsError(f"Choose a fresh output directory, already exists: {target}")
        payload = [(artifacts / name, dest) for name, dest in FILES.values()]
        for src, _ in payload:
            if not src.is_file():
                raise FileNotFoundError(src)
        for src, rel in list(source_paths()) + payload:
            out = folder / rel
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, out)
    page = index()
    (folder / ENTRY).write_text(page, encoding="utf-8")
    for target in re.findall(r'(?:src=|href=|url\()"([^"]+)"', page):
        if not target.startswith("data:") and not (folder / target).exists():
            raise FileNotFoundError(target)


def compress(folder):
    archive = folder.parent / ARCHIVE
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
    p.add_argument("--preview-only", action="store_true", help=f"Refresh only {ENTRY} in an existing preview")
    args = p.parse_args()
    target = args.output / FOLDER
    build(target, args.artifacts, args.preview_only)
    if not args.preview_only:
        compress(target)
