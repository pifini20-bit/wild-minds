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
