"""Build the standalone course ZIP or the matching static site for GitHub Pages."""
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
REPORT = HERE.parent / "report.pdf"
REPOSITORY = "https://github.com/tingyangxie/Tidebreak"
VERSION = "v8.1.0"
GITHUB_ZIP = "XieTingyang_1230019461_Project.zip"
ASSETS = "app/src/main/assets"
ICON = "app/src/main/res/drawable-nodpi/crest.png"
ARCHIVE = "解汀阳_1230019461_项目作业.zip"
FOLDER = "Tidebreak"
ENTRY = "StartHere.html"
PROGRAMS = "Program"
VIDEOS = "Videos"
SOURCE = "Code"
FILES = {
    "apk": f"{PROGRAMS}/Tidebreak.apk",
    "jar": f"{PROGRAMS}/Tidebreak.jar",
    "walkthrough": f"{VIDEOS}/完整通关演示.mp4",
    "trailer": f"{VIDEOS}/宣传片.mp4",
}
# GitHub normalizes both Chinese MP4 names to default.mp4. Keep the Chinese
# labels and accept the two distinct download names when rebuilding the ZIP.
RELEASE_NAMES = {"walkthrough": "Playthrough.mp4", "trailer": "Trailer.mp4"}


def payload_paths(artifacts):
    for key, dest in FILES.items():
        src = artifacts / Path(dest).name
        if not src.is_file() and key in RELEASE_NAMES:
            src = artifacts / RELEASE_NAMES[key]
        if not src.is_file():
            raise FileNotFoundError(src)
        yield src, dest


def source_paths():
    paths = subprocess.check_output(["git", "ls-files", "-z", "--", "Tidebreak/"], cwd=ROOT)
    for path in paths.decode().strip("\0").split("\0"):
        src = ROOT / path
        relative = src.relative_to(GAME)
        if not src.is_file() or src.is_symlink() or not src.resolve().is_relative_to(GAME):
            raise ValueError(f"Invalid game source path {relative}")
        yield src, Path(SOURCE) / relative


def targets(online):
    download = f"{REPOSITORY}/releases/download/{VERSION}/"
    tree = f"{REPOSITORY}/tree/{VERSION}/Tidebreak"
    values = {
        "edition": "online" if online else "offline",
        "report": REPORT.name,
        "entry": ENTRY, "game": PROGRAMS, "videos": VIDEOS, "source": SOURCE,
        "repo": REPOSITORY, "repo_label": REPOSITORY.removeprefix("https://"),
        "icon": "crest.png" if online else f"{SOURCE}/{ICON}",
        "assets": "assets" if online else f"{SOURCE}/{ASSETS}",
        "bundle": "Tidebreak.js" if online else f"{SOURCE}/web/Tidebreak.js",
        "code_href": tree if online else f"{SOURCE}/",
        "folder_link": download + GITHUB_ZIP if online else f"{SOURCE}/",
        "folder_en": "Offline ZIP" if online else "Local · Code/",
        "folder_zh": "完整提交包" if online else "本地源码 · Code/",
        "source_link": tree if online else REPOSITORY,
        "source_label": "GitHub",
        "jar_help": "下载后双击 JAR" if online else "双击 Program/ 中的 JAR",
        "jar_help_en": "Open the downloaded JAR" if online else "Open the JAR in Program/",
        "jar_path": "在下载目录运行" if online else "在 Program 目录运行",
        "jar_path_en": "In your download folder" if online else "Run in Program/",
        "error_zh": "加载失败，请重试或下载完整提交包。" if online else "请完整解压，在浏览器中重新打开。",
        "error_en": "Try again or download the offline ZIP." if online else "Extract the full ZIP and try again in a browser.",
    }
    for key, path in FILES.items():
        name = Path(path).name
        values[key + "_name"] = name
        values[key] = path
        if online:
            values[key] = "videos/" + RELEASE_NAMES[key] if key in RELEASE_NAMES else download + name
    return values


