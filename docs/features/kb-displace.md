# KB Displace

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-23: "Only near edges" as an option. Displacing in normal flat fights must stay possible.
- 2026-12-23: Did not work on a zombie, and no head flick was ever visible.
  Mistakes to avoid: it only accepted players as targets, and turned only for the server without showing it.
  The Sprint module did nothing while the sprint key had no button, so there was no sprint hit to steer. Hold keys
  with `Input.hold`, because the game's `KeyBinding.setKeyBindState` ignores keys nobody bound.
  Test every cheat on a zombie too, that is the first thing it gets tried on.
  Done: mobs count, turns up to "Flick angle" instead of only as far as the hitbox, and "Show flick" moves the
  own screen along.

## Requirements
- Void mode: find the angle the void is at and aim the knockback there.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- In 1.8.9 the extra knockback of a sprint or Knockback hit follows the attacker's yaw, not their position.
- The attack packet is sent before that tick's rotation, so the server uses the yaw of the tick before.
  A click is therefore held back for one tick: that tick sends the turn, the next one hits, already looking back.
- Only a sprint hit (or the Knockback enchantment) can be steered, and a hit ends the sprint on the server without
  telling the client. That is what "W-tap after hits" is for. Without it only the first hit of a sprint works.
- The turned yaw is used for movement too, so sent movement and sent rotation agree (`Look`).
