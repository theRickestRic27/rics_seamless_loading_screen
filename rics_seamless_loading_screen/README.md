<img src="src/main/resources/assets/rics_seamless_loading_screen/icon.png" width="128">

# Ric's Seamless Loading Screen

> **Fork.** This is a fork of **Seamless Loading Screen** by **Minenash**, updated to Minecraft 26.3. Original: https://modrinth.com/mod/seamless-loading-screen · Source: https://github.com/Minenash/Seamless-Loading-Screen · Original license: MIT. Based on original version 2.2.1. All original credit goes to Minenash. This fork is not affiliated with or endorsed by the original author.

> **Vibe coded.** This mod was written with AI coding assistants under the direction of theRickestRic27. It is tested as described in the test notes of this README and comes with no warranty (MIT License). Read the code before you trust it.

When you leave a world or a server, the mod takes a screenshot of what you were looking at. The next time you join that world or server, the screenshot is shown behind the loading screens, and once the world is ready it fades out over the real world. Version 0.1.1 (alpha), mod id `rics_seamless_loading_screen`, client only.

Install: put `rics-seamless-loading-screen-0.1.1-fabric-26.3.jar` (from `releases/` in the workspace) into the `mods` folder of a Fabric client for Minecraft 26.3 with Fabric Loader 0.20.1 or newer, Fabric API and Java 25. Mod Menu is optional (it opens the config screen). Servers do not need the mod. The source is `releases/sources/rics-seamless-loading-screen-0.1.1-source.zip`.

## How to use

This section describes version 0.1.1. The mod adds no items, blocks or recipes and has no commands.

### Leaving a world takes the screenshot

Leave a singleplayer world or a server the normal way: **Save and Quit to Title** or **Disconnect** in the pause menu. Closing the game window while you are in a world, and being kicked by a server, also take the screenshot. The camera switches to first person and the world is drawn once more at the capture resolution (4000 x 1600 by default) without the menus or the HUD. Leaving is delayed by about one or two tenths of a second while the image is copied; it is written to disk in the background. Closing the window waits until the file is written (about half a second).

The files are PNGs in the game folder:

`screenshots/worlds/singleplayer/<world folder>.png`  
`screenshots/worlds/servers/<address>_<port>.png`  
`screenshots/worlds/realms/<realm name>.png`

You can replace a file with your own picture. To keep your picture, set that server to **Custom / Freeze** (see below).

### Joining shows the screenshot

When you join the same world or server again, the screenshot fills the screen from the start of the connection, through the loading screens, until the world is ready. While it is shown, the loading screen's own chunk map, the "Loading terrain" text and the progress bar are not drawn (the vanilla loading screen is unchanged when there is no screenshot).

![The screenshot of the world shown while the world loads](docs/images/loading-screen.png)

When the world is ready, the screenshot stays over the world for 4 seconds with no text on it, then fades out over 1 second. While it is shown, the camera does not turn with the mouse (the option "Lock camera while fading"). Opening any screen (inventory, chat, pause menu) ends the fade at once.

### Per-server mode

In the server list, select a server and press **Edit**. The button **Seamless Screen** cycles through:

**Enabled**: show the screenshot when joining, take a new one when leaving.  
**Custom / Freeze**: show the stored screenshot, never replace it (use it for a picture you put there yourself).  
**Disabled**: no screenshot at all for this server.

![The Seamless Screen button in the Edit Server Info screen](docs/images/edit-server.png)

Servers you never set use "Default for servers" from the config (Enabled). Addresses in "Blocked servers" are always disabled (by default `play.wynncraft.com`). Singleplayer worlds are always Enabled.

### Controls

There is one key binding, **Seamless Loading Screen config** (Options, Controls, Key Binds, Miscellaneous). It is not bound by default. Bind it to open the config screen anywhere.

### Config

