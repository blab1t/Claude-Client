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
  Done: mobs count, and it turns further than the hitbox.
- 2026-12-23: Has to aim exactly where the target should fly. In a fight on a straight bridge that is about 90° to
  the side.
  Mistake to avoid: it took the smallest turn that crossed void at all, 45° at most, without working out where the
  target lands.
  Done: `Knockback` works out where the hit lands for every angle and takes the one deepest in the void. On a straight
  bridge that is exactly 90° to the closer side. "Max turn" (up to 180) replaces "Flick angle".
- 2026-12-23: Wants it silent, like AimAssist.
  Done: "Silent", on by default, replaces "Show flick". The own camera and hand stay still.
- 2026-12-23: Holding W on a straight bridge still walks off it.
  Cause: turns under 22.5° were not corrected at all, others only roughly, and what was left got forgotten every time.
  A sprint jump also goes where the server's view points, whatever the keys.
  Done: `Steering` copies vanilla's movement and leads back to the own way. It never turns in the tick of a jump. With
  AimAssist on as well, 15 s of W on a bridge one block wide never lead off it, about half a block from the middle at
  most. Before, that fell off up to twice.
- 2026-12-28: The turn should not be a straight line, and not go from 0 to 100 at once.
  Done: "Turn in (ticks)", 2 by default, sometimes one more, and "Curve %" for up and down. "Turn back (ticks)" is 1 by
  default, because the hit only has the target in the crosshair when the view is back in that tick.
  Mistake to avoid: turning further than about 55° for several ticks makes `Steering` let go of W. That ends the sprint,
  and with it the knockback. So only the last tick before the hit goes further than about 50°.
  In the real game on a bridge 3 wide, with silent AimAssist: 29 of 31 hits steered at the default, 25 of 28 with one
  tick, 25 of 31 with four. Never fell off.

## Requirements
- Void mode: find the angle the void is at and aim the knockback there.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- In 1.8.9 the extra knockback of a sprint or Knockback hit follows the attacker's yaw, not their position.
- The attack packet is sent before that tick's rotation, so the server uses the yaw of the tick before.
  A click is therefore held back while the view turns. The tick after the full turn hits, already looking back.
- Only a sprint hit (or the Knockback enchantment) can be steered, and a hit ends the sprint on the server without
  telling the client. That is what "W-tap after hits" is for. Without it only the first hit of a sprint works.
- The turned yaw is used for movement too, so sent movement and sent rotation agree (`Look`). Other keys get pressed
  to keep the own direction. `Steering` adds up how far that still leads off the way, and picks keys that lead back.
- A hit pushes 0.4 away from the attacker, plus 0.5 along the yaw for a sprint and for every level of Knockback. The
  flight is about 4.9 times that in blocks. From the middle of a bridge 1 to 3 wide, one sprint hit is enough. At 5 wide
  it ends right at the edge.
- Velocity needs its hit in the very tick a knockback arrives, so that click is not held back.
