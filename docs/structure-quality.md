# Building good structures in CivilCraft Reimagined

This brief is for any agent that designs or builds a structure, arena or boss room. Read it before you place a single block. Most bad builds come from skipping the early steps, not from a lack of blocks.

## 1. Know what the space is for

Write these down before you build:

- The lore reason it exists inside the MFLUX copied-worlds theme. If there is no reason, stop and ask.
- The boss or event that uses it, and the phases the fight goes through.
- The player count, and the minimum and maximum size of the room.
- The routes in, out and around the room. Every arena needs at least two ways out.

## 2. Fix the scale first

- One block is one metre. A player is 1.8 blocks tall and needs 2 blocks of headroom.
- Arena ceilings: at least 6 blocks for a single boss, 10 or more for a large one. Check the boss hitbox and any flying or leaping moves.
- Doorways: 3 blocks wide for two players side by side, 2 blocks minimum for one.
- Pillars, cover and steps are 1 to 2 blocks wide. Anything thinner reads as a glitch.

## 3. Blockout in silhouette before detail

1. Build the largest masses in one flat material: the walls, the floor, the main volumes.
2. Check the silhouette from outside and from the boss's eye line.
3. Add the secondary volumes: towers, balconies, bridges, sunken pits.
4. Only then add trim, windows, ornament and props.

Never start with a wall of stone bricks and try to make it interesting later.

## 4. Palette rules

- Five materials at most per structure: one main, one accent, one trim, one organic, one light source.
- Use a vanilla reference for each material (see the texture extraction skill in the tool list) so the colours sit with the vanilla world.
- Vary the surface. Repeat a stone with two or three variants, never one block everywhere.

## 5. Three detail layers

- **Structure:** the shell, the main openings, the floors and stairs.
- **Trim:** columns, cornices, buttresses, slabs, stairs used as cornices, lanterns on brackets, banners.
- **Props:** braziers, chains, broken masonry, roots, cobwebs in corners, bones, dead vegetation. Keep props out of walking lanes.

Each layer needs its own pass. Do not finish the structure layer and call it done.

## 6. Lighting

- Hostile mobs spawn on block light 0 to 7. Light every arena that isn't meant to be dark, and leave the darkness where it is part of the design.
- Light sources sit on walls, brackets and pillars, not in the middle of the floor where they block movement.
- Vary the colour of light only if the lore gives a reason.

## 7. Boss fight design

- Map each fight phase to a zone of the room. A phase change should change the room, not just the boss's health.
- Leave cover that the boss can break or that the player can use, and say which is which.
- Check sightlines from the entrance to the boss spawn point.
- Put any fall or lava hazard where the player can see it.
- Write the phase list and the zone list in the design note before you build the boss hall.

## 8. Render and critique loop

Do not call a build finished until you have looked at it. Render and compare:

1. Top-down view.
2. Isometric view from the entrance.
3. Cross-section through the boss zone.
4. Boss eye-line view.

Score the build against this rubric, from 1 to 5 each. Anything under 4 gets another pass.

- **Readability:** can a player tell where to go and where the danger is?
- **Scale:** does the room feel the right size for the fight?
- **Silhouette:** does the outline read from a distance?
- **Detail density:** is there enough detail, and is it in the right places?
- **Variety:** do the surfaces, props and lights vary without looking random?
- **Flow:** are the routes in, out and around the room clear?
- **Lore fit:** does it match the MFLUX copied-worlds theme?

## 9. Anti-slop checklist

Reject the build if any of these are true:

- Floating blocks or walls with no support.
- Identical pillars or windows repeated in a line with no variation.
- Walls that are one flat colour from floor to ceiling.
- Empty rooms with a single chest and nothing else.
- Props in the middle of a walking lane.
- Lighting that makes the boss or the player hard to see.
- Mobs that spawn inside walls or can't reach the player.

## 10. Before you report done

- Run the render loop in section 8 and include the renders in your report.
- Run the smoke test on the dedicated server, as in the port brief.
- List what you could not verify. Do not claim a fight works until a player has tested it.
- Do not commit. The user commits by hand, with no AI attribution.
