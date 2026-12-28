# Redy Crosshair

Redy Crosshair is a client-side Fabric mod that tints the active resource pack's crosshair when Minecraft has an entity the player can actually attack. Red (`#FF0000`) is the default.

## Features

- Preserves the active resource pack's crosshair shape and transparency. Corner brackets are drawn as an overlay without replacing the pack's crosshair.
- Uses Minecraft's own crosshair-picked entity, then rejects spectators, dead entities, and entities that skip attacks.
- Compare **Normal**, **Target**, and **Critical hit** with your pack's crosshair. Click the landscape button to cycle through Plains, Snow, Nether, Cave, and Live view. Live view shows the current world in game or the menu background at the title screen.
- Under **Target colors** or **Critical hit colors**, select **Crosshair** or **Brackets** to edit that part. Choose **Off**, a preset, or a color on the wheel. Click **Hex** to switch to RGB input. Changes save when you close settings.
- Critical hits use target colors by default. Pick a critical hit color to turn on separate colors. Switch them off to use target colors again without losing your choices.
- The entire mod can be disabled from its settings screen; disabled mode leaves the resource-pack crosshair and its blending untouched.
- Optional corner brackets (adapted from Crosshair Indicator) for the target and for crits, each in its own color, alongside or instead of the crosshair tint. Settings saved by older versions keep their look.
- Configuration is available from the compact crosshair-logo button at the top-right of **Options**, and from Redy Crosshair's gear button when Mod Menu is installed. It is saved to `config/redycrosshair.properties`.
- **Solid color** controls when the crosshair and brackets keep their colors instead of blending with the background. Choose **Never**, **On target** (the default), or **Always**.
- **True center** corrects small offsets from GUI scaling. It snaps the crosshair to whole screen pixels and is off by default. Use it instead of a separate centering mod, whose offset Minecraft can skip when Redy tints the crosshair.
- **Style** sets the normal tint, black outline, size, and opacity. Pick **Off** for the normal tint to use the pack's own colors. Adjust bracket size, gap, and opacity separately.
- **Targets** can highlight all attackable entities, players, players and hostile mobs, or mobs only. Exclude teammates, tamed pets, and armor stands independently. Shield colors take priority over critical hit colors while a target actively blocks, not just when holding a shield.
- **Combat** shows the cooldown as a bar, a ring, or corners that close as you recharge. Select **Minecraft** to follow your game setting, or **Hidden** to hide the center attack indicator. The hotbar indicator stays independent. A ready color can replace the ordinary target color at full charge.
- **Crit Coach** briefly explains the local timing of an attack on a living target. **Sprint release cue** appears when sprinting is the remaining obstacle to a crit. These cues do not confirm damage on the server. **Ranged charge** shows bow draw, crossbow loading, and trident charge while you use the item.
- **Setup** controls visibility, the toggle key, and preset sharing. Smart visibility dims the crosshair while exploring, restores it for weapons and targets, and hides it in inventories. To clear the toggle key, click it and press Escape. **Copy preset** and **Paste preset** share settings without changing the master switch, key, or preview background.
- No Fabric API, YACL, Cloth Config, or Mod Menu dependency. Only Fabric Loader is required; without Fabric API, Redy adds its own translations and sprites right above vanilla, so resource packs can still replace them.
- One universal release JAR contains the small compatible implementations and lets Fabric Loader select the right one.
- The selected compatibility implementation is marked as a hidden Mod Menu library child, so Redy Crosshair is the only normal mod-list entry.

## Supported Minecraft versions

The universal JAR covers:

- 1.21 through 1.21.11
- 26.1, 26.1.1, 26.1.2, 26.2, 26.3, and 26.4

The 26.4 implementation has an optimistic `>=26.4` range. For a future Minecraft version, test the current universal JAR first. If it still works, only add that game-version tag to the existing release. If it does not work, add or update an internal implementation and bump the Redy Crosshair release version.

## Build environment

On Windows, run:

```powershell
.\build.ps1
```

No system Java installation is required. The launcher downloads the pinned Eclipse Temurin 25 JDK into the ignored `.tools` directory, verifies its SHA-256 checksum, and runs the pinned Gradle wrapper. An internet connection is required on the first run. In VS Code, **Terminal > Run Build Task** runs the same command.

The default build compiles every supported Minecraft implementation, creates the universal JAR, and checks the root and nested Fabric metadata. The release file is:

```text
build/release/redy-crosshair-2.0.0.jar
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

The four Mod Menu clients check independent colors, the picker, focus, saved settings, and layout at 320x240, 427x240, and 640x360. They save screenshots in each run directory.

The 26.3 and 26.4 clients also check Options navigation and create isolated flat worlds in `build/smoke-run-26.3` and `build/smoke-run-26.4`. They verify target rejection, critical-hit conditions, colors, blending, and True center through HUD extraction. Entity selection uses controlled fixtures. The checks do not cover raycasting, server damage, or arbitrary third-party mods and resource packs.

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

The settings screen uses the [Perfect UI](https://github.com/artriy/Perfect-UI) design system. Space Grotesk and JetBrains Mono are distributed under the SIL Open Font License 1.1. The [font licenses](src/universal/resources/assets/redycrosshair/settings) ship with the JAR.

The optional indicator shape is adapted from [Crosshair Indicator](https://modrinth.com/mod/crosshair-indicator), which is published under CC0-1.0.

The optional critical-hit color was inspired by [Advanced Crosshair](https://modrinth.com/mod/adv-crosshair); Redy Crosshair independently follows Minecraft's vanilla critical-hit rules.
