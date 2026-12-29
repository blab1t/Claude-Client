# HitSelect

## Liked
- (nothing yet)

## Wanted changed
- (nothing yet)

## Requirements
- 2026-12-29: Added on request, without details. The modes are a first suggestion.
- Clicks must not become too regular: "Chance %" and "Let through %" keep some bad hits in.

## How it works
- It only leaves out clicks on an enemy in front, and never clicks itself. Clicks into the air or on blocks are untouched.
- "Useful hits": a target takes no damage while `hurtTime` is above the own ping in ticks. The other modes skip those too.
- "Hit second": an exchange starts with the first damage on either side and ends after 2 s without any. Before it starts,
  clicks are held back until the enemy hits or the wait is over.
- "Criticals": only skips the way up of a jump. Standing on the ground, it hits as usual.
- Runs after AutoClicker and before KB Displace and others that work with the click. A hit Velocity needs always goes through.
