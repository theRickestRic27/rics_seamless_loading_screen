<img src="src/main/resources/assets/rics_seamless_loading_screen/icon.png" width="128">

# Ric's Seamless Loading Screen

> **Fork.** This is a fork of **Seamless Loading Screen** by **Minenash**, updated to Minecraft 26.3. Original: https://modrinth.com/mod/seamless-loading-screen · Source: https://github.com/Minenash/Seamless-Loading-Screen · Original license: MIT. Based on original version 2.2.1. All original credit goes to Minenash. This fork is not affiliated with or endorsed by the original author.

> **DISCLAIMER!: VIBE-CODED.** This mod was written with AI coding assistants under the direction of theRickestRic27. It is tested as described in the test notes of this README and comes with no warranty (MIT License). Read the code before you trust it.

When you leave a world or a server, the mod takes a screenshot of what you were looking at. The next time you join that world or server, the screenshot is shown behind the loading screens, and once the world is ready it fades out over the real world. Version 1.0.0 (alpha), mod id `rics_seamless_loading_screen`, client only.

Depends on **Ric's Common Lib** 1.1.0+ (`rics-common-lib-*-fabric-26.3.jar` in the same `mods` folder).

Install: put `rics-seamless-loading-screen-1.0.0-fabric-26.3.jar` (from the GitHub release) into the `mods` folder of a Fabric client for Minecraft 26.3 with Fabric Loader 0.20.1 or newer, Fabric API and Java 25. Mod Menu is optional (Configure opens the config screen). Servers do not need the mod. The source is `rics-seamless-loading-screen-1.0.0-source.zip` in the same release.

## How to use

This section describes version 1.0.0. The mod adds no items, blocks or recipes and has no commands.

### Leaving a world takes the screenshot

Leave a singleplayer world or a server the normal way: **Save and Quit to Title** or **Disconnect** in the pause menu. Closing the game window while you are in a world, and being kicked by a server, also take the screenshot. The camera switches to first person and the world is drawn once more at your current window size (so ultrawide fills the whole view) without the menus or the HUD. Leaving is delayed by about one or two tenths of a second while the image is copied; it is written to disk in the background. Closing the window waits until the file is written (about half a second).

The files are PNGs in the game folder:

`screenshots/worlds/singleplayer/<world folder>.png`  
`screenshots/worlds/servers/<address>_<port>.png`  
`screenshots/worlds/realms/<realm name>.png`

You can replace a file with your own picture. To keep your picture, set that server to **Custom / Freeze** (see below).

### Joining shows the screenshot

When you join the same world or server again, the screenshot covers the whole screen (scaled to fill, edges cropped if the aspect does not match) from the start of the connection, through the loading screens, until the world is ready. While it is shown, the loading screen's own chunk map and the "Loading terrain" text are not drawn. A raid-style progress bar (notched boss bar, dye color, default red) can sit near the bottom with a 12 px margin; turn it off in the config if you want the screenshot alone. The bar color is one button that opens the 16 dye colors (same idea as the notebook Tags Config color button). The vanilla loading screen is unchanged when there is no screenshot.

![The screenshot of the world shown while the world loads, with the raid-style progress bar](docs/images/loading-screen.png)

When the world is ready, the screenshot stays over the world for 4 seconds with no text on it, then fades out over 1 second. While it is shown, the camera does not turn with the mouse (the option "Lock camera while fading"). Opening any screen (inventory, chat, pause menu) ends the fade at once.

### Per-server mode

In the server list, select a server and press **Edit**. The button **Seamless Screen** cycles through:

**Enabled**: show the screenshot when joining, take a new one when leaving.  
**Custom / Freeze**: show the stored screenshot, never replace it (use it for a picture you put there yourself).  
**Disabled**: no screenshot at all for this server.

![The Seamless Screen button in the Edit Server Info screen](docs/images/edit-server.png)

Servers you never set use "Default for servers" from the config (Enabled). Singleplayer worlds are always Enabled.

### Controls

There is one key binding, **Open Ric's Seamless Loading Screen config** (Options, Controls, Key Binds, under Ric's Seamless Loading Screen). Default is Keypad 4 (SDL scancode 92). Press it in game to open the config screen (the world does not pause). Rebind in Controls if you want. If an older install left it unbound, the first launch of 0.2.5 resets it to Keypad 4.

### Config

