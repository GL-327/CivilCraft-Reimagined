# Continue from here

Written 14 December 2026, after a full bug hunt through the mod.

## Short report

The mod starts, runs and can be played from start to finish. The unit suite, the server game tests and the client smoke, menus and update runs all pass, and the pictures were looked at. Three more client tests play a new player's first days, a Chair and a Mayor, and every kind of boss fight. Everything is on `origin/port/26.4`.

**The worst of what was broken, now fixed**

- Cancelling an ender chest page unlock let a player copy items, or lose what they put in afterwards.
- Picking up a full minion deleted whatever did not fit in the pack.
- An upgraded minion or spawner came back as Tier I when it was picked up. Tier V costs 200,000 coins to reach.
- `/town relocate` and then disband gave a second Cornerstone.
- Buying shares with an empty purse pushed the price up for free.
- One broken tick in a world boss fight stopped every later world boss until an admin stepped in.
- Every fully drawn arrow counted about nine times for the bows that react to one.
- Fourteen items healed a fifth of what their text says.
- A custom mob saved with its chunk could come back as a plain one after a restart, without its look, moves or drops.
- The tactical minimap went dead after a log out and `/minimap` handed out another.

**Your backwards blade** is the Plate Cutter. In the right hand it was never wrong. In the left hand every weapon in the mod was turned outward and moved to the wrong side, because the game already mirrors the left hand and our models did it a second time. All of them are rebuilt. The night scythe (N-22-NS) really was backwards in both hands and is turned round.

**What still needs your eyes** is listed at the end.

## Everything fixed

Items and money
- Ender chest page unlock, minion pickup, second Cornerstone, free share price pushes (above).
- A sale past the daily cap that came to 0 coins took the item anyway. It is refused now.
- A minion lost the cycle it was in whenever somebody opened it.
- Shards in a sample case that did not divide by the team vanished at the end of a run. They are dealt out one by one.
- A slayer contract paid nothing when its holder dropped out before the last blow. The pay waits on the board.
- Picked up machines keep their tier, and minions keep their fuel.
- Saplings from a felled tree were lost when the stump could not take them.
- Field kit potions were lost when a run's recovery called the death off.
- Loot that arrives a moment late no longer vanishes with a player who has just left, and the rest of a stack that only half fits is dropped at their feet.

Fights and items
- Full draws, the fourteen heals and the left hand holds (above).
- Healing and helping items (Elsewhere Globe, Moult Bow, Kind Note, Whitebird, Bedside Lancet, Marshal's Command, the Colossus set, Sovereign's aura) also helped the player you were fighting.
- Spare Frame's repeat kills could run through a whole crowd. The limit of two works.
- Leviathan's Rise opened a whirlpool on everything it bit. The Bollard Maul launched what it was meant to hold. Replay and the Lancet wasted their charge on a target that had just died.
- Anchor Pike, Anchor Maul and Chorus Thorn had no swing of their own.
- `bossHealthMultiplier` did nothing for world bosses.
- A Volatile Nemesis dies once before it dies, also when one hit takes it.
- A mirror of the Riftwalker no longer strikes after it is broken.

Saved files
- A damaged position in a save file stopped the server from starting. The file is set aside and the server starts.
- One player's unreadable record stopped the sidebar and the perks of everyone behind them. Only that part starts over and the old value is kept beside it.
- A spawner of a kind that no longer exists stopped every spawner after it.

The world
- Looks on magma cubes, goats and vexes floated above the body.
- Custom mobs no longer burn in daylight. Some are props and stood there on fire.
- The dragon's bar now shows its phase. It never did, because the game writes the dragon's own name over it.
- Thinning showed Defense as -99. It stops at 0.
- The sidebar called the End "Capitol" with 100% fidelity.
- Void ore that was blown up left its note behind, so a block placed there paid out as ore.
- Ring beacons in `/warp` landed one ring short.
- The Transit Device pulled a player back if they had left a copy by `/warp` and logged in again.
- Spawners counted only mobs within 10 blocks, so leading them away broke the cap.
- The spent emitter of a Laser Drill charged at double speed.
- End city chests ignored the `endUpdate` flag.
- Growlamp gear and the Bloom combo ripened crops, and the Bilge Pump drained water, inside other people's claims.

Government and settlements
- The Chair's settlement grants were finished in the code with no way to reach them. `/gov` has a page for them now, and the record names the settlement where it printed its id.
- The Chair's Land tax did nothing. It is used now, and `settlementLandTaxPerTier` is gone from the config.
- A vetoed grant from last week opened up this week's limit.
- A party whose leader left went to the earliest member and now goes to the one who has played most.
- A moved settlement kept the appeal of its old ground.
- A chunk that unloaded while it was being scanned counted as dark and empty.
- A won siege left its bar on the screen.
- A second court case could shorten a sentence that was already running.
- Coins a full purse could not take were lost with a dissolved settlement. They go to the Treasury.
- When a team of two split up, the one left could start again at once and hand the whole research tree to new players.

