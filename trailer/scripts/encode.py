"""Turns the filmed frame folders in frames/ into what the edit uses.

A folder of full-size frames becomes public/footage/<shot>.mp4 at 24 fps. Frames taken at window size (the HUD and menus)
are doubled with nearest-neighbour scaling so the pixel art stays sharp. A folder with a single frame is a menu still and
is copied to public/ui/<shot>.png. Folders already encoded are skipped unless --force or their names are given.

    python scripts/encode.py [--force] [shot ...]
"""
import shutil
import subprocess
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
FRAMES = ROOT / "frames"
FOOTAGE = ROOT / "public" / "footage"
UI = ROOT / "public" / "ui"


def encode(shot: Path, force: bool) -> None:
    pngs = sorted(shot.glob("*.png"))
    if not pngs:
        return
    if len(pngs) == 1:
        UI.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(pngs[0], UI / f"{shot.name}.png")
        print(f"still {shot.name}")
        return
    target = FOOTAGE / f"{shot.name}.mp4"
    if target.exists() and not force and target.stat().st_mtime > pngs[-1].stat().st_mtime:
        return
    FOOTAGE.mkdir(parents=True, exist_ok=True)
    width, _ = Image.open(pngs[0]).size
    scale = [] if width >= 1920 else ["-vf", "scale=iw*2:ih*2:flags=neighbor"]
    command = ["ffmpeg", "-y", "-loglevel", "error", "-framerate", "24", "-i", str(shot / "%04d.png"), *scale,
               "-c:v", "libx264", "-preset", "medium", "-crf", "16", "-pix_fmt", "yuv420p", "-g", "12", "-movflags", "+faststart", str(target)]
    subprocess.run(command, check=True)
    print(f"encoded {shot.name}: {len(pngs)} frames{' (window size, doubled)' if scale else ''}")


def main() -> None:
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    force = "--force" in sys.argv or bool(args)
    shots = [FRAMES / name for name in args] if args else sorted(p for p in FRAMES.iterdir() if p.is_dir())
    for shot in shots:
        encode(shot, force)


if __name__ == "__main__":
    main()
