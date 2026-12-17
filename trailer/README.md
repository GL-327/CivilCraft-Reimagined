# CivilCraft Reimagined trailer

A 118 second trailer at 1920x1080, 24 fps, H.264 with AAC, built in three steps: the footage is filmed in the game by a
client game test, the score is synthesized in Python and the edit is a Remotion project. Everything here is made from
scratch: no music or sound from the game or anyone else.

```
trailer/
  frames/<shot>/0000.png   filmed frames (not in git)
  public/footage/*.mp4      the frames as clips (not in git)
  public/ui/*.png           menu stills (not in git)
  public/audio/score.wav    the synthesized score (not in git)
  public/art/               M.I.C.A and a copy fragment from the mod's textures
  src/timeline.json         the edit: every clip, its trim, text and hit, in order
  music/score.py            the score and the sound effects, timed from src/timeline.json
  scripts/encode.py         frames to clips
  scripts/contact.py        the contact sheet
```

Run the commands below from the repository root unless they start with `cd trailer`.

## 1. Film the footage

The shots live in `src/gametest/java/com/civilcraft/test/TrailerTest.java`. Each one is a camera path flown in spectator,
one screenshot per frame at 1920x1080 (the HUD and menu shots are taken at window size and doubled later). Never run it
while anything else of yours is building, and never against the live server: it makes its own single player world.

Compile first:

```
bash tools/copies-check.sh compileGametestJava
```

Film everything (about 50 minutes, about 15 GB of frames):

```
export CC_TRAILER_OUT="$PWD/trailer/frames" CC_COPIES="8,16,19,27,35,40,52,57,63,74,85,91,104,112,124" CC_BOSSES="16,40,91" CC_GRAVE="8"
powershell.exe -NoProfile -File tools/run-hidden.ps1 -Command '.\gradlew.bat --no-daemon --console=plain --init-script tools/copies-build.gradle runClientGameTest -Ptests=trailer' -Log 'build-copies\trailer.log' -TimeoutSeconds 9000
```

Film only some of it:

- `-Ptests=trailer-capitol` (or `trailer-ui`, `trailer-mobs`, `trailer-drill`, `trailer-drift`, `trailer-fish`, `trailer-death`,
  `trailer-end`, `trailer-copies`) runs one part. Several can be given with commas.
- `CC_SHOTS=capitol_aerial,copy91_*` films only those shots. A trailing star matches the start of a name.
- `CC_COPIES`, `CC_BOSSES` and `CC_GRAVE` pick copies by number. `CC_MOB_COPY` is the copy the mobs are filmed in (16).
- Adding `trailer-scout` to `-Ptests` takes three stills a shot instead of the full shot, for a quick look at framing.

Progress lines start with `[trailer]` in `build-copies/trailer.log`.

## 2. Encode the frames

```
cd trailer
python scripts/encode.py              # new or changed shots only
python scripts/encode.py copy91_boss  # just these, again
```

## 3. Make the score

```
cd trailer
python music/score.py
```

It reads `src/timeline.json`, so run it again after any change to the edit. Hits land on clips with `"hit"`, whooshes on
`"in": "whip"`, glitches on `"in": "glitch"` and the arrangement follows each clip's `"section"`.

## 4. Edit and preview

```
cd trailer
npm install
npm run dev
```

Studio opens the `Trailer` composition. The edit is `src/timeline.json`: clips play back to back, `trim` is where a clip
starts in its footage, `dur` how long it stays and `rate` its speed. Text goes in `lore`, `big`, `label` and `copy`.

## 5. Render

```
cd trailer
npx remotion render Trailer out/CivilCraft-Trailer.mp4 --codec h264 --audio-codec aac
```

The last line of the end card is a prop. To put the server address there, render with:

```
npx remotion render Trailer out/CivilCraft-Trailer.mp4 --codec h264 --audio-codec aac --props '{"address":"play.example.net"}'
```

The default is "Address in the description".

## 6. Contact sheet

```
cd trailer
python scripts/contact.py
```

It takes one frame from each clip marked `"sheet": true` and writes `out/contact-sheet.png`.
