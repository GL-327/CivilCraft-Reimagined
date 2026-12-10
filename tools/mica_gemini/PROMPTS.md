# M.I.C.A with Gemini (Nano Banana 3)

Ready to go. Nothing below has been sent to Gemini yet.

## How a change goes

1. `python tools/mica_gemini.py refs` writes every layer of hers on flat green at 9:16, plus `sheet.png` (front), `sheet_side.png` and `sheet_fx.png`, to `tools/mica_gemini/refs/`.
2. In the Gemini app (gemini.google.com, your Google AI Pro plan, signed in) open Images or pick an image mode in the mode picker so Nano Banana 3 draws it. Upload the layer to change and `sheet.png` for context, then paste a prompt from below.
3. Save what it makes. If it carries the Gemini sparkle in a corner, paint over it in green first.
4. `python tools/mica_gemini.py take <saved.png> front/<layer>` puts it back as that layer. The old one goes to `tools/mica_gemini/kept/`.
5. `python tools/mica.py --sheet sheet.png` to look, `--export` once she looks right, then test in game.

A round trip with no edit lands on the same pixels, so a careful edit lines up with her rig.

## Rules for every prompt

Paste this ahead of each prompt:

> Edit the uploaded image. Keep the canvas size, the figure's position, pose, proportions and outline exactly where they are. Keep the flat pure green (#00FF00) background with no shadow or gradient on it. Keep the soft anime cel shading and line weight of the original. Her hair and irises are drawn in neutral greys on purpose (the game tints them): keep them grey.

## 1. Touch up (fix her slightly)

> Clean up this layer: remove stray dark specks and halo pixels along the hair edges, close gaps in the line art, even out the line weight and make the shading on the skin smooth. Change nothing else.

Write what you want fixed in its place when you know (hands, face, side view).

## 2. More frames

Her arm poses are `arm.<pose>.png` (side, clasp, hips, chest, cheek, think, wave, wave2, cheer, cheer2, stretch, yawn). Two frame moves look jumpy. For an in-between upload both frames:

> These are two frames of the same arm movement. Draw the frame halfway between them on the same canvas, same arm, same style.

New poses to add the same way: point, salute, shade eyes, hands on knees, hug herself, fan herself, hold up a small light.

## 3. Environmental interaction

Each needs a new layer from Gemini and a hook in the mod (`Weather`, `Light`, `Surroundings` in `src/main/java/com/civilcraft/assistant`):

- rain: holding a small umbrella, or hands over her head
- snow or cold: arms wrapped round herself, shoulders up
- desert or nether heat: fanning herself with one hand
- dark: holding up a small glowing light
- danger near: fists up on guard
- sitting on the edge of the hotbar: a new seated body set, front and side

> Redraw only her arms (or: her whole figure) so she is <pose>. Keep her face, hair, outfit and body exactly as they are.

## 4. Wardrobe: what she wears under a skirt (studio request)

Today `briefs()` in `tools/mica.py` (and its side view in `tools/mica_side.py`) draws plain white briefs in code. The plan is drawn layers `front/under.<style>.png` and `back/under.<style>.png` that the build uses when present, and a choice for them in her wardrobe (`Wardrobe.java`). Those code changes come after the art.

> On this adult woman, redraw only the underwear that shows under her skirt: fitted to her hips with real fabric shading, a lace trim, a small bow at the front and a seam line. Use a smaller, higher-cut style that shows more of her hips. Opaque fabric, no sheer parts. Keep the skirt, legs and everything else unchanged.

Keep it non-explicit: underwear only, only where the skirt already lets it show. If Gemini refuses a prompt, draw that layer by hand or change the drawing code instead. Don't reword the prompt to get past its filter.
