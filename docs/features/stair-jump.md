# Stair Jump

## Liked
- (nothing yet)

## Wanted changed
- (nothing yet)

## Requirements
- 2026-12-29: Jump at the right moments while walking up stairs, since that is a lot faster.

## How it works
- A jump in the same tick as a step up loses its height, but keeps the push of the sprint jump. One tick later the
  player stands again. Jumping at any other time ends at the front of the next step and is slower than walking.
- `StairPath` runs the next 12 ticks of the game's movement ahead of time and only jumps when that wins.
- It is all normal game movement. Only the pace of the jumps is hard to do by hand, so chance and delay can be set.
- Holding space or sneak yourself turns it off for that moment.
