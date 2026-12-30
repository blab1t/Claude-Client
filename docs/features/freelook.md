# Freelook

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-30: It did not work with a pedal, and there were too many keys to set.
  Cause: "Key" only turned the module on, and "Look around key" had to be held as well. Done: only "Key" is left, it does
  everything through `Module.keyPressed()`, and nothing has to be turned on before.

## Requirements
- 2026-12-30: Settings to invert the directions: "Invert left/right" and "Invert up/down", off at first.
- 2026-12-30: Add freelook. Public.

## How it works
- While the module is on, the mouse turns the camera in third person. Its key (left Alt at first) turns it on while held, or
  with one press in Toggle. The
  player's rotation does not change and no rotation is sent, so walking and clicks still go where the player faces.
- The player gets the camera's rotation only while the world is drawn, but not while their own body is drawn. The game
  needs it to stop the camera at walls and to choose the chunks to draw.
- The mouse is taken from whatever mouse helper is set, so it works together with raw input mods.
