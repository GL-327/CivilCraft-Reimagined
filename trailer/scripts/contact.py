"""Makes a contact sheet of the rendered trailer: one frame from the middle of each of the most telling clips.

    python scripts/contact.py [out/CivilCraft-Trailer.mp4] [out/contact-sheet.png]
"""
import json
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
COLUMNS = 3
TILE = (640, 360)


def moments():
    data = json.loads((ROOT / "src" / "timeline.json").read_text(encoding="utf-8"))
    fps, at, picks = data["fps"], 0, []
    for clip in data["clips"]:
        frames = round(clip["dur"] * fps)
        if clip.get("sheet"):
            name = clip.get("copy", {}).get("name") or clip.get("label", {}).get("text") or clip.get("big") or clip.get("shot") or clip["kind"]
            picks.append(((at + frames * 0.6) / fps, name.replace("\n", " ")))
        at += frames
    return picks


def main():
    video = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "out" / "CivilCraft-Trailer.mp4"
    target = Path(sys.argv[2]) if len(sys.argv) > 2 else ROOT / "out" / "contact-sheet.png"
    picks = moments()
    rows = (len(picks) + COLUMNS - 1) // COLUMNS
    sheet = Image.new("RGB", (COLUMNS * TILE[0], rows * (TILE[1] + 30)), (12, 12, 12))
    draw = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.truetype("arial.ttf", 20)
    except OSError:
        font = ImageFont.load_default()
    with tempfile.TemporaryDirectory() as tmp:
        for i, (seconds, name) in enumerate(picks):
            still = Path(tmp) / f"{i}.png"
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-ss", f"{seconds:.3f}", "-i", str(video), "-frames:v", "1", str(still)], check=True)
            image = Image.open(still).convert("RGB").resize(TILE)
            x, y = (i % COLUMNS) * TILE[0], (i // COLUMNS) * (TILE[1] + 30)
            sheet.paste(image, (x, y + 30))
            draw.text((x + 8, y + 4), f"{int(seconds // 60)}:{seconds % 60:04.1f}  {name}", fill=(242, 196, 109), font=font)
    target.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(target)
    print(f"wrote {target} with {len(picks)} frames")


if __name__ == "__main__":
    main()
