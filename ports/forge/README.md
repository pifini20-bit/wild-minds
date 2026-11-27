# Forge shims for the ported mods

`com.wildminds.port.forge` mirrors the package layout of Minecraft Forge 1.20.1 (`net.minecraftforge`), so that
Mantle and Tinkers' Construct, written against Forge, compile on Fabric 26.2 with their imports rewritten by
`tools/port/codemod.py`. Each class keeps Forge's names and the part of its behaviour the ported mods use, built on
vanilla 26.2 and Fabric API. They are original code written for Wild Minds (GPL-3.0); only the API shape follows Forge.
