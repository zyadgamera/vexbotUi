# VexBot Control v2 (Fabric, MC 1.21.11, Java 21)

Press **J** in-game. Client-side mod that drives VexBot 3.2.34 through its `/vexbot` commands
(VexBot is not a dependency and is never modified).

## STATUS
**Never compiled or run** (no JDK/Fabric access where it was written). Build it with GitHub Actions
(see `.github/workflows/build.yml`); the run summary prints compile errors in a copyable box.
Version-sensitive Minecraft calls are isolated in `compat/Mc.java` and `compat/Heads.java`.
Check `gradle.properties` versions at https://fabricmc.net/develop (Minecraft 1.21.11).

## What is in v2
- Rounded purple UI, hover animations, click sounds, full-screen layout, vanilla item icons.
- Home dashboard (overview, quick actions, teams, bot list with skin heads, keybinds, SMP, activity).
- Every page = searchable list on the left + run/configure panel on the right.
- Header search finds any action or setting.
- Keybinds: any action + target + key + mode (Press/Toggle/Hold), conflicts incl. vanilla, profiles.
- Kit Editor: 41 slots, ~70 items, enchant +/- plus "Max all" and "PvP set", save/load kits,
  "Give to bot" (vanilla `/item replace`), "Save as VexBot kit" (builds it in YOUR inventory, then `/vexbot createkit`).
- SMP Arena: 5 SMPs, members with skin heads and skill ratings, 10 locations, Easy/Normal/Hard/Max,
  optional kit + play style, Start Fight. Rosters tab saves team assignments.

## How a fight works
1. Location: `/locate biome|structure ...` -> reads the coordinates from chat -> `/spreadplayers x z 0 2 false @s`.
2. `/vexbot spawn <member> ~5 ~ ~` (bot named after the member so VexBot loads their skin).
3. `/vexbot difficulty player <bot> preset <easy|medium|hard|expert|perfect>` (+ playstyle, givekit).
4. `/vexbot attack <you> <bot>`.
Difficulty rule: Normal = the member's rating (Beginner..Legend -> easy..perfect). Easy = 2 steps lower,
Hard = 1 step higher, Max = perfect.

## Honest limits
- Member ratings are my estimates (only ClownPierce is sourced as top-tier); edit with - / + in the arena.
  Rosters come from public wiki lists and may be incomplete; Minecraft usernames may differ from creator names.
- Needs operator (permission 2) on the server. Heads download from minotar.net.
- No default-value reset for settings (VexBot exposes none). Bot/team pickers read `/vexbot list` replies.

## Control Center 2.0 (branch `control-center-2`)

Implemented (compiles in CI; **not yet tested in a running game**): floating draggable/resizable window with minimize/maximize/close and remembered geometry, HUD pill when minimized, animations (toggleable), purple theme, performance fixes (cached rounded rects, no per-frame boxing/regex), SMP profiles (Lifesteal, Dream, Bliss, Money, Strength, Infuse, My SMP + extra researched SMPs) with editable rosters, Arena page (End zones, custom coordinates, saved places, cave scanner, battle presets), Dragon guard, server kit detection, Bots page, post-command behaviour setting.

Known limitations:
- Nothing here has been run in Minecraft; GUI, commands, caves and perf are unverified.
- The Ender Dragon cannot be prevented from spawning by a client mod. DragonGuard kills any dragon it sees in the End (needs op) and blocks dragon/end-crystal commands from this mod.
- Many usernames and all Money SMP kit contents are marked unverified/listed; none were invented.
- Cave scanner: Overworld only, loaded client chunks only, estimates.
- Team battle orders are experimental; only 1v1 vs a player is the known-good flow.
- Bot team/health/action are not reported by VexBot, so the Bots page does not show them.
- Server kits: names come from tab-completion; permission and bot-giving support are shown as unverified.
- Money SMP is combat-only; no economy features exist.

## Control Center 2.1 additions (compiles in CI; not tested in-game)
- Pages scroll when the window is short; GUI scale auto-fits small screens (restored on close). Appearance settings: opacity, layout, sidebar width, corner radius, GUI scale, remember tab.
- Orange VEX BOT logo (from the mod icon) in the header and Home.
- SMP data: only entries with a stated source are shown by default; unverified names are hidden behind "Show unverified". Mark verified, disable, custom SMPs, import/export. Restore keeps your username corrections. Dominion/Afterlife/Life SMP were removed (unverified).
- Customizable Quick Actions (real catalog commands, parameters, icons, order, saved layouts, key binding via the existing Keybinds).
- Teams page (create/delete, members, spawn, follow, hide, behaviour settings sent only when set). VexBot reports only member counts.
- Activity log with search and filters (session only).
Not done: per-bot profiles/behaviour editor, keybind profile import/export, background blur, panel visibility toggles, "mine"/"combat" actions (no such VexBot command exists in the catalog).

## 2.2 changes
- Default theme is black/grey; accent colour is optional (Settings > Appearance). Panel, window opacity and panel spacing are separate settings.
- Menu opens only on servers that send you the /vexbot command (VexBot installed and you may use it). Toggle: Settings > Controls.
- SMPs: Strength, Bliss, Money, Unstable, Infuse, My SMP. Usernames are checked against Mojang from your game; "Verified account" means the account exists, not that it belongs to that SMP. Unconfirmed names are hidden by default.
- My SMP lists the players online on your current server.
- Equipment: server kits are read from the server's own tab-completion of /vexbot givekit (works for hundreds of kits, with search). Kit builder uses lists instead of a big item grid, real potion types, XP bottles, and you choose which protection / damage type "Max all" applies.
- Arena tab includes Places: save what you look at (with screenshot), find biomes and structures with /locate, use any place as the fight location.
- Teams tab: "Team fight" sets up two teams, kits, styles, places them and starts the fight. Friends can be added to a team by name.
- Settings > Layout: reorder and hide sidebar tabs. Quick actions can be any command.
- Not tested in-game. Only the CI compile is verified.
