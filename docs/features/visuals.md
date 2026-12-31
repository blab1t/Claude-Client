# Visuals (ESP, BedESP, ItemESP, Trajectories, ProjectileWarning, EnemyArrows, BedAlarm)

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-23: No warning for an arrow shot at oneself. Own projectiles must count once they come back.
  Done. Mistakes to avoid: own arrows were left out on purpose. Also, in singleplayer the player could get entity
  id 0, and vanilla does not send the speed of arrows shot by id 0, so they never flew back on the client.
  And vanilla's area lookup misses the own player after joining or teleporting, until they enter another chunk.
- 2026-12-23: Asked three times where to turn the arrows off. They are "EnemyArrows" in the Render panel: left-click for
  on and off, right-click for the settings. Mistake to avoid: answering that in passing. Put it first, with a picture.
- 2026-12-23: The arrows pointing to enemies must be configurable.
  Done: shape, size, distance from the crosshair, colors, texts and range.
- 2026-12-23: Landing on top of a block (safe) needs another color than hitting its side, and hitting a player
  must look different again.
  Done: `LandingColors`, used by Trajectories and ProjectileWarning.
- 2026-12-23: Never show the own hitbox when a projectile is about to hit. Done.
- 2026-12-23: No "Pearl landed" mark. A pearl is only marked while it flies. Done.
- 2026-12-30: ItemESP must also show the number when the items are no stack but lie in the same spot.
  Done: "Count together (blocks)", 0.5 at first.
- 2026-12-30: BedESP should have a setting that highlights obsidian around the bed.
  Done: "Highlight obsidian" with its own color. Only counts blocks connected to the bed, up to four layers.
- 2026-12-31: A white box sometimes flashed up on the screen.
  Fixed: new items outside the view got their box in the wrong place until their first tick, and ItemESP
  joined that with the other iron into one huge box. `Draw3D.box` now waits for the first tick.

## Requirements
- Player ESP that also shows invisible players.
- Bed ESP: box around beds. Option to highlight open sides (air, water, fire...) in a slightly different color.
- Item ESP for iron, gold, diamonds and emeralds, each can be turned on or off.
- Trajectories for projectiles and fireballs. Fireball paths must be straight, not curved like arrows.
- Added on request 2026-12-23: bed defense blocks, arrows to off-screen enemies, alert when someone is near
  the own bed, enemy armor and held item, marker where thrown pearls land.
- Show where flying projectiles will land. Play a warning sound when one is going to hit the player.
