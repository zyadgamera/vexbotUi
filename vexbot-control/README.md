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