Open the config from Mod Menu (the Configure button of Ric's Seamless Loading Screen) or with the key binding. Scroll with the mouse wheel to see all options. Save writes the file and applies it at once, Defaults fills in the default values (without saving), Cancel closes without saving.

![The config screen, top](docs/images/config-screen.png)
![The config screen, scrolled down](docs/images/config-screen-2.png)

The most useful options are the wait and fade durations, the blur and the tint. The full list is in the Config section below.

### Multiplayer notes

Only your client needs the mod. Servers do not see it. The screenshot is taken from your own view, so it never shows other players' screens.

## Config

File: `config/rics_seamless_loading_screen.json` in the game folder (written at the first start). Every value can also be set in the config screen. Numbers are clamped to the range given here; an unreadable value keeps the previous setting.

| Key | Default | What it does |
| --- | --- | --- |
| `time` | `80` | Ticks (20 = 1 second) the screenshot stays over the world before fading. 0 to 1200. |
| `fade` | `20` | Ticks the fade takes. 0 to 1200. |
| `disableCamera` | `true` | The mouse does not turn the camera while the screenshot is over the world. |
| `playSoundEffect` | `false` | Play a sound when the fade starts. |
| `soundEffect` | `minecraft:ui.toast.out` | Sound id. An unknown id plays `minecraft:ui.toast.out`. |
| `soundVolume` | `1.0` | 0 to 10 (the config screen shows percent). |
| `soundPitch` | `1.0` | 0 to 10 (the config screen shows percent). |
| `enableScreenshotBlur` | `false` | Blur the screenshot (vanilla menu blur). |
| `screenshotBlurStrength` | `5` | Blur radius, 1 to 10. |
| `tintColor` | `#212121` | Color laid over the screenshot (`#rrggbb`). |
| `tintStrength` | `30` | Strength of the tint in percent, 0 to 100. |
| `resolution` | `NORMAL` | Capture size: `NATIVE` (window size), `NORMAL` (4000 x 1600, up to 21:9), `R4K` (4000 x 2160), `R8K` (7900 x 4320). |
| `archiveScreenshots` | `false` | Also copy each screenshot to `screenshots/worlds/archive/<name>_<date>_<time>.png`. |
| `updateWorldIcon` | `false` | Leaving a singleplayer world also replaces its icon in the world list (a 64 x 64 center crop). |
| `saveScreenshotsByUsername` | `false` | Use `screenshots/<account name>/worlds/` (or `screenshots/offline/worlds/` for offline accounts), for shared game folders. |
| `defaultServerMode` | `ENABLED` | Mode of servers without their own setting: `ENABLED`, `FREEZE` or `DISABLED`. |
| `blacklistedAddresses` | `["play.wynncraft.com"]` | A server whose address contains one of these texts is always disabled. In the config screen: a comma list. |

The per-server mode is stored in `servers.dat` under the key `screenshotDisplayMode`, the same key the original mod used.

## Data from the original mod

Screenshots taken by the original Seamless Loading Screen keep working: the folder layout is the same, and a file in the original's doubled path (`screenshots/worlds/screenshots/worlds/...`) is read when the clean path has no file. New screenshots are always written to the clean path. Per-server modes set with the original stay in `servers.dat` and are used. The original's config file (`config/seamless_loading_screen.json`) is not migrated; set the options again in the new screen. Note that the original wrote `ENABLED` for every server it saved, so those servers keep Enabled even if you change "Default for servers". Do not install the original and this fork together.

## Changes from the original

Ported from Minecraft 1.21.2 (Yarn names) to 26.3 (Mojang names, the new extract and render split of the GUI and the game renderer).  
New config screen in the workspace style, without YACL. Blur strength is 1 to 10 (the vanilla blur limit; the original allowed up to 16), tint strength is a percent.  
The key binding is unbound by default.  
No "Loading terrain" screen content (chunk map, text, progress bar) and no "Generating Chunks" text over the screenshot (the original showed them).  
Fixed: the doubled screenshot path, "Default for servers" had no effect, a singleplayer world after a disabled server stayed disabled, the fade counted frames instead of ticks, and the wait time was not honored.  
The capture hooks `Minecraft.disconnectFromWorld` instead of the pause-menu button, so other mods' disconnect buttons are covered too.  
Leaving a world waits only for the GPU copy; the PNG is written in the background (the original wrote it on the game thread).  
The loaded screenshot is scaled down once to the window height, so drawing it is a plain copy.  
Dropped: the NeoForge build and the Bedrockify compatibility code.

## Test notes

Tested on 2026-12-10 with a scripted hidden client (Fabric API, Mod Menu 21.0.3, this mod and a test agent) and a plain Fabric 26.3 dedicated server without the mod, both in `test-env/`.

Singleplayer (flat world): leave with Save and Quit saved `screenshots/worlds/singleplayer/flat.png` (4000 x 1600). Rejoin showed it behind the loading screen, then over the world for 80 ticks and the fade. In 0.1.1 the chunk map, "Loading terrain" text, progress bar and "Generating Chunks" text were removed; four frames taken while the loading screen was open (checked with the screen class) show only the screenshot. Closing the window inside the world saved the screenshot and then quit. Blur on: blurred loading screen and fade, no errors. Archive copy and world icon were written.  
Multiplayer: Disconnect saved `servers/localhost_25597.png`, rejoin showed it, a kick from the server console saved it and then showed the disconnect screen with the kick reason. The Seamless Screen button cycles Enabled, Custom / Freeze, Disabled; the choice is kept in `servers.dat` (re-read after Done). Disabled: no background and no new file. Freeze: background shown, file not replaced.  
Config screen opened through the Mod Menu API (`hasConfigScreen` true) and through the agent, scrolled to the end, Cancel returned to the title screen. Key binding registered and unbound.

Performance. The mod has no server code, so the world tick is unaffected: integrated server average 0.15 to 0.16 ms per tick (P99 0.25 to 0.39 ms) with the mod against 0.13 to 0.15 ms (P99 0.27 to 0.33 ms) without it, same world and schedule (difference within noise). Client frame rate 119 to 120 FPS (capped) in both runs. Idle cost per frame: a few field checks in the hooked methods, no allocation. Spikes, each once per join or leave: reading and scaling the screenshot at join takes 73 to 113 ms on the game thread while the joining screen is up; leaving is delayed 83 to 142 ms (two frames at 4000 x 1600 plus the GPU copy); writing the PNG takes 420 to 600 ms on an IO worker thread; closing the window waits about 570 ms for that write.

Not tested: Realms, LAN worlds, the 4K, 8K and Native resolutions, "One folder per account" with a real Microsoft account, the sound effect with sound on (the test client has sound off), Sodium or other rendering mods, a screenshot from the original mod in its doubled path, a visible (not hidden) window, and GUI scales other than the automatic one at 1280 x 720.

## Developer notes

Build: `.\gradlew.bat build` with `JAVA_HOME` pointing at a JDK 25 (Loom 1.19.7, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Gradle 9.8.2). Output: `build/libs/rics-seamless-loading-screen-0.1.1-fabric-26.3.jar`. Mod Menu is a compile-only dependency.

Sources in `src/main/java/dev/rics/seamless_loading_screen/`:

`SeamlessLoadingScreen` client entrypoint: config load, key binding, HUD layer for the fade, client tick.  
`SeamlessConfig` Gson config with clamping.  
`SeamlessConfigScreen` scrolling config screen; `SeamlessModMenu` Mod Menu entry.  
`ScreenshotLoader` file paths, loading the texture, background replacement, fade overlay and state.  
`LeaveCapture` delays a leave call, renders and copies the frame, saves the PNG, archive copy and world icon, then runs the leave call.  
`DisplayMode`, `ServerDataExtension` per-server mode.  
`mixin/` hooks: `MinecraftMixin` (world load, disconnect, window close), `ClientCommonPacketListenerImplMixin` (kick), `GameRendererMixin` (capture after the world is drawn), `ConnectScreenMixin` (server join), `ScreenMixin` (panorama, blur and menu darkening), `LevelLoadingScreenMixin` (fade start, hides the chunk map, text and progress bar while the screenshot is the background), `GuiMixin` (screen changes), `MouseHandlerMixin` (camera lock), `OptionsMixin` (blur radius), `ServerDataMixin` (servers.dat key), `ManageServerScreenMixin` (Edit Server button).

The icon is built with the workspace script `scripts/make-icon.ps1` from `docs/icon/framed-photo-16.png` (drawn for this fork), with `-ItemFraction 0.75` (item x24, a margin around the frame).

Test environment (`../test-env/`, not in the jar): `setup.ps1` prepares the client and server (libraries, assets and JDK are shared read-only with the Litematica Cannon test env), `start-client.ps1`, `start-server.ps1`, `agent.ps1` and `send.ps1` drive them.

## Credits

Original mod: **Seamless Loading Screen** by **Minenash** (author listed in the original `fabric.mod.json`), https://modrinth.com/mod/seamless-loading-screen, source https://github.com/Minenash/Seamless-Loading-Screen, MIT License, version 2.2.1 used as the base.  
Contributors to the original repository (from its git history): Dragon-Seeker, Calum, Jakob, Riflusso, vortixo, Jacob Birkett, Samekichi, Blodhgarm, xeli, CM360, DragonEggBedrockBreaking, KosmX. The Ukrainian and Chinese translations of the kept texts come from the original.  
This fork (port to 26.3, new config screen, fixes listed above): theRickestRic27.

## License

MIT, see `LICENSE`. The original copyright line (Copyright (c) 2020 Minenash) is kept, with the added line for this fork's modifications.

Third-party assets and code: none copied. The icon and its 16 x 16 source were drawn for this fork; the icon uses the vanilla font through the workspace icon script. No Minecraft assets are in the project.
