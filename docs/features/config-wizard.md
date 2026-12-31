# Config wizard (website)

## Liked
- The idea of a picture that changes with the answers.

## Wanted changed
- 2026-12-30: The picture must be realistic, so that one sees directly what every setting looks like.
  Done: photos from the real game, and `web/preview.js` draws the modules on top with the camera of the photo.
  When a module draws differently in the client, change it there too.

## Requirements
- A page in `web/` that asks a few questions and makes a text for "Import config". Public modules only.
- `WizardModulesTest` writes `web/modules.js` on every build. `web/presets.js` holds what each answer picks.
  Those values are guesses until someone has tested them against an anticheat.
