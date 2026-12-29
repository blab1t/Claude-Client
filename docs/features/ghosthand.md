# GhostHand

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-29: What it may do should be configurable. Done: "Mine blocks" and "Place blocks" are switches.
- 2026-12-29: Only for blocks. Done.

## Requirements
- 2026-12-29: Through players, not through walls.

## How it works
- The item in the hand decides: blocks place, everything but a sword mines. With an enemy behind the teammate it does
  nothing, because the click would hit them.
- `Crosshair.ignore` takes players out of `EntityRenderer.getMouseOver`, so vanilla finds the block behind them, with its
  normal reach. Players who are not in the tab list stay clickable, because shopkeepers can be in your team.
