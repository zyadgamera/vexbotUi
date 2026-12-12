# VexBot Control Center

A client-side Fabric interface for managing VexBot from inside Minecraft. Instead of remembering every command, use pages for bots, teams, actions, SMP profiles, kits, locations, arenas, and settings.

> **Current development branch:** `control-center-2`  
> **Minecraft target:** 1.21.11  
> **Java:** 21  
> **Loader:** Fabric  
> **Latest recorded update:** December 11, 2026  
> **Testing status:** GitHub Actions compilation has succeeded. The latest build has not been verified in a live Minecraft session.

## Contents

- [What the mod does](#what-the-mod-does)
- [Requirements and compatibility](#requirements-and-compatibility)
- [Pages and features](#pages-and-features)
- [Appearance and window controls](#appearance-and-window-controls)
- [How commands are sent](#how-commands-are-sent)
- [Setup and controls](#setup-and-controls)
- [Full update log](#full-update-log)
- [Known limitations and testing status](#known-limitations-and-testing-status)
- [Builds and source](#builds-and-source)

## What the mod does

VexBot Control Center is a Minecraft client mod that provides a graphical interface for VexBot. It organizes supported VexBot commands and related configuration into a single in-game window.

The mod is an interface and command client. It does **not** replace VexBot, bundle the server-side VexBot system, or independently grant permissions. The server must have VexBot and expose the commands/features you want to use. Server permissions still apply.

The goal is to make common VexBot tasks easier to find, configure, repeat, and bind to keys.

## Requirements and compatibility

- Minecraft **1.21.11**
- **Fabric**
- **Java 21**
- A server that has VexBot installed and makes its commands available to your account
- Operator/command permissions where the requested VexBot command requires them

This repository targets the versions above. Other Minecraft versions, loaders, and server configurations are not confirmed compatible.

## Pages and features

The exact information shown depends on what VexBot and the current server report.

### Home

A customizable dashboard for frequently used information and actions.

- Home tiles and panel visibility controls
- Quick-action buttons
- Notes
- Bot and team summaries where data is available
- Shortcuts to other pages
- Saved layout choices

### Bots

A place to view and manage bots using the commands supported by VexBot.

- Bot selection and bot-targeted actions
- Bulk actions where supported
- Bot profiles with import/export support
- Per-bot behaviour controls where the server command set supports them

VexBot does not report every possible bot property. The interface cannot display information the server never sends.

### Control

The Control page provides a focused way to send actions to one bot or a team.

- Choose an individual bot or a team as the target
- Browse available actions and use the action list
- Enter a supported action manually
- Favourite frequently used actions
- Bind actions to keys
- Add useful actions to Home
- Use the all-bot/team behaviour controls where available

An action only works if it is supported by the VexBot command system and permitted by the server.

### Teams

Team setup and management tools.

- Create and delete teams
- Add or remove members
- Spawn and follow team members where supported
- Hide and configure behaviour
- Leader and action controls
- Team-wide behaviour toggles
- Team fight setup

Some team features are experimental. The server may report only team member counts rather than every member's live state.

### SMP profiles

Profiles for:

- Strength
- Bliss
- Money
- Unstable
- Infuse
- My SMP

The roster tools support manual corrections, verification status, disabling entries, custom SMP profiles, and import/export. Restoring built-in data is designed to preserve user corrections.

**Account verification is not SMP-membership verification.** A Mojang account check can establish that a username exists; it cannot prove that the player belongs to a particular SMP. Unconfirmed names are kept separate from confirmed entries. My SMP can show players online on the current server when that information is available.

### Arena and Places

Tools for choosing and saving locations and preparing arena-related setups.

- Saved places and coordinates
- Save the location you're looking at, including a screenshot
- Biome and structure searches using Minecraft's `/locate`
- Cave scanning in loaded Overworld chunks
- Arena location selection
- Fight setup with player/team selection
- Difficulty and play-style choices
- Optional kit selection and automatic setup where supported

Location searches and scanning depend on Minecraft's world data, loaded chunks, and server permissions.

### Equipment and Kit Studio

Kit-related tools for inspecting and preparing equipment.

- Detect server kit names through command suggestions/tab completion
- Search and select available server kits
- Build and edit local kit configurations
- Armour-stand preview
- Enchantments and armour trims
- Swap equipment and save changes where the server supports the relevant command
- Potion and item choices in the kit builder

A kit appearing in a list does not guarantee that the server will allow it to be applied or edited.

### Keybinds

Create keyboard shortcuts for supported actions.

- Choose a key
- Choose an action and target
- Choose a mode: Press, Toggle, or Hold
- Review key conflicts, including vanilla bindings
- Organize bindings into profiles
- Bind actions configured through the Control page

### Command Reference

A reference for available commands and their parameters. The command list is based on the commands known to the mod; server-side availability and permissions can differ.

### Settings

Settings are split between the mod's own interface and controls related to VexBot.

- Menu-opening key
- Server restrictions for opening the menu
- Optional restriction for action keybinds
- Blocked-key notifications
- Appearance and layout options
- Saved interface preferences

## Appearance and window controls

The interface has been updated with a dark grey/black default theme and an optional accent colour.

Available interface work includes:

- Draggable and resizable floating window
- Minimize, maximize, and close controls
- Minimized HUD pill
- Scrollable pages
- Automatic GUI fitting for smaller screens
- Adjustable UI scale
- Window and panel opacity controls
- Panel spacing, sidebar width, and corner radius settings
- Remembered window geometry and selected tab
- Reorderable and hideable sidebar tabs
- Optional pixel-art sidebar icons
- Orange VEX BOT branding in the interface
- Animated transitions that can be toggled
- Customizable page layout strips for notes, colours, sizes, and buttons

Changing UI scale is intended to preserve the physical window size and its saved geometry.

## How commands are sent

The general flow is:

1. You choose a page, action, bot, or team in the client interface.
2. The mod prepares the corresponding VexBot command or request.
3. The command is sent through the Minecraft client.
4. The server processes it according to its installed VexBot version and your permissions.
5. The interface displays a result only when the server provides information that the mod can read.

This means the mod cannot force a server to support a command, reveal hidden bot data, bypass permissions, or guarantee that a requested action succeeds.

## Setup and controls

1. Use a Fabric installation of Minecraft 1.21.11 with Java 21.
2. Install the VexBot Control Center JAR in the client's mods folder.
3. Join a server where VexBot commands are available to you.
4. Press **J** to open the Control Center, unless you changed the menu key.
5. Use the mod settings screen to change the menu key or configure server restrictions.

To open the mod settings screen, use:

```text
/vexcontrol settings
```

If the menu does not open, check the key binding, server restriction settings, Fabric/Minecraft versions, and whether the server exposes the VexBot command.

## Full update log

This log summarizes the changes recorded on the `control-center-2` branch. Commit links open the exact GitHub changes.

### December 11, 2026

- **[69f3345f](https://github.com/zyadgamera/vexbotUi/commit/69f3345fe52b81a21f923e332835d68d0fa69d16) — Control page and mod settings.** Added bot/team-targeted control actions, bindable actions, a dedicated settings screen, configurable menu key, server IP allow-list, optional keybind gating, and blocked-key notifications.
- **[9fb4ef86](https://github.com/zyadgamera/vexbotUi/commit/9fb4ef86) — Per-page layout strip and team toggles.** Added page-level note, colour, size, and button layout controls, plus all-bot behaviour toggles in Teams.
- **[f1ce61c4](https://github.com/zyadgamera/vexbotUi/commit/f1ce61c4) — Sidebar icons and Kit Studio preview.** Added optional pixel-art sidebar icons and improved the Kit Builder preview with armour trims.
- **[57e20e41](https://github.com/zyadgamera/vexbotUi/commit/57e20e41) — Keybinds redesign.** Split key/mode configuration from action/target selection, clarified available modes, and improved the action list.
- **[a0cdacef](https://github.com/zyadgamera/vexbotUi/commit/a0cdacef) — Preview and layout fixes.** Fixed armour-stand full-bright rendering, yaw rotation and scale-aware sizing; improved window sizing and the Presets page.

### December 10, 2026

- **[efd8534c](https://github.com/zyadgamera/vexbotUi/commit/efd8534c) — Preserve window size.** Changing UI scale no longer changes the physical window size.
- **[7ab47d31](https://github.com/zyadgamera/vexbotUi/commit/7ab47d31) — UI scale fitting.** Fixed scale fitting and preserved window geometry.
- **[b99d7c38](https://github.com/zyadgamera/vexbotUi/commit/b99d7c38) — Arena fights and Home customization.** Added team-fight setup with player pickers and automatic kits, a Teams leader/actions panel, safer End-island and Rescue Me options, customizable Home tiles, notes, and one-click presets.
- **[80097ec6](https://github.com/zyadgamera/vexbotUi/commit/80097ec6) — Duplicate-field fix.** Fixed duplicate fields.
- **[c92343f2](https://github.com/zyadgamera/vexbotUi/commit/c92343f2) — Command and equipment improvements.** Improved Command Reference run fields, server-kit selection, name-check retry, PvP enchantment toggles, armour-set choices, and title clipping.
- **[b2f8d476](https://github.com/zyadgamera/vexbotUi/commit/b2f8d476) — Kit preview rendering.** Changed the Kit Studio armour-stand preview to use the GUI entity rendering context.
- **[b9cbfcf2](https://github.com/zyadgamera/vexbotUi/commit/b9cbfcf2) — Kit Studio editing.** Added server-kit editing tools, armour-stand preview, enchantments, trims, equipment swapping, and saving through the server's update-kit command where supported.
- **[2f99a982](https://github.com/zyadgamera/vexbotUi/commit/2f99a982) — Interaction and display fixes.** Fixed buttons inside list rows, added an internal UI scale slider, hardened location screenshots, cleaned up the dragon bar, and clarified team labels.
- **[99e6b0f8](https://github.com/zyadgamera/vexbotUi/commit/99e6b0f8) — Version 2.2 documentation.** Updated the README for the 2.2 feature set.
- **[f77e9eaf](https://github.com/zyadgamera/vexbotUi/commit/f77e9eaf) — Arena, Places, and sidebar layout.** Combined Arena and Places, added a structure finder and wander toggles, and added sidebar layout editing.
- **[4b1c01c1](https://github.com/zyadgamera/vexbotUi/commit/4b1c01c1) — Server kits and SMP cleanup.** Added server-kit scanning and name verification, VexBot-only menu gating, equipment improvements, potion icons, enchantment choices, and SMP data cleanup.

### December 9, 2026

- **[a14e430b](https://github.com/zyadgamera/vexbotUi/commit/a14e430b) — Theme and Locations.** Added a dark grey theme with optional accent colour, named sidebar entries, Locations screenshots, biome finder, and online players for My SMP.
- **[7e67e059](https://github.com/zyadgamera/vexbotUi/commit/7e67e059) — Quick actions and roster tools.** Added any-command quick actions and keybinds, a Quick Action button, icon keywords, SMP roster import, and removed the Home SMP card.
- **[0ef75f23](https://github.com/zyadgamera/vexbotUi/commit/0ef75f23) — Bots page.** Added per-bot behaviour editing, bulk actions, and bot profiles with import/export.
- **[57986399](https://github.com/zyadgamera/vexbotUi/commit/57986399) — HomePage fix.** Fixed a variable-name conflict.
- **[cbc642bb](https://github.com/zyadgamera/vexbotUi/commit/cbc642bb) — Settings and Home panels.** Added categorized settings, themes with live preview, team-mine server usage, and Home panel visibility.
- **[abf5ab9b](https://github.com/zyadgamera/vexbotUi/commit/abf5ab9b) — Release workflow.** Configured CI to create the v2.1.0 release once.
- **[3437f687](https://github.com/zyadgamera/vexbotUi/commit/3437f687) — Tag releases.** Added GitHub release publishing for version tags.
- **[79e14d09](https://github.com/zyadgamera/vexbotUi/commit/79e14d09) — Version 2.1 notes.** Updated release documentation.
- **[b6638ba2](https://github.com/zyadgamera/vexbotUi/commit/b6638ba2) — Teams layout fix.** Fixed overlapping fields and labels.
- **[daddad91](https://github.com/zyadgamera/vexbotUi/commit/daddad91) — Quick Actions, Activity, and Teams.** Added customizable Quick Actions, a session Activity log, and the Teams page.
- **[4b9b43b4](https://github.com/zyadgamera/vexbotUi/commit/4b9b43b4) — SMP data controls.** Added sourced-only default roster entries, manual verification and disabling, custom SMPs, import/export, and preservation of user edits during restore.
- **[55adbe57](https://github.com/zyadgamera/vexbotUi/commit/55adbe57) — Version 2.1 interface foundation.** Added scrollable pages, automatic GUI fitting, logo, opacity/layout/scale settings, and Home/SMP layout fixes.

### December 7–8, 2026

- **[d338b9ec](https://github.com/zyadgamera/vexbotUi/commit/d338b9ec) — CI prerelease.** Published the CI-built JAR as a prerelease and updated the README.
- **[1f20288b](https://github.com/zyadgamera/vexbotUi/commit/1f20288b) — Kit detector fix.** Fixed the KitDetector source type.
- **[87bc3d69](https://github.com/zyadgamera/vexbotUi/commit/87bc3d69) — Server kit detection and Bots page.** Added server-kit detection, the Bots page, and Home actions through the UI command path.
- **[b3da00eb](https://github.com/zyadgamera/vexbotUi/commit/b3da00eb) — Build fixes.** Fixed compilation errors involving a record component name and empty roster handling.
- **[205c9b6e](https://github.com/zyadgamera/vexbotUi/commit/205c9b6e) — SMP profiles and Arena foundation.** Added SMP profiles, Arena tools, End locations, coordinate selection, cave finder, battle setup, Dragon Guard, and Control Center settings.
- **[1d75fd0d](https://github.com/zyadgamera/vexbotUi/commit/1d75fd0d) — Floating window foundation.** Added a resizable floating window, tween animation engine, faster rounded drawing, toasts, and minimized HUD pill.
- **[790e6c44](https://github.com/zyadgamera/vexbotUi/commit/790e6c44) — Source organization.** Moved the Control source into its project folder and built from that folder.
- **[f1ec87e5](https://github.com/zyadgamera/vexbotUi/commit/f1ec87e5) — Build workflow replacement.** Replaced the GitHub Actions build workflow.
- **[ce20b992](https://github.com/zyadgamera/vexbotUi/commit/ce20b992), [e578fe21](https://github.com/zyadgamera/vexbotUi/commit/e578fe21), [df759dd3](https://github.com/zyadgamera/vexbotUi/commit/df759dd3), [d215b42e](https://github.com/zyadgamera/vexbotUi/commit/d215b42e) — Source packages.** Added and published fixed source packages.
- **[61f29455](https://github.com/zyadgamera/vexbotUi/commit/61f29455) — Minecraft 1.21.11 compatibility fix.** Fixed the NativeImage package reference.
- **[3d434be9](https://github.com/zyadgamera/vexbotUi/commit/3d434be9) and [766c4079](https://github.com/zyadgamera/vexbotUi/commit/766c4079) — Initial uploads.** Uploaded project files.
- **[49b00e9d](https://github.com/zyadgamera/vexbotUi/commit/49b00e9d) — Workflow update.** Updated the build workflow.
- **[b9f7f966](https://github.com/zyadgamera/vexbotUi/commit/b9f7f966) — Initial CI workflow.** Created the GitHub Actions build workflow.
- **[b0e86fb5](https://github.com/zyadgamera/vexbotUi/commit/b0e86fb5) — Initial project files.** Added the initial project files.

## Known limitations and testing status

Please distinguish between a feature being present in source code and a feature being tested successfully in Minecraft.

- The latest recorded GitHub Actions build completed successfully, which verifies compilation for that workflow. It does **not** prove every screen, button, command, animation, or server interaction works in-game.
- The latest branch has not been confirmed through a complete live-game test.
- The mod cannot prevent the Ender Dragon from spawning. Dragon Guard can react to a dragon it detects in the End, subject to server permissions; it is not a server-side spawn-prevention system.
- Cave scanning is limited to loaded client-side Overworld chunks and provides estimates.
- Team battle and some team-order functionality are experimental.
- VexBot does not report every bot property, so some status fields cannot be displayed.
- Server-kit names may be discovered from tab completion, but kit use/editing depends on server support and permissions.
- SMP roster data may be incomplete. A verified Minecraft account does not prove SMP membership.
- Money SMP support is combat-oriented; this mod does not provide economy features.
- Activity history is session-only.
- The client cannot bypass server permissions or make unsupported VexBot commands work.

## Builds and source

- **Latest development branch:** [control-center-2](https://github.com/zyadgamera/vexbotUi/tree/control-center-2)
- **Latest commit:** [69f3345f](https://github.com/zyadgamera/vexbotUi/commit/69f3345fe52b81a21f923e332835d68d0fa69d16)
- **Commit history:** [all commits on control-center-2](https://github.com/zyadgamera/vexbotUi/commits/control-center-2/)
- **GitHub Actions:** [workflow runs for control-center-2](https://github.com/zyadgamera/vexbotUi/actions?query=branch%3Acontrol-center-2)
- **Latest checked build:** [run 48703368608](https://github.com/zyadgamera/vexbotUi/actions/runs/48703368608)

Download the JAR from the **Artifacts** section of a successful Actions run. The repository's tagged Releases may not contain the newest development build.

---

*Documentation reflects the `control-center-2` branch as of commit `69f3345fe52b81a21f923e332835d68d0fa69d16`. Features and limitations can change as development continues.*


## Added after 2.2 (latest build)

- **Control tab**: pick bots or a whole team, pick an action (the server's own suggestions for `/vexbot control <bot> ` plus your starred ones), press Send, bind it to a key, or add it to Home. Team control reads the team's members from the server first.
- **Team fight (Arena tab)**: three steps (teams and members, kits and rules, place and start). Start runs a timed sequence and finishes with explicit `/vexbot attack` orders so both sides really fight.
- **Mod settings** (`/vexcontrol settings`, or Settings > Make it yours): rebind the menu key and limit it (and optionally every keybind) to servers whose IP you type.
- **Formation shapes** are read from the server (`Shapes >` buttons in Teams and Team fight) and can be typed by hand.
- **Sidebar icons**: one unified outline pixel-art set, neutral when idle and gold-accented when selected.
- **Infuse SMP** now lists the 22 Season 1 IGNs supplied by the project owner, all marked *Unconfirmed* (membership is not verified). The Mojang account check only shows the account exists.
- Nothing in this update has been run in-game; it is compile-checked by CI only.

### Weapons tab
- **Orbital+**: browse `/orbital` with the server's own tab-completion, star weapons, run them as you or as another player, bind to a key, add to Home.
- **Null rod / Storm rod / Spawner rod**: fishing rods tagged with custom data and given with `/give`. Break (or cast) triggers: spawn bots into your team and send them at a target team, a yellow storm beam that chases a player (damage per second, TNT or carve trail), or spawn N bots with a kit you pick. All settings are editable. Needs command permission. Not yet tested in game: the exact null-spawn command is whatever you type or pick from the server's list.

The Orbital+ tab reads `/orbital` from the server, so it only lists what the server's Orbital / Orbital Strike mods register. A "Datapack rods" switch gives the Orbital Strike Cannon datapack rods through `function ...` (run as the player you pick). Weapon lists appear only when those mods or the datapack are on the server; the custom rods always work.

Sidebar icons are now 16x16 Minecraft-style coloured sprites with black outlines.

### Updated for VexBot 3.3.0
- **Null** tab: `vexbot null portalspawn` (cluster/square/tntminecart through portals), the null team, portal breaking, chances, Totem of Null, null rods and grief, all with real 3.3.0 syntax.
- **Tactics** tab: team march (ghast/boat/horse), surround, bodyguard, wander, targets, attack, view inventory, event triggers (`vexbot when`), FFA.
- **Team fight** now takes real players (no bots needed), gives kits to both sides, supports no-friendly-fire and per-team abilities.
- Removed: Weapons tab, duplicate Gear tab, Extensions and Recording tabs (merged into More). Fixed wrong commands (`alliance`, `randomgear`, `namepool`).
