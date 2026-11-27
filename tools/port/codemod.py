#!/usr/bin/env python3
"""Mechanical 1.20.1 (Forge) -> 26.2 (Fabric) rewrites for the ported mods (Mantle, Tinkers' Construct).

Usage: tools/port/codemod.py <dir>...   (rewrites .java files in place; safe to run again)

Forge imports are pointed at the shim tree in ports/forge (package com.wildminds.port.forge, mirroring Forge's own
packages), renamed vanilla classes at their 26.2 names, and the most common NBT and API call changes are applied.
Everything else is fixed by hand, driven by the compiler."""
import re, sys, os

ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'
RENAMES = {
    'net.minecraft.resources.ResourceLocation': 'net.minecraft.resources.Identifier',
    'net.minecraft.Util': 'net.minecraft.util.Util',
    'net.minecraft.client.renderer.RenderType': 'net.minecraft.client.renderer.rendertype.RenderType',
    'net.minecraft.client.gui.GuiGraphics': 'net.minecraft.client.gui.GuiGraphicsExtractor',
    'net.minecraft.world.level.block.state.properties.DirectionProperty': 'net.minecraft.world.level.block.state.properties.EnumProperty',
    'net.minecraft.client.renderer.LightTexture': 'net.minecraft.util.LightCoordsUtil',
    'net.minecraft.world.item.UseAnim': 'net.minecraft.world.item.ItemUseAnimation',
    'net.minecraft.world.entity.MobSpawnType': 'net.minecraft.world.entity.EntitySpawnReason',
    'net.minecraft.util.FastColor': 'net.minecraft.util.ARGB',
}

def rewrite(s):
    s = re.sub(r'\bnet\.minecraftforge\.', 'com.wildminds.port.forge.', s)
    for a, b in RENAMES.items():
        s = s.replace('import ' + a + ';', 'import ' + b + ';')
    s = re.sub(r'new ResourceLocation\(([^(),]+(?:\([^()]*\))?),\s*', r'Identifier.fromNamespaceAndPath(\1, ', s)
    s = s.replace('new ResourceLocation(', 'Identifier.parse(').replace('ResourceLocation.tryParse(', 'Identifier.tryParse(')
    s = re.sub(r'ResourceLocation\.of\(', 'Identifier.parse(', s)
    s = re.sub(r'\bResourceLocation\b', 'Identifier', s)
    s = re.sub(r'\bGuiGraphics\b', 'GuiGraphicsExtractor', s)
    s = re.sub(r'\bDirectionProperty\b', 'EnumProperty<Direction>', s)
    s = re.sub(r'\bLightTexture\.', 'LightCoordsUtil.', s)
    s = re.sub(r'\bUseAnim\b', 'ItemUseAnimation', s)
    s = re.sub(r'\bFastColor\.ARGB32\.', 'ARGB.', s)
    # CompoundTag / ListTag getters (26.2 returns Optional, or takes a default)
    for t, d in [('Int', '0'), ('Float', '0.0F'), ('Double', '0.0D'), ('Long', '0L'), ('Byte', '(byte) 0'), ('Short', '(short) 0'),
                 ('Boolean', 'false'), ('String', '""')]:
        s = re.sub(r'\.get' + t + r'\(' + ARG + r'\)(?!\s*\.(?:or|is|map|ifPresent|get))',
                   lambda m: '.get' + t + 'Or(' + m.group(1) + ', ' + d + ')', s)
    s = re.sub(r'\.getCompound\(' + ARG + r'\)(?!\s*\.(?:or|is|map|ifPresent))', r'.getCompoundOrEmpty(\1)', s)
    s = re.sub(r'\.getList\(' + ARG + r',\s*(?:Tag\.TAG_\w+|\d+)\)', r'.getListOrEmpty(\1)', s)
    s = re.sub(r'\.getIntArray\(' + ARG + r'\)(?!\s*\.(?:or|is|map))', r'.getIntArray(\1).orElse(new int[0])', s)
    s = re.sub(r'\.contains\(' + ARG + r',\s*(?:Tag\.TAG_\w+|CompoundTag\.TAG_\w+|\d+)\)', r'.contains(\1)', s)
    s = s.replace('.getAllKeys()', '.keySet()')
    s = re.sub(r'\b(level\(\)|level|this\.level|getLevel\(\)|world|lvl|pLevel)\.isClientSide\b(?!\()', r'\1.isClientSide()', s)
    s = s.replace('.serverLevel()', '.level()')
    s = s.replace('writeResourceLocation(', 'writeIdentifier(').replace('readResourceLocation()', 'readIdentifier()')
    s = s.replace('isSameItemSameTags(', 'isSameItemSameComponents(')
    s = re.sub(r'\.dimension\(\)\.location\(\)', '.dimension().identifier()', s)
    s = s.replace('getGameProfile().getName()', 'getGameProfile().name()')
    s = re.sub(r'BuiltInRegistries\.(\w+)\.getTagNames\(\)', r'BuiltInRegistries.\1.getTags().map(net.minecraft.core.HolderSet.Named::key)', s)
    return s

for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if not f.endswith('.java'):
                continue
            p = os.path.join(dp, f)
            o = open(p).read()
            s = rewrite(o)
            if s != o:
                open(p, 'w').write(s)
