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

## Requirements
- Start with something basic, details were left to us.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- Runs after this tick's keys and clicks and before its movement, so it knows the exact next step and a block placed
  right now already counts. Guessing the step from the last motion made it fall.
