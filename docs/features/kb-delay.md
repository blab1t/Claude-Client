# KB Delay

## Liked
- (nothing yet)

## Wanted changed
- (nothing yet)

## Requirements
- 2026-12-23: Knockback that arrives a moment later.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- Anticheats ping right before and right after every knockback, to know when it arrives. Holding back the knockback alone
  would show at once. So everything the server sends waits (`Lag`) and then arrives in the same order, like a short lag.
- When the knockback turns up, the ping before it would already be answered. So everything always waits 10 ms while the
  module is on, and that ping is still there to wait along. Measured: both pings get answered 0.2 ms apart, just as
  without the module.
- What it still changes: the ping goes up for a moment, and always right after a hit. That is why there is a chance.
- "In the air" only delays hits taken in the air and ends when the player lands. The knockback then starts on the ground,
  where it is much weaker, and Velocity can answer it with a jump reset.
- Measured with "In the air" at 100% and jump resets, against four hits in a row: 15 of 16 normal hits got a jump reset
  instead of 6. Sprint hits threw back 7.4 blocks instead of 15.4.
