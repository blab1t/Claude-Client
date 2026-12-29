# AimAssist

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-23: Wants a silent mode, asked for while it was being built.
  Done: "Silent". Only the server sees the aim, clicks hit what it points at, and walking still follows the own view.
- 2026-12-23: Silent mode "isn't really working".
  Cause: the silent turn was added on top of the own view. The own mouse kept pulling the server's aim off the enemy,
  and it only went "Strength %" of the way, leaving the rest to a player who cannot see that aim.
  Done: the server gets a view of its own (`SilentAim`), which the own mouse does not move. Silent always goes all the
  way and never rests. Against a strafing enemy with badly aimed own mouse: 96 % of the time on the enemy instead
  of 35 %, and about 1.6 times the hits. "Speed" 7 or more keeps up better with enemies who circle around.
- 2026-12-23: It stops attacking after running past or through someone, although they should be killed.
  Cause: everyone further from the own crosshair than half the field of view was dropped. Then the crosshair was on the
  ground, AutoClicker started to mine, and "Not while mining" paused the aim for good.
  Done: "Stay on target", on by default. The current target may be anywhere around the player, one block further away and
  out of sight for half a second. AutoClicker does not mine in the middle of a fight, except beds. After running past
  someone who follows, 8 of 10 possible hits land instead of none.
- 2026-12-23: Wants to choose whom it goes for (angle, health, distance and so on), with a smart mode: if someone blocks
  the way to a weak enemy, fight the one in the way until the weak one is in reach, then finish that one.
  Done: "Target" with Angle, Distance, Health, Armor and Smart (`TargetChoice`). Smart goes by the hits someone still
  takes, armor included, and only counts who can be hit right now with nobody in between.
  Mistake to avoid: a dead player stays in the world until the animation is over, and has the least health of all.
- 2026-12-23: Wants it better still, with randomization everywhere.
  Done: it follows changes of direction as fast as "Reaction (ms)" says, sometimes later. That used to be a fixed 120 ms.
  An enemy circling around the player gets hit 19 of 19 times instead of 8.
  Mistake to avoid: a limit per call (`HumanAim.JUMP`) meant something else with 20 calls a second than with 60.
- 2026-12-28: Movements should not be straight lines but also stray up and down, and not speed up from 0 to 100 at
  once. Also wants it to go faster.
  Done: "Curve %" and "Slow start %", both different for every movement. A turn of 30° to the side strays about 2° up or
  down. "Speed" goes up to 15, which is twice as fast as 10. In the real game 15 leaves no
  time to speed up, a turn of 40° takes 50 ms. Up to 10 it starts softly.
  Mistake to avoid: "Up and down %" also shrank that straying. It only counts for the help up and down now.
- 2026-12-29: Headflicks should be humanized even more, by overaiming more.
  Done: "Flick overaim %", "Flick overaim by %" and "Flick from (degrees)". Big turns use these instead of the normal
  overaim settings, and also miss more above or below.

## Requirements
- Must feel human, for example by overaiming now and then and correcting it.
- Very important: the anticheat is very good and flags aim that is too smooth or too consistent.
- Gets tried on a zombie first, so it has to work on mobs.
- Every choice and movement needs some randomness, also when to switch to another enemy.
