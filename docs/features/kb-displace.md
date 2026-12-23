# KB Displace

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-23: "Only near edges" as an option. Displacing in normal flat fights must stay possible.

## Requirements
- Void mode: find the angle the void is at and aim the knockback there.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- In 1.8.9 the extra knockback of a sprint or Knockback hit follows the attacker's yaw, not their position.
- The attack packet is sent before that tick's rotation, so the server uses the yaw of the tick before.
  The turn therefore has to happen one tick before the hit.
- The turned yaw is used for movement too, so sent movement and sent rotation agree.
