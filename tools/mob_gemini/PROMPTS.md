# Better mob textures with Gemini

What a mob looks like is painted onto sheets that the game folds round its body. `tools/mob_gemini.py` hands Gemini a sheet 16 times larger with a labelled map, takes back what it paints and lays it onto the same grid, so nothing can end up on the wrong part of the body. A repainted sheet is kept in `tools/mob_art` and wins over the painted one from then on. `undo` goes back.

1. `python tools/mob_gemini.py refs NAME` (or `--all`) writes `body.png`, `legs.png`, `head.png` when the mob has a modelled head, and `about.txt` to `tools/mob_gemini/refs/NAME/`, and the two maps `guide_body.png` and `guide_legs.png` beside them.
2. Give Gemini the sheet and its map, and the prompt for that part below with `{ABOUT}` replaced by `about.txt`.
3. `python tools/mob_gemini.py take SAVED.png NAME body` (or `legs` or `head`). Sheets come back at twice the detail (128x64), which the game draws on the same boxes. `--scale 1` keeps the old size and `--scale 4` doubles it again. Before and after lands in `tools/mob_gemini/compare/`.
4. `python tools/mob_gemini.py undo NAME body` if it is worse.

## Body sheet (upload body.png first, then guide_body.png)

> You are repainting the texture sheet of a creature in a blocky voxel game.
>
> The first image is the creature's current sheet, 16 times larger, on flat pure green (#00FF00). The second image is a labelled map of the same sheet: every rectangle is one face of one box of the body (HEAD front, ARM left, BOOT back and so on) and the game folds the sheet round the boxes, so a face only ever shows the part of the body it is labelled with.
>
> Repaint the coloured rectangles of the first image as far better pixel art. Return one image of exactly the same size.
>
> Rules that make the picture unusable if broken:
> 1. Every rectangle stays exactly where it is at exactly the same size. Paint only inside the rectangles that are coloured in the first image. Everything else stays flat pure #00FF00: no shadow, glow, outline, border or texture on the green.
> 2. Pixel art on a grid of square cells 8 image pixels wide, lined up with the edges of the rectangles and the corner of the image. Every cell is one flat colour. No anti aliasing, blur, soft brush, gradient inside a cell, photo texture or noise.
> 3. No words, letters, numbers, signature, logo, watermark, grid lines or frame anywhere.
> 4. It stays the same creature: keep what it wears, its main colours and its idea. Richer and better made, never something else.
>
> What better means:
> - Light from above and a little in front: tops lightest, fronts next, sides a step darker, backs and bottoms darkest. Each material has a ramp of 4 to 6 tones from deep shadow to a crisp highlight, with shadows a little cooler and more saturated and highlights a little warmer. Never just the same colour made lighter or darker.
> - Materials you can read: cloth with folds, seams and a darker hem; leather with stitching, creases and scuffed edges; metal with a bright rim, rivets, dents and a few scratches; skin and bone with soft shading; wood with grain; dirt, soot, frost or rust where it would really gather.
> - Depth at the joins: a dark line of shadow under a collar, belt, cuff or strap and where the arm meets the shoulder, and small highlights on raised things like buttons, buckles, knuckles and plate edges.
> - HEAD front is the face. Give it clear eyes with a highlight, brows and a mouth, and an expression that says what the creature is, unless the face is hidden by a mask, a sheet or a helmet, in which case paint that instead with the same care. The other head faces are its hair, hood, the back of the helmet or the back of the head.
> - Things line up across faces: a belt, hem, stripe or strap that goes round the body sits at the same height on the BODY front, right, left and back, and the same on the arms and boots. The ARM faces are drawn once and worn on both arms, and the BOOT faces on both feet.
> - The HAT faces are an outer layer just outside the head. If they are green in the first image keep them green. If they are coloured they are a hood, hat, hair or horns: paint them as that.
> - It reads from 15 blocks away: one strong dark, one clear light and one accent colour that stands out. No big flat areas of a single tone, and no noisy speckle either.
> - In the spirit of the game's own creature skins (its zombie, villager, illager and piglin) with more care and more detail: hand placed pixels, not a filter.
>
> The creature: {ABOUT}

## Legs sheet (upload legs.png first, then guide_legs.png)

Use the body prompt with the second paragraph and the face rules swapped for these:

> The first image is the sheet for the creature's waist and legs, 16 times larger, on flat pure green (#00FF00). The second image is a labelled map of it: WAIST is the band round the hips and the lower body, LEG is one leg, and both legs share the same LEG faces.
>
> Paint trousers, skirt, robe, leg armour, fur or whatever the creature has there. The WAIST and LEG faces meet at the hips, so a belt, hem or coat tail carries across from one to the other. Darker at the back of the legs and the inside of the knee, lighter on the front of the thigh and the toe.

## Head model (upload head.png)

> The image is the texture of a small model on the creature's head: a helmet, hat, mask, horns, hair or a head of its own. It is 16 times larger on flat pure green (#00FF00). Every coloured square is one face of one small box of the model, and there is no map for it: keep each square's main colour and where its lighter and darker side is, so the faces still fit together.
>
> Then the same four rules and the same idea of better as for the body. The creature: {ABOUT}

## When it comes back wrong

> Something moved. Put every coloured rectangle back exactly where it is in the first image, at the same size, with flat pure #00FF00 everywhere else, and keep the painting you did inside them.

> Too soft. Redo it as crisp pixel art: every 8 by 8 cell one flat colour, hard edges between cells, no blur and no gradient inside a cell.