Screens
- An item kept saying what it needs after the research or level was reached. It is sent again right away.
- The rift's own bar carried the guardian's name beside the guardian's bar. It counts down the time left.
- A run's keeper and the device's guards fall under the name they fought under.
- Small wrong words: the ender chest page to unlock, the perk slot kept for the Vice Chair, an empty purse at the exchange, "1 goods", a stray "UNCOMMON BLOCK" under heads in the trade screen and no answer after `/town place`.
- Tooltips broke every line a second time and left single words under each. 26.4 wraps at about 28 letters unless it is told not to, and it is told now.
- The fidelity line in the sidebar was cut before its number. Research branch names are cut at whole words.
- The plates behind "Inventory" and "Crafting" are calmer, and "Site Market" is written out in the breadcrumb.

## Decisions made for you

- **Glowing mobs from tunnels**: read as a bug report. Nothing glows through walls and the test checks it.
- **The old spawn build**: never found. The new Capitol design stays, and `/cca capitol build classic` still draws the old hall.
- **"Hill for hill"**: the line stays and a proposed sentence behind it says the ground slips away from the tunnel. All new lore is in `docs/LORE.md` section 7, marked (Proposed), so you can strike any of it.
- **Names** (Copy Transit Device, the seven drift biomes, the End names): kept as proposed.
- **Run stops**: the lore said 31, 62, 93 and 124 and the game stops at 25, 50, 75 and 100. The game is right, since nothing past 100 opens. Noted in the lore as proposed.
- **Cliffs where old land meets new**: left as they are. Smoothing them would change land people have already walked.
- **Gates inside copies let anyone walk down**: kept. Walking is the slow way and the device is the shortcut that has to be earned.
- **Staffs need Enchanting, vanilla gear and relics are not gated**: kept.
- **Torches, ladders, beds, saplings and seeds stay buyable**: they are supplies, not progress.
- **Enchanted materials on the Bazaar skip the research check**: kept. Another player did the research and made them.
- **`/invsee` and the echest views need the player online**: kept.
- **Mayors have a successor now**: after a month away a settlement passes to the steward who has played most, or to a member if it has no steward.
- **Smelted goods have their own daily cap** beside their ore, and **one upkeep payment clears all unpaid days**. Both are how they were written, so they stay.

## What needs your eyes

1. **Strike or keep the proposed lore** in `docs/LORE.md` section 7.
2. **The Plate Cutter in your own hands.** If it still looks wrong to you, say which hand and what you were doing. Held still it points forward in both.
3. **Balance, which no test can judge**: healing items are five times what they were, because they now do what they say. Bows that react to a full draw are weaker, because they no longer fire nine times. The dragon has 400,000 health and the Second Sun 150,000.
4. **A new player can buy almost nothing** before research opens the shelves. It is how the shops were designed, but the purse starts with 2,000 coins and nothing to spend them on.
5. **More than one player at once.** Every test has one real player. Wars, court cases, impeachment, auctions with bids, a signed trade and a rift with a team were read and not played.

## Not tested or not fixed

- The minimap fix was not tried with a real log out, since the test game cannot rejoin.
- The Understudy was fought to its second phase and not beaten.
- The main island's Fold in the End was not seen. The other three hazards were.
- At small windows the sidebar covers the end of long titles. At a normal window size it does not.
- A Two-Shadow standing on the edge of the loaded world can lose its shadow.
- Something sold while a sell order is open cannot be bought back until the server restarts, also when it did not count for the order.
- Half of the last contractor's share is lost when they leave a run early and nobody is left. It reads like a penalty, so it stayed.
- `defaultTraderCoins`, `listingFeeBps`, `minListingFee` and `salesTaxBps` in the market config are read by nothing. The auction house uses its own settings.
- The End still has no sound pass, and the Voidwright's called platform has no model.

## How to check it again

With your server down:

- `.\gradlew.bat --no-daemon test runGameTest` for the unit suite and the server game tests.
- `tools\run-hidden.ps1 -Command ".\gradlew.bat --no-daemon --console=plain runClientGameTest -Ptests=smoke,menus,update"` for the client. Run it alone, with nothing else going on.
- Pictures of everything new: `tour-ui`, `tour-holds`, `tour-rack`, `tour-mobs`, `tour-capitol`, `tour-drill`, `tour-drift`, `tour-biomes`, `tour-device` and `tour-end`.
- Played through: `play-progress`, `play-town` and `play-fights`. Each prints a line with `BUG` in it for anything that is not as it should be.

The pictures land in `build/run/clientGameTest/screenshots`.
