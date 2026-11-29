# Dragons and the Live Engine: port notes

Source: the author's own Forge 1.20.1 jars, `dragons-1.4.2-1.20.1.jar` (mod id `dominanceambitionbookofdragons`)
and `dragons-library-1.3-1.20.1-forge.jar` (mod id `dragonslibrary`; Dragons' jar names it `faunaengine`, package
`net.magister.liberanimalium`: the same classes under another name). No source was available, so:

1. Both jars were decompiled with Vineflower 1.11.1 (`-dgs=1 -rsy=1`); no method failed to decompile.
2. Forge's SRG member names (`m_90568_`, `f_256805_`) were turned into Mojang's names with
   `tools/port/srg_to_mojmap.py` (MCPConfig 1.20.1 `joined.tsrg` + Mojang's 1.20.1 client mappings) and
   `tools/port/remap_srg.py`; every name mapped. `net.magister.liberanimalium` became the library's package.
3. The library is the Live Engine now (`tools/port/rename_liveengine.py`): `pifini20bit.dragonslibrary` ->
   `com.wildminds.liveengine`, namespace `dragonslibrary` -> `liveengine`, `DragonsLibrary` -> `LiveEngine`. Its
   packages sit beside Wild Minds' small Live Engine (`src/main/java/com/wildminds/liveengine/*.java`, a rework of
   the library's fauna mind), which goes once Wild Minds' animals run on the full engine.

`ports/*/forge-original/` keeps each jar's `mods.toml`, access transformer and manifest for reference.

`ports/dragons/resources/bookofdragons.core` is a sealed asset container (the library's
`genetics/core/SequenceStore`: AES-GCM, key HMAC-SHA256(seed, salt + namespace)) holding 640 sounds and textures,
no code. It opens with namespace `bookofdragons`, but Dragons 1.4.2 installs it as
`dominanceambitionbookofdragons` from `/dominanceambitionbookofdragons.core`, so the released jar never found it.
`tools/port/dragons/UnsealCore.java` lists and unpacks it (run with both jars' classes on the classpath).

Stages: 0 imported (not yet built) -> 1 the engine compiles on 26.2 -> 2 Dragons compiles -> 3 server boots with
dragons spawning -> 4 riding -> 5 rendering (the engine's own skinned-mesh shaders) -> 6 the book and other screens.

## Where it stands

Built only with `-Pdragons` (both) or `-Pdragons=engine` (the engine alone); `tools/port/dragons/errs.sh all|engine LOG`
compiles and prints the errors by kind and package, `show.py LOG REGEX` each error with its source line. The codemods
(`tools/port/codemod.py`, then `tools/port/dragons/codemod2.py` .. `codemod9.py`) are re-runnable but not all
idempotent: run each new one once on new code, not the whole chain again.

- **Stage 1 done**: the engine compiles (1687 classes). Its platform (`platform/fabric`): it loads as a mod of the
  NeoForge shim (`Bootstrap.loadIfPresent`), registers on the shim's deferred registers (26.2's item/block ids filled in
  by `mixin/fabric/*PropertiesIdMixin` from `RegistrationIds`), payload channels, extended menus, its common and
  client events from Fabric's and the shim's events. Entities save their 1.20.1 compound under one `LiveEngine` key
  (`tools/port/dragons/save_bridge.py`): new worlds only.
- **Rendering on 26.2**: `render/gpu` (the engine's GL skinning, instancing, GPU particles, shader-pack paths) is left
  out of the build. `render/cpu/ModelCpuSkin` skins compiled models on the CPU (the cube shader in Java),
  `render/cpu/CpuParticle` draws the engine's particles through 26.2's particle state. Renderers extend
  `compat/client/LegacyEntityRenderer`: they draw the 1.20.1 way into `RecordedBuffers`, which is submitted as custom
  geometry (things 26.2 only submits, like items and other entities, go through `RecordedBuffers.submitLater`). The
  engine's own render types are vanilla's now (no membrane/outline shaders, no additive blending yet).
- **Set aside for the riding stage**: rider poses, camera roll/position, first-person rider hands, drawing held
  entities at the grip (the excluded mixins and classes are listed in build.gradle).
- **Stage 2 in progress**: Dragons compiles down to about 125 errors (2026-11-29), most in the book's page turn
  (`client/gui/book/PageTurn`) and portrait (`DragonPortrait`), which draw with offscreen render targets: to be redone
  with 26.2's picture-in-picture renderers. Its platform: `platform/fabric` (BookOfDragonsMod on the shim, the discovery
  store on Fabric attachments, paralysis hooks on the shim's events).
- **Known gaps**: villager trades (26.2's are data: trade sets) aren't wired; item colours and properties are item model
  data in 26.2; data folders need 26.x names (`advancement`, `loot_table`, `recipe`, `structure`); the sealed
  `bookofdragons.core` opens with namespace `bookofdragons` (see above).
