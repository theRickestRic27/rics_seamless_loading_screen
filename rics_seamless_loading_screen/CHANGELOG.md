# Changelog

## 1.0.0 (2026-12-17)

Version 1.0.0 declared by Ric for the Modrinth store release (replaces 0.3.3 on the store line). Adds Spanish translations for all 21 `es_*` locale codes Minecraft 26.3 offers (`es_es` base copied to every `es_*`); config screen labels, buttons, notes, dye color names and the multiplayer "Press Escape to cancel" hint now use language keys instead of hard-coded English. Includes the 0.3.3 fixes.

## 0.3.3 (2026-12-15)

PATCH: config screen Save / Defaults / Cancel row sits 10 px above the bottom edge of the panel background (was 2 px). The multiplayer connect hint "Press Esc to cancel" disappears as soon as the login enters the joining phase, before the terrain loading screen takes over.

## 0.3.2 (2026-12-12)

Loading bar fixes reported by Ric: the multiplayer terrain bar no longer sits empty (remote servers send no stage progress, so terrain progress is counted from chunk packets), the connect bar moves with the login phase instead of staying at 0%, with the loading bar Off nothing is drawn (the vanilla bar no longer leaks through), and singleplayer and multiplayer use the same 182 px raid bar.

The 0.3.2 test build crashed on the connect screen (`hintBar` null): mixin field initializers do not run for ConnectScreen's private constructor, so the bar is now created lazily.

## 0.3.1 (2026-12-12)

Fix: ConnectScreen mixin no longer injects into missing `keyPressed` (broke multiplayer Join). Esc abort lives on `Screen.keyPressed` with a ConnectScreen check. Uses Common Lib `ProgressBar` (`depends` ≥1.1.0); local `LoadingProgressBar` removed.

## 0.3.0 (2026-12-12)

Multiplayer connect with a seamless screenshot: hide Logging in / status and Cancel; show raid bar at 0% (when the bar is on) with "Press Esc to cancel" above; Esc aborts like Cancel. Info text still shows when the loading bar is off. Local `LoadingProgressBar` mutable API ready to swap for Common Lib ProgressBar later.

## 0.2.5 (2026-12-12)

Config panel height about 80 % of the screen (notes and Save at the bottom). Own Mod Menu entrypoint restored so Configure opens again (Common Lib provided factories alone did not).

## 0.2.4 (2026-12-11)

Depends on Ric's Common Lib `>=0.1.0`. Config open key and Mod Menu factory use `ConfigKeybinds`; config panel uses shared `ConfigPanelLayout` (autosize). Own `SeamlessModMenu` removed.

## 0.2.3 (2026-12-11)

Leave screenshots use the current window size (ultrawide keeps the full view). Drawing covers the whole screen (crop, no grey bars). Config key uses SDL Keypad 4 scancode 92 (26.3 is SDL, not GLFW 324); a previously saved unbound key is reset to Keypad 4 on first tick.

## 0.2.2 (2026-12-11)

Config open keybind defaults to numpad 4. Category is Ric's Seamless Loading Screen (not Miscellaneous). Label: Open Ric's Seamless Loading Screen config. (0.2.2 used GLFW code 324 by mistake; fixed in 0.2.3.)

## 0.2.1 (2026-12-11)

Progress bar moved to the bottom of the screen with the same 12 px margin it had at the top.
Progress bar color is one expandable button showing the 16 dye swatches (notebook Tags Config style), not a cycle button (`gui-design-guidance.mdc` R2).

## 0.2.0 (2026-12-11)

Raid-style loading progress bar (notched boss bar) while the screenshot is shown; color is one of the 16 dye colors (default red); on/off in the config (`showLoadingBar`, `loadingBarColor`).
Config screen no longer shows sound, blur, tint, capture resolution or blocked servers; those stay at their built-in defaults, and the blacklist is not applied (code kept).
Version bump is MINOR: new player-facing options.

## 0.1.1 (2026-12-11)

Removed the loading terrain content (chunk map, "Loading terrain" text, progress bar) and the "Generating Chunks" text with the section count while the screenshot is shown; the screenshot is now shown alone. The vanilla loading screen is unchanged when there is no screenshot.
New icon with a margin around the item (item x24).

## 0.1.0 (2026-12-10)

First release of the fork of Seamless Loading Screen 2.2.1 by Minenash, ported to Minecraft 26.3 (Fabric Loader 0.20.1, Java 25).

All features of the original: screenshot on leaving (pause menu, window close, kick), shown behind the joining screens and faded out over the world, per-server mode in Edit Server, blacklist, blur, tint, sound, capture resolution, archive, world icon, folder per account.
New config screen in the workspace style (YACL dropped); key binding unbound by default; Mod Menu entry.
Fixed: doubled screenshot path (the old path is still read), "Default for servers" had no effect, singleplayer after a disabled server stayed disabled, fade counted frames, the wait time was not honored.
Leaving waits only for the GPU copy; the PNG is written in the background.
Dropped: NeoForge build, Bedrockify compatibility.
