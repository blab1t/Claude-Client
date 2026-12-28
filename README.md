# ClaudeClient

Modular Minecraft 1.8.9 (Forge) client for servers that invite people to test their anticheat.
Modules only run in singleplayer and on servers listed in `ServerWhitelist.java`.

## Build

Run Gradle with Java 11 to 17; the game itself needs a Java 8 JDK installed.

`gradlew build` writes the jars to `build/libs`. `gradlew runClient` starts a dev game.

- `claudeclient-<version>-public.jar`: open source client, built from `src/` only.
- `claudeclient-<version>-premium.jar`: public client plus `premium/`. Only built when that folder exists.

`premium/` is a separate private repo cloned into this folder. It is git-ignored here; never commit or mention
its contents in the public repo. Add `-Ppublic` to build or run without it.

## Ported modules

- **Blink**: inbound, outbound, or both; optional real-time entity/block updates and activation position markers.
- **Timer**: configurable Minecraft tick speed with mouse, damage, and falling conditions.
- **Stasis**: configurable Minecraft tick speed that returns to 1.0 while eating or placing blocks.
- **Bluetooth Break**: accelerated block breaking for all blocks or only obsidian.
- **NoHurtCam**: removes the camera shake when you take damage.

## Updates

When the game starts, the client asks `client.blabit.dev` for a newer version. It downloads it in the background and
puts it in the place of the old jar when the game closes. Only versions signed with the release key get installed.
To turn this off, use "Auto update" in the Client panel of the menu. It needs Java 8u141 or newer; the client itself
also runs on older ones, without updates.

## Add a module

1. Extend `Module` in a public class. Add settings with `add(setting, "text")`; the GUI shows the text when the
   setting is clicked. Use `@SubscribeEvent` methods for events.
   Setting types: `BooleanSetting`, `NumberSetting`, `ModeSetting`, `ColorSetting`.
   Configs store values by setting name, so renaming a setting loses them.
2. Public: register it in `ModuleManager`. Premium: add its class name to
   `premium/src/main/resources/META-INF/services/dev.claudeclient.module.Module`.

The GUI, configs, key binds and whitelist then work without extra code. Never check the whitelist or register
on the event bus yourself; `Module` does both.

Helpers: `Players` tells who is an enemy, `TargetChoice` picks one of them, `Look` turns the view (really or silently),
`SilentAim` keeps a view for the server that the own mouse does not move, `Ballistics` predicts projectiles and
`Knockback` where a hit sends someone and how far, `Lag` holds back what the server sends, `Draw3D` draws in the world
and `Render2D.OVERLAY` on the screen, `Toast.show` shows a short message. `Input.hold` holds a key, even one without a
button. Take colors from `Theme`.

## Working on this together (people and AIs)

- Every feature has a notes file: `docs/features/<feature>.md`, or `premium/docs/features/` for premium ones.
  Read it before touching the feature. Write down feedback in it right away: what was liked, what had to change.
- The target server has an advanced anticheat that detects bot-like behavior, such as clicking too consistently.
  Take that into account in every module.
- Run `gradlew build` before pushing. It also runs the tests.
