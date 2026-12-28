# Velocity

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-28: Wants to set how exact the jump resets are, as 0 to X ticks off.
  Done: "Perfect jumps %" and "Ticks off". The others press jump 1 to X ticks late, mostly by 1. The knockback has lifted
  the player off the ground by then, so a late one looks human but does nothing: 0.56 blocks back in the real game, the same as without a jump, and 0.09
  with a perfect one. Too early is not possible,
  because the hit is not known before it arrives.

## Requirements
- 2026-12-23: Jump reset and reduce, plus a smart mode that takes the better one of the two for the situation.
- 2026-12-23: A setting for the chance that a jump reset happens.
- Only ways a player could do by hand too. Never change the knockback itself (percentages, cancelling, reversing).
- Very important: the anticheat is very good and flags behavior that is too consistent. Being right every time is what
  gives a jump reset away.

## How it works
- The knockback stays exactly as the server sent it. The module only presses jump or attack in the tick it arrives.
- Jump reset: a sprint jump adds 0.2 towards the view, and its 0.42 upwards replaces what the hit throws up. That only
  helps on the ground and while sprinting towards the attacker, otherwise it makes the way back longer.
  `Knockback.thrownBack` works out which it is, and the module only jumps when that saves something.
- Reduce: a sprint hit on a player multiplies the own speed by 0.6. Vanilla does not do that for hits on mobs, so against
  a zombie only the jump reset does something.
- Reduce needs attack held or an own hit within the last second. It pulls the next click of the AutoClicker forward,
  so the clicks per second stay the same. KB Displace does not hold that click back.
- Smart hits back whenever it can hit a player, and jumps otherwise. Hitting back was as good as a jump reset against
  every normal hit and better against sprint hits. It also shows less, because someone in a fight clicks all the time.
- In a combo, a jump often keeps the player in the air until the next hit, and in the air that one throws much further.
  So Smart does not jump in a combo of normal hits. "Jump reset" does, at the chance that is set.
- Both chances wander slowly up and down, because everyone has good and bad moments. 100% stays 100%.
- Measured in the real game while running at the attacker, all chances at 100:

  | Blocks thrown back | Nothing | Jump reset | Reduce | Both |
  |---|---|---|---|---|
  | One normal hit | 0.56 | 0.09 | 0.16 | 0.00 |
  | One sprint hit | 2.55 | 1.66 | 1.03 | 0.39 |
  | Four sprint hits in a row | 18.0 | 15.4 | 13.3 | 7.9 |

  With "Reduce hits" at 3, one sprint hit throws back 0.65 blocks.
- A real zombie: at 100% it jumped at 17 of 18 hits. The last one came from behind, where a jump throws further.
