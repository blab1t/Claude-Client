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

## Add a module

1. Extend `Module` in a public class. Add settings with `add(setting, "text")`; the GUI shows the text when the
   setting is clicked. Use `@SubscribeEvent` methods for events.
   Setting types: `BooleanSetting`, `NumberSetting`, `ModeSetting`, `ColorSetting`.
   Configs store values by setting name, so renaming a setting loses them.
2. Public: register it in `ModuleManager`. Premium: add its class name to
   `premium/src/main/resources/META-INF/services/dev.claudeclient.module.Module`.

The GUI, configs, key binds and whitelist then work without extra code. Never check the whitelist or register
on the event bus yourself; `Module` does both.

Helpers: `Players` picks targets, `Look` turns the view (really or silently), `Ballistics` predicts projectiles,
`Draw3D` draws in the world and `Render2D.OVERLAY` on the screen. `Input.hold` holds a key, even one without a button.
Take colors from `Theme`.

## Working on this together (people and AIs)

- Every feature has a notes file: `docs/features/<feature>.md`, or `premium/docs/features/` for premium ones.
  Read it before touching the feature. Write down feedback in it right away: what was liked, what had to change.
- The target server has an advanced anticheat that detects bot-like behavior, such as clicking too consistently.
  Take that into account in every module.
- Run `gradlew build` before pushing. It also runs the tests.
