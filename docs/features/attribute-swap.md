# Attribute Swap

## Liked
- (nothing yet)

## Wanted changed
- (nothing yet)

## Requirements
- 2026-12-28: Mainly for Knockback sticks and swords: the knockback of the stick with the damage of the sword.
- Many settings and a lot of humanization.
- Very important: the anticheat is very good and flags behavior that is too consistent.

## How it works
- The server works out the damage of the held item once per tick, with the movement packet (`onUpdateEntity`). Knockback
  and Fire Aspect are looked up in the moment of the hit. Swap and hit in the same tick mix both.
- Until the tick after the swap back, hits would have the damage of the stick. Those clicks are left out.
- It only swaps for hits that count, so not while the target still flashes.
- KB Displace holds clicks back in the same tick, so it calls `AttributeSwap.afterClicks` when it is done.
- Measured in the real game with a diamond sword and a Knockback II stick, on a zombie: every one of 45 timed swaps did
  the 8 damage of the sword and threw 2.5 times as hard as the sword. A swap a tick too early did 1 damage. With
  KB Displace and silent AimAssist, the push went 74 to 81° to the side instead of 52°.
- KB Displace plans "Void" turns without the knockback of the stick, since it does not know yet whether a hit gets swapped.
