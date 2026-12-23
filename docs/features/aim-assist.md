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

## Requirements
- Must feel human, for example by overaiming now and then and correcting it.
- Very important: the anticheat is very good and flags aim that is too smooth or too consistent.
- Gets tried on a zombie first, so it has to work on mobs.
