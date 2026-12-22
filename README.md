# ALL CLEAR (Minecraft 1.20.1, Forge 47)

**Warning:** loud sounds, sudden jumpscares, camera spinning and visual distortion.

## Status
This source has NOT been compiled or played yet. Expect that the first build may show errors.

## Build
Windows: install JDK 17 and Gradle 8.8, open a terminal in this folder, run `gradle build`.
The jar appears at `build/libs/AllClear.jar`. The first build downloads Minecraft and takes a while.

No install: upload this folder to a GitHub repository (include `.github`), open the Actions tab,
run "Build AllClear.jar", download the `AllClear` artifact and unzip it.

Put the jar in `.minecraft/mods` with Forge 1.20.1 installed.

## Keys
J = station computer, O = settings, F8 = stop all horror (rebind in Controls).
Re-enable in settings.

## Story (about 20 minutes, 12 chapters, 2 endings)
You run an emergency broadcast station at night. The Announcer has learned the all clear.
Chapters advance on their own. In chapter 12, open the computer and choose.
Use a disposable world: the story changes time and weather (`changeWorld` in
`config/allclear-common.toml` turns this off; `storyPace` changes the speed).

With cheats on: `/allclear chapter 1-12`, `/allclear reset`.

The creature: watches from afar, then stalks while you look away, then hunts. It hurts but never kills.

## Safety
Every "crash", terminal, scan and file is a drawing inside the game with invented data.
The code reads and writes only its own Forge config and player save data.
The "Visual distortion" toggle also controls the story fog.
