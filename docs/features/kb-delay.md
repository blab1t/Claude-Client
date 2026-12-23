# KB Delay

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-23: It did not feel like it works. The delay itself did: with "Always" at 400 ms, about 90% of the hits on the
  test server came 0.4 s later. It just did not help. When every hit comes later by the same time, all of them throw as
  far as before, and the red flash waited too, so every hit looked normal. Now the knockback waits for something that makes
  it weaker, and damage shows at once.

## Requirements
- 2026-12-23: Knockback that arrives a moment later.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- "Next hit": a knockback replaces the motion, so of two that arrive together only the last one counts. The first hit
  waits for the second one and then both arrive as soon as the player stands on the ground, where friction is much
  stronger. Nobody can get hurt more often than every 500 ms, so the wait has to be a bit longer than that. In a real fight
  on the test server, the next hit came within 400 ms 1% of the time, within 500 ms 60% and within 600 ms 70%.
- "Landing" only delays hits taken in the air and ends on the ground. Velocity can answer them with a jump reset there.
- "Time is up" only shifts the knockback. It does not get weaker.
- Damage (red flash, sound, fewer hearts) is shown at once. The game never answers those packets, so the server cannot
  tell. More food has to wait though, because it allows sprinting again.
- Anticheats ping right before and right after every knockback, to know when it arrives. Holding back the knockback alone
  would show at once. So everything the server sends waits (`Lag`) and then arrives in the same order, like a short lag.
- When the knockback turns up, the ping before it would already be answered. So everything always waits 10 ms while the
  module is on, and that ping is still there to wait along. Measured: both pings get answered 0.2 ms apart, just as
  without the module.
- Grim only requires the last one of several knockbacks that get answered together (`calculateRequiredKB` in its public
  source, read on 2026-12-23). After a real lag that is what happens too.
- What it still changes: the ping goes up for a moment, and always right after a hit. That is why there is a chance.
  Other players also stand still on the screen while everything waits.
- It does nothing against single hits, or a zombie that only hits once per second.
- Measured between two real clients: the attacker always stays in reach and hits with the gaps from the test server. Velocity
  is on Smart, AimAssist and AutoClicker are on, chance is at 100. Sprint hits were measured twice, 26 or 27 hits each time.

  | | Off | Time is up (400 ms) | Landing | Next hit |
  |---|---|---|---|---|
  | Blocks back per sprint hit | 1.76 | 2.27 | 0.99 | -0.18 |
  | Blocks back per normal hit | -0.09 | 0.38 | | -0.74 |
  | Own hits in 14 s against sprint hits | 31 | 15 | 32 | 33 |

  Below zero, the player still got closer to the attacker. "Time is up" even costs half of the own hits.
