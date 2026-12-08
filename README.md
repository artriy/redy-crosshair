# Redy Crosshair

Redy Crosshair is a client-side Fabric mod that tints the active resource pack's crosshair when Minecraft has an entity the player can actually attack. Red (`#FF0000`) is the default.

## Features

- Preserves the active resource pack's crosshair shape and transparency. Corner brackets are drawn as an overlay without replacing the pack's crosshair.
- Uses Minecraft's own crosshair-picked entity, then rejects spectators, dead entities, and entities that skip attacks.
- On Minecraft 26.1 and newer, the settings screen is one panel: three live previews (Normal, Target, Crit) drawn with the current vanilla or resource-pack crosshair and the real blend, then one labelled row per setting with every choice visible. Target and Crit each have a crosshair row and a brackets row, each with Off, eight presets and a custom color with a wheel and hex input, so the crosshair and brackets can be colored separately or turned off independently; picking anything in a Crit row turns crit colors on. Changes save when the screen closes, like vanilla options. Minecraft 1.21.x keeps the classic screen with an HSV wheel, hex and RGB input, and a live preview, editing one part at a time.
- Optional critical-hit colors follow vanilla's actual crit requirements. They are off by default, with a bright blue (`#0080FF`) crosshair preselected.
- The entire mod can be disabled from its settings screen; disabled mode leaves the resource-pack crosshair and its blending untouched.
- Optional corner brackets (adapted from Crosshair Indicator) for the target and for crits, each in its own color, alongside or instead of the crosshair tint. Settings saved by older versions keep their look.
- Configuration is available from the compact crosshair-logo button at the top-right of **Options**, and from Redy Crosshair's gear button when Mod Menu is installed. It is saved to `config/redycrosshair.properties`.
- Blending is disabled by default only while Redy is active, producing a solid selected color instead of vanilla's inverted-color blend. Both blending switches apply to the crosshair and brackets and can be changed independently.
- Optional **True center** (Minecraft 26.1 and newer, off by default) moves the crosshair from vanilla's rounded GUI position onto the exact middle of the window, snapped to whole screen pixels so the sprite stays sharp. Separate crosshair-centering mods no longer crash alongside Redy, but their offset is skipped while Redy colors the crosshair, so use True center instead of them.
- No Fabric API, YACL, Cloth Config, or Mod Menu dependency. Only Fabric Loader is required; without Fabric API, Redy adds its own translations and sprites right above vanilla, so resource packs can still replace them.
- One universal release JAR contains the small compatible implementations and lets Fabric Loader select the right one.
- The selected compatibility implementation is marked as a hidden Mod Menu library child, so Redy Crosshair is the only normal mod-list entry.

## Supported Minecraft versions

The universal JAR covers:

- 1.21 through 1.21.11
- 26.1, 26.1.1, 26.1.2, 26.2, 26.3, and 26.4

Release 1.0.4 adds a separate 26.4 implementation for Minecraft's `GuiPipeline` rendering API while retaining the earlier renderers. The 26.4 implementation has an optimistic `>=26.4` range. For a future Minecraft version, test the current universal JAR first. If it still works, only add that game-version tag to the existing release. If it does not work, add or update an internal implementation and bump the Redy Crosshair release version.

## Build environment

On Windows, run:

```powershell
.\build.ps1
```

No system Java installation is required. The launcher downloads the pinned Eclipse Temurin 25 JDK into the ignored `.tools` directory, verifies its SHA-256 checksum, and runs the pinned Gradle wrapper. An internet connection is required on the first run. In VS Code, **Terminal > Run Build Task** runs the same command.

The default build compiles every supported Minecraft implementation, creates the universal JAR, and checks the root and nested Fabric metadata. The release file is:

```text
build/release/redy-crosshair-1.0.4.jar
```

The version-specific subprojects are internal nested modules, not separate downloads.

Tracked smoke clients launch the oldest compatibility boundary, the last pre-RenderPearl version, and the newest boundary. They verify nested-module selection, mixin application, configuration recovery and persistence, Mod Menu integration, and settings preview rendering, then close automatically:

```powershell
.\build.ps1 -p smoke :mc1_21_1:runClient
.\build.ps1 -p smoke :mc26_2:runClient
.\build.ps1 -p smoke :mc26_3:runClient
.\build.ps1 -p smoke :mc26_3_bare:runClient
.\build.ps1 -p smoke :mc26_2_compat:runClient
.\build.ps1 -p smoke :mc26_4:runClient
.\build.ps1 -p smoke :mc26_4_bare:runClient
```

The `mc26_3_bare` and `mc26_4_bare` smokes run with Fabric Loader alone, fail unless Redy's translations and GUI sprites load, and save Options-screen screenshots in their run directories. `mc26_2_compat` runs with Fabric Loader and [Centered Crosshair](https://modrinth.com/mod/centered-crosshair), which hooks the same crosshair draw call, enters a world, and draws the crosshair on a target; a Mixin conflict crashes it at startup.

The 26.3 and 26.4 smokes create isolated flat worlds in `build/smoke-run-26.3` and `build/smoke-run-26.4`. They verify target rejection, critical-hit conditions, per-part crosshair and bracket colors, blending, and True center through actual HUD extraction. They also verify the color picker, Options navigation, and layout at 320x240, 427x240, and 640x360, and save preview and gameplay screenshots in each run directory. The full smokes check that settings files from older versions keep their look. Entity selection uses controlled fixtures; raycasting, server damage, and arbitrary third-party mod/resource-pack combinations are not covered.

## Updating for a Minecraft release

First test the current universal JAR on the new Minecraft version. The latest implementation has an optimistic dependency range, so a compatible Minecraft update needs no source or build change.

If Minecraft changed an API used by the mod, run:

```powershell
.\update-minecraft.ps1 -MinecraftVersion 26.5
```

The update command:

- Clones the latest version project and adds it to `settings.gradle`.
- Narrows the previous open-ended Minecraft dependency range to avoid overlapping implementations.
- Gives the new implementation an open-ended range such as `>=26.4`.
- Increments both the public mod patch version and the internal implementation patch version.
- Builds and verifies the complete universal release.

Use `-MinecraftDependency`, `-ModMenuVersion`, `-JavaVersion`, `-LoaderVersion`, `-LoomVersion`, or `-ModVersion` when the new release requires different values. A custom Minecraft dependency must be the new exact version or a range beginning at that version, such as `>=26.4 <26.5`; unsafe and unsupported expressions are rejected. Use `-WhatIf` to preview every calculated version and dependency without changing files.

If compilation reports a changed Minecraft API, copy only the affected latest source variant to a new version-specific directory. For example, copy `src/modern264/java` to `src/modern265/java`, then replace `src/modern264/java` in the new project's `client_source_dirs`. Keep unchanged code in the shared source directories.

## License

MIT

The optional indicator shape is adapted from [Crosshair Indicator](https://modrinth.com/mod/crosshair-indicator), which is published under CC0-1.0.

The optional critical-hit color was inspired by [Advanced Crosshair](https://modrinth.com/mod/adv-crosshair); Redy Crosshair independently follows Minecraft's vanilla critical-hit rules.
