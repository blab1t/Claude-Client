# BridgeAssist (legit scaffold)

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-23: No learning from the own sneak timing. Randomize it instead.
- 2026-12-23: Wants a setting "Avoid double sneaking": when bridging diagonally, wait until the corner of the
  block before sneaking, instead of sneaking once per edge.
  Done: sneaks right at the corner and keeps on until both blocks are placed.
  Mistake to avoid: while sneaking, look along the walking direction, not at the diagonal block. Next to the middle
  of the bridge that block never gets placed, so the sneak never ended.
- 2026-12-23: Wants "Sneak on jump".
  Done: after a jump near an edge it sneaks in the air, a random moment after leaving the ground, until it landed.
  With the option off it lets go in the air.
- 2026-12-28: "Sneak too long" lasted way too long. Wants to choose how long, and the normal times to differ more.
  Cause: it added 80 to 300 ms. The normal times were almost always 2 or 3 ticks, since keys only count once per tick.
  Done: "Min too long (ms)" and "Max too long (ms)", 30 to 100 by default. `SneakTiming` spreads the normal times over
  1 to 4 ticks at the new defaults of 40 to 190 ms, and now and then 0.
- 2026-12-29: Wants the next slot when the blocks are used up, as a setting: never or on depletion.
  Done: "Next blocks" with a random delay. It keeps sneaking while it waits, since the empty hand would end the bridging.
- 2026-12-29: Wants to choose how long it sneaks during a jump.
  Done: "Min jump sneak (ms)" and "Max jump sneak (ms)". Lets go in the air when the time is up.

## Requirements
- Start with something basic, details were left to us.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- Runs after this tick's keys and clicks and before its movement, so it knows the exact next step and a block placed
  right now already counts. Guessing the step from the last motion made it fall.
