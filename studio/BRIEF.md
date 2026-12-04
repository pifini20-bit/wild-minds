# Brief: Wild Minds 2.19 overhaul (Toggle Studio)

Asked: "Use Toggle Studio to overhaul this mod, search the repo for the latest version" (latest: 2.18.0), then "just do all three, pick the defaults".

## Target (defaults taken)
- **Visual overhaul:** forge & smithing (the Wild Forge screen, billets, the mythic forms, the smith's hammer), villages & workshops (workstations, the workshop counter).
- **Animated creature:** a ruin guardian, keyed in code here (no mocap: this session has no GPU, Blender or video accounts). A stone guardian that sleeps in a ruin's crypt, wakes when a player comes near, walks, strikes, and crumbles when killed.
- **Gameplay overhaul:** smithing & forge (2.11 to 2.18 systems).
- **Budget:** free only; no paid generation.

## Where the work ends up
In the mod (Fabric 26.2, Minecraft's own model and keyframe animation formats), shipped as `release/wildminds-2.19.0.jar`.

## References (the floor)
- Vanilla Minecraft's own art: the item and block textures of iron, copper, gold, diamond and netherite tools; the anvil, smithing table and furnace; the creaking and warden for an animated stone or wood creature. New art must read as Minecraft at 16x16 and sit beside vanilla items without looking pasted in.
- The mod's own before stills (`studio/stills/before/`).

## Judging
Before and after stills from fixed presets (a client game test), side by side. Critic lenses: reads as Minecraft, material is legible at a glance, silhouette distinct from vanilla items, motion readable (the guardian).

## Hardest part, proved first
The ruin guardian's model and its wake animation.

## Caps
Free only. One render path: the client game test (software rendering, about 5 minutes a run). Critics are fresh subagents (the user asked: "use all the skills, spawn the critics").
