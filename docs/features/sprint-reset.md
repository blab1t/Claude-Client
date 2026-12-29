# Sprint Reset

## Liked
- (nothing yet)

## Wanted changed
- (nothing yet)

## Requirements
- 2026-12-29: Four modes: W Tap, S Tap, Sneak and No Stop.

## How it works
- On the server, a sprint hit ends the sprint. The client does not know and never starts again, so later hits lack the
  extra knockback until the client itself stops sprinting for a tick.
- No Stop walks without sprint for one tick while W stays down. The movement is real, so it fits what an anticheat predicts.
- KB Displace leaves its own W-tap out while this is on.