def index(online=False):
    css = (HERE / "port.css").read_text(encoding="utf-8")
    font = base64.b64encode((HERE / "Harbor.ttf").read_bytes()).decode("ascii")
    css = css.replace('url("Harbor.ttf")', f'url("data:font/ttf;base64,{font}")')
    page = (HERE / "menu.html.in").read_text(encoding="utf-8")
    page = page.replace('<link rel="stylesheet" href="port.css">', f"<style>\n{css}</style>")
    for name in ("voyage", "harbor", "port", "browser"):
        if name == "browser":
            code = "\n".join((HERE / f"{s}.js").read_text(encoding="utf-8")
                             for s in ("drawing", "sound", "controls"))
            js = "(() => {\n" + code + "\n})();"
        else:
            js = (HERE / f"{name}.js").read_text(encoding="utf-8")
        page = page.replace(f'<script src="{name}.js"></script>', f"<script>\n{js}</script>")
    if online:
        page = page.replace("</head>", '  <link rel="preload" as="script" href="{{bundle}}">\n</head>')
    paths = targets(online)
    return re.sub(r"\{\{(\w+)\}\}", lambda m: paths[m[1]], page)


def write_page(folder, online):
    page = index(online)
    paths = targets(online)
    shutil.copy2(REPORT, folder / paths["report"])
    refs = set(re.findall(r'(?:src=|href=|url\()"([^"]+)"', page))
    refs.add(paths["bundle"])
    for ref in refs:
        if ref.startswith("data:") or ref == REPOSITORY:
            continue
        if online and ref.startswith(REPOSITORY + "/"):
            continue
        if not (folder / ref).exists():
            raise FileNotFoundError(ref)
    (folder / ("index.html" if online else ENTRY)).write_text(page, encoding="utf-8", newline="\n")


def build_pages(folder, streams):
    """Create a standalone Pages tree without builds, source archives or private files."""
    folder.mkdir(parents=True, exist_ok=False)
    (folder / ".nojekyll").touch()
    paths = targets(True)
    for source, destination in [(GAME / ICON, paths["icon"]),
                                (GAME / "web/Tidebreak.js", paths["bundle"]),
                                (GAME / "web/LICENSE-TeaVM.txt", "licenses/TeaVM.txt"),
                                (GAME / "art/RECORDINGS.md", "licenses/RECORDINGS.md"),
                                (GAME / "art/recordings.tsv", "licenses/recordings.tsv")]:
        dest = folder / destination
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, dest)
    for source, _ in source_paths():
        if source.parent == GAME / ASSETS and source.suffix in (".png", ".wav"):
            (folder / "assets").mkdir(exist_ok=True)
            shutil.copy2(source, folder / "assets" / source.name)
        elif source.is_relative_to(GAME / ASSETS / "fonts") and source.suffix != ".ttf":
            dest = folder / "licenses" / source.relative_to(GAME / ASSETS)
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, dest)
    (folder / "videos").mkdir()
    for key, name in RELEASE_NAMES.items():
        shutil.copy2(streams / name, folder / paths[key])
    write_page(folder, True)
    print(folder, "Pages site", sum(p.stat().st_size for p in folder.rglob("*") if p.is_file()), "bytes")


def build(folder, artifacts, preview_only):
    # An existing directory could contain personal saves, IDE state or older release files.
    if not preview_only:
        for target in (folder, folder.parent / ARCHIVE):
            if target.exists():
                raise FileExistsError(f"Choose a fresh output directory, already exists: {target}")
        payload = list(payload_paths(artifacts))
        for src, rel in list(source_paths()) + payload:
            out = folder / rel
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, out)
    write_page(folder, False)


def compress(folder):
    archive = folder.parent / ARCHIVE
    with zipfile.ZipFile(archive, "x") as z:
        for f in sorted(folder.rglob("*")):
            if not f.is_file():
                continue
            method = zipfile.ZIP_STORED if f.suffix in (".jar", ".mp4") else zipfile.ZIP_DEFLATED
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
    mode = p.add_mutually_exclusive_group()
    mode.add_argument("--preview-only", action="store_true", help=f"Refresh {ENTRY} and {REPORT.name} in an existing preview")
    mode.add_argument("--pages", action="store_true", help="Use the two web MP4s and write to a fresh site directory")
    args = p.parse_args()
    if args.pages:
        build_pages(args.output, args.artifacts)
    else:
        target = args.output / FOLDER
        build(target, args.artifacts, args.preview_only)
        if not args.preview_only:
            compress(target)
