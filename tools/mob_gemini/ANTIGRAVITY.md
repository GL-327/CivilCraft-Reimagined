# Job for the Antigravity agent: repaint the mob sheets

Everything is in `C:\Users\Gathe\Desktop\mob-gemini`. Work only in that folder.

`queue.txt` lists the mobs, one name a line, most important first. For each name, top to bottom:

1. Read `refs\NAME\about.txt`. That is `{ABOUT}` in the prompts.
2. For each of `body.png`, `legs.png` and `head.png` that exists in `refs\NAME\`, make one image with your image generation tool, using the prompt for that part in `PROMPTS.md` with `{ABOUT}` filled in:
   - body: edit `refs\NAME\body.png`, with `refs\guide_body.png` as the second image
   - legs: edit `refs\NAME\legs.png`, with `refs\guide_legs.png` as the second image
   - head: edit `refs\NAME\head.png`
3. Save it as `out\NAME\body.png`, `out\NAME\legs.png` or `out\NAME\head.png`. It must have the same 16:9 shape as the reference.
4. Look at it beside the reference. If a coloured rectangle moved, grew or shrank, anything was painted on the green, or there is text or a watermark, make it once more with the "When it comes back wrong" prompt. If it is still wrong, write `NAME PART skipped: why` in `out\skipped.txt` and go on.
5. Add the line `NAME PART done` to `out\progress.txt`.

Do not stop between mobs to ask: go through the whole queue. Do not change any other file, write no code and use no git.

If your image tool cannot take a picture to edit as its input, stop at once and write that in `out\progress.txt`, because a sheet painted from nothing will not fit the body.
