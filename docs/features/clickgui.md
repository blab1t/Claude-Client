# ClickGUI

## Liked
- (nothing yet)

## Wanted changed
- 2026-12-23: Must not look Minecraft themed. Wants it cleaner and modern.
  Done: smooth system font, rounded shapes, switches and animations. No Minecraft font or hard-edged boxes.
- 2026-12-23: Keep the first click GUI and mix it with the modern design.
  Done: separate draggable panels per category like the first version, in the modern style.
  Mistake to avoid: a new look was asked for, not a new layout. Do not replace the panels with one big window.
- 2026-12-23: Scrolling must not move the panel off the screen, only the list inside it.
  Done: a panel ends at the bottom of the screen at the latest and its list scrolls.
- 2026-12-23: No description at the bottom of the screen. Clicking a setting shows a small text about that setting.
  Done: `add(setting, "text")`. Every new setting needs such a text.
- 2026-12-23: The color scheme must be customizable.
  Done: Colors panel with ready-made schemes and a color picker. Read colors from `Theme`, never hard-code them.
- 2026-12-23: The UX of the configs (the user calls them profiles) had to be reworked.
  Done: they work like module rows. Click loads, right-click or the dots offer rename, duplicate and delete.
- 2026-12-23: Right-clicking a setting must show and hide its text too.
  Done, without changing the setting. That is why a list setting no longer goes back one option on a right-click.
- 2026-12-23: Wants to walk while the menu is open, as an option.
  Done: "Walk in this menu" in the Client panel. Keys go to the menu while typing a name or picking a key.
- 2026-12-23: Walking in the menu did not work.
  Cause: another mod changes vanilla's `MovementInputFromOptions` so that nobody moves while a screen is open.
  Done: the menu has a `MovementInput` of its own and puts the old one back when it closes.
- 2026-12-23: Configs need hotkeys.
  Done: "Key" below each config's actions. Loading one that way shows its name at the top of the screen.
- 2026-12-29: The size of the menu must be adjustable.
  Done: "Menu size %" in the Client panel. It applies when the slider is let go. When the panels no longer fit next to
  each other, they are drawn closer together, and the saved layout stays as it is.
- 2026-12-29: Texts must only show on a right-click, and modules must not have one.
  Done. Replaces the rule from 2026-12-23 that a normal click shows them too.
- 2026-12-29: A config must only change when the user clicks save. Saving a loaded config as another one overwrites that.
  Done: "Save to <name>" at the top of the Configs panel, orange while something is not saved. "Save here" below another
  config overwrites it after a second click and selects it. "Undo unsaved changes" loads the saved values again.
  Loading another config or making a new one asks first, but not when modules were only switched on or off. A config's
  hotkey never asks, it only tells that changes are gone. Layout, colors, client settings and hotkeys of configs still
  save on their own.
- 2026-12-29: Configs must be easy to export and import.
  Done: "Export to clipboard" copies a config as text, "Import config" adds the one from the clipboard. The content of a
  config file works too. An import never replaces a config and is not loaded on its own. The text leaves out default
  values to fit into a chat message, so a default that changes in a later version changes for the importer too.

- 2026-12-30: Mouse buttons and the pedals of a steering wheel must work as hotkeys too.
  Done for every hotkey in the menu: mouse buttons, and buttons, pedals, sticks and hats of wheels, joysticks and gamepads.
  The left mouse button stops picking a key instead. Pedals rest at one end of their axis (1 on a Logitech G29), so they
  count from a quarter of their way. `KeySetting.takePress()` and `Keys.isDown()` cover all kinds, never ask `Keyboard`.
  The key that opens the menu is one of Minecraft's own controls and only takes keys and mouse buttons.

## Requirements
- Built first, before the cheats.
- Very modular client; several configs, each with different cheats enabled.