Open the config from Mod Menu (Configure on Ric's Seamless Loading Screen) or with the key binding. The panel is about 80 % of the screen height. Save writes the file and applies it at once, Defaults fills in the default values (without saving), Cancel closes without saving.

![The config screen with the dye color grid open](docs/images/config-screen.png)

The most useful options are the wait and fade durations and the loading progress bar. The full list is in the Config section below.

### Joining a server

When a screenshot is shown behind the connect screen, Logging in and Cancel are hidden. A raid-style bar stays empty (if the loading bar is on) with Press Esc to cancel above it; Esc aborts the join. The hint still shows if the loading bar is Off. When the login reaches the joining phase, Press Esc to cancel disappears before the terrain loading screen takes over.

### Multiplayer notes

Only your client needs the mod. Servers do not see it. The screenshot is taken from your own view, so it never shows other players' screens.

## Config

File: `config/rics_seamless_loading_screen.json` in the game folder (written at the first start). Player-facing values can also be set in the config screen. Numbers are clamped to the range given here; an unreadable value keeps the previous setting.

| Key | Default | What it does |
| --- | --- | --- |
| `time` | `80` | Ticks (20 = 1 second) the screenshot stays over the world before fading. 0 to 1200. |
| `fade` | `20` | Ticks the fade takes. 0 to 1200. |
| `disableCamera` | `true` | The mouse does not turn the camera while the screenshot is over the world. |
| `showLoadingBar` | `true` | Show the raid-style progress bar while the screenshot loads. |
| `loadingBarColor` | `red` | Dye color of the bar (any of the 16 Minecraft dye colors: white, orange, magenta, light_blue, yellow, lime, pink, gray, light_gray, cyan, purple, blue, brown, green, red, black). |
| `archiveScreenshots` | `false` | Also copy each screenshot to `screenshots/worlds/archive/<name>_<date>_<time>.png`. |
| `updateWorldIcon` | `false` | Leaving a singleplayer world also replaces its icon in the world list (a 64 x 64 center crop). |
| `saveScreenshotsByUsername` | `false` | Use `screenshots/<account name>/worlds/` (or `screenshots/offline/worlds/` for offline accounts), for shared game folders. |
| `defaultServerMode` | `ENABLED` | Mode of servers without their own setting: `ENABLED`, `FREEZE` or `DISABLED`. |

Sound, blur, tint and capture resolution are not shown in the config screen. The mod always uses their built-in defaults (no sound, no blur, tint `#212121` at 30 %, capture at the current window size). The keys may still appear in the JSON file and are rewritten to those defaults on load and save.

`blacklistedAddresses` may still appear in the JSON for compatibility with older files. It is not shown in the config screen and is not applied (every server uses its Edit Server mode or the default).

The per-server mode is stored in `servers.dat` under the key `screenshotDisplayMode`, the same key the original mod used.

## Data from the original mod

Screenshots taken by the original Seamless Loading Screen keep working: the folder layout is the same, and a file in the original's doubled path (`screenshots/worlds/screenshots/worlds/...`) is read when the clean path has no file. New screenshots are always written to the clean path. Per-server modes set with the original stay in `servers.dat` and are used. The original's config file (`config/seamless_loading_screen.json`) is not migrated; set the options again in the new screen. Note that the original wrote `ENABLED` for every server it saved, so those servers keep Enabled even if you change "Default for servers". Do not install the original and this fork together.

## Changes from the original

Ported from Minecraft 1.21.2 (Yarn names) to 26.3 (Mojang names, the new extract and render split of the GUI and the game renderer).  
New config screen in the workspace style, without YACL.  
Config key defaults to numpad 4 under the mod's own Controls category.  
No "Loading terrain" chunk map or text over the screenshot; optional raid-style progress bar (dye color) instead of the vanilla loading bar.  
Sound, blur, tint and capture resolution are locked to defaults for players. Blocked-server list is unused.  
Fixed: the doubled screenshot path, "Default for servers" had no effect, a singleplayer world after a disabled server stayed disabled, the fade counted frames instead of ticks, and the wait time was not honored.  
The capture hooks `Minecraft.disconnectFromWorld` instead of the pause-menu button, so other mods' disconnect buttons are covered too.  
Leaving a world waits only for the GPU copy; the PNG is written in the background (the original wrote it on the game thread).  
The loaded screenshot is scaled down once to the window height, so drawing it is a plain copy.  
Dropped: the NeoForge build and the Bedrockify compatibility code.

## Test notes

0.1.1 in game, by Ricardo (2026-12-11): singleplayer leave/rejoin, camera lock, ending the fade with a screen, window close, config screen (scroll, Save, Defaults, Cancel, blur and tint at the time), key binding, GUI scale 2. Multiplayer left untested for now.

0.2.1 scripted client (2026-12-11): expandable 16-dye color grid; red notched bar at the bottom of the loading screenshot (12 px margin).

0.2.2 scripted client (2026-12-11): config key default (wrong GLFW code at the time); category Ric's Seamless Loading Screen.

0.2.3: capture uses native window size; draw covers the screen; config key uses SDL Keypad 4 (92) and migrates a saved unbound key.

0.2.4: depends on Ric's Common Lib; `ConfigKeybinds` + shared `ConfigPanelLayout`; own Mod Menu class removed.

0.2.4 in game by Ricardo (2026-12-11): bottom bar, dye color, bar Off, slimmed config, Keypad 4, ultrawide cover — working (Mod Menu Configure was broken after dropping the entrypoint).

0.2.5: config panel ~80% screen height; Mod Menu Configure entrypoint restored.

0.3.0: multiplayer connect with screenshot hides Logging in and Cancel; Press Esc to cancel (bar at 0% when on; text still when bar Off).

0.3.1: fix ConnectScreen mixin (Join was broken); Esc on Screen.keyPressed; Common Lib ProgressBar (depends ≥1.1.0).

0.3.2: loading bar moves in multiplayer (terrain chunk progress on remote servers; connect bar follows the login phase) instead of staying at 0%; with the loading bar Off, no bar is drawn at all; singleplayer and multiplayer use the same 182 px raid bar.

0.3.3: config screen bottom buttons sit 10 px above the panel bottom edge (was 2 px); the Press Esc to cancel hint on multiplayer connect disappears at the joining phase, before terrain loading.

1.0.0: Modrinth release version declared by Ric. Config screen labels, buttons, notes and the multiplayer Esc hint now come from language files; full Spanish translations for all 21 `es_*` locale codes in Minecraft 26.3 (`es_es` base copied to every `es_*`).

Performance (from 0.1.0 scripted notes, still apply: no server code): integrated server about 0.15 ms/tick average with the mod; join decode 73 to 113 ms once; leave delay 83 to 142 ms; PNG write 420 to 600 ms on a worker.

## Developer notes

Build: `.\gradlew.bat build` with `JAVA_HOME` pointing at a JDK 25 (Loom 1.19.7, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Gradle 9.8.2). Output: `build/libs/rics-seamless-loading-screen-1.0.0-fabric-26.3.jar`. Compile against `releases/rics-common-lib-1.1.0-fabric-26.3.jar`.

Sources in `src/main/java/dev/rics/seamless_loading_screen/`:

`SeamlessLoadingScreen` client entrypoint: config load, `ConfigKeybinds.registerOpenConfig` (KP_4), HUD layer for the fade, client tick.  
`SeamlessConfig` Gson config with clamping; locked defaults for sound, blur, tint and resolution.  
`SeamlessConfigScreen` config screen (`ConfigPanelLayout` from Ric's Common Lib; panel ~80 % screen height).  
`SeamlessModMenu` Mod Menu entrypoint (Configure); falls back to `ConfigKeybinds.screenFactory` when registered.  
`ScreenshotLoader` file paths, loading the texture, background replacement, fade overlay and state.  
Common Lib `ProgressBar` for the raid-style loading bar and the connect Esc hint.  
`LeaveCapture` delays a leave call, renders and copies the frame, saves the PNG, archive copy and world icon, then runs the leave call.  
`DisplayMode`, `ServerDataExtension` per-server mode.  
`mixin/` hooks: `MinecraftMixin`, `ClientCommonPacketListenerImplMixin`, `ClientPacketListenerMixin`, `GameRendererMixin`, `ConnectScreenMixin`, `ScreenMixin`, `LevelLoadingScreenMixin` (fade start, hides chunk map, loading text and vanilla bar, draws the 182 px raid bar when enabled), `GuiMixin`, `MouseHandlerMixin`, `OptionsMixin`, `ServerDataMixin`, `ManageServerScreenMixin`.

The icon is built with the workspace script `scripts/make-icon.ps1` from `docs/icon/framed-photo-16.png` (drawn for this fork), with `-ItemFraction 0.75` (item x24, a margin around the frame).

Test environment (`../test-env/`, not in the jar): `setup.ps1` prepares the client and server (libraries, assets and JDK are shared read-only with the Litematica Cannon test env), `start-client.ps1`, `start-server.ps1`, `agent.ps1` and `send.ps1` drive them.

## Credits

Original mod: **Seamless Loading Screen** by **Minenash** (author listed in the original `fabric.mod.json`), https://modrinth.com/mod/seamless-loading-screen, source https://github.com/Minenash/Seamless-Loading-Screen, MIT License, version 2.2.1 used as the base.  
Contributors to the original repository (from its git history): Dragon-Seeker, Calum, Jakob, Riflusso, vortixo, Jacob Birkett, Samekichi, Blodhgarm, xeli, CM360, DragonEggBedrockBreaking, KosmX. The Ukrainian and Chinese translations of the kept texts come from the original.  
This fork (port to 26.3, new config screen, fixes listed above): theRickestRic27.

## License

MIT, see `LICENSE`. The original copyright line (Copyright (c) 2020 Minenash) is kept, with the added line for this fork's modifications.

Spanish translations for all `es_*` locale codes added in 1.0.0 for this fork.

Third-party assets and code: none copied. The icon and its 16 x 16 source were drawn for this fork; the icon uses the vanilla font through the workspace icon script. No Minecraft assets are in the project.
