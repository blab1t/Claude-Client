# Auto update

## Liked
- (nothing yet)

## Wanted changed
- (nothing yet)

## Requirements
- Checks for a new version on its own, downloads it, and removes the old version when the game closes.
- Files come from the website. No private address may ever show up in the client or in this repo.
- Can be switched off: "Auto update" in the Client panel of the menu.

## How it works
- `Updater` reads `latest.txt` when the game starts: edition, version, SHA-256 of the jar and a signature, in one line.
  An update is code that runs on the player's computer, so only what is signed with the private release key counts.
  Without that key, nobody can publish an update, not even with access to the website.
- Windows keeps a jar locked while the game runs. So `Swap` runs as a program of its own once the game closes: it
  removes the old jar and puts the new one in its place. Its log is `claudeclient/update/log.txt` in the game folder.
- When the game gets killed instead of closed, nothing happens, and the next normal close installs the update.
- A mistake in a release reaches everyone, and a client that does not start cannot update itself. Test the jars first.
- The log never shows the address, because players share their logs.
- Raise `version` in `gradle.properties` for every release. Clients only install higher versions.
