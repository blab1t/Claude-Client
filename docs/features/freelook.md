# Freelook

## Liked
- (nothing yet)

## Wanted changed
- (nothing yet)

## Requirements
- 2026-12-30: Add freelook. Public.

## How it works
- While the key is down (left Alt at first, or press once with Toggle), the mouse turns the camera in third person. The
  player's rotation does not change and no rotation is sent, so walking and clicks still go where the player faces.
- The player gets the camera's rotation only while the world is drawn, but not while their own body is drawn. The game
  needs it to stop the camera at walls and to choose the chunks to draw.
- The mouse is taken from whatever mouse helper is set, so it works together with raw input mods.
