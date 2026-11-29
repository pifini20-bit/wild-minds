#!/usr/bin/env python3
"""Sixth batch of 1.20.1 -> 26.2 rewrites, for Dragons. Usage: codemod8.py DIR..."""
import re, sys, os
ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'
def rewrite(s):
    if re.search(r'\bInteractionResult\b', s) and 'import net.minecraft.world.InteractionResult;' not in s and re.search(r'^package ', s, re.M):
        s = re.sub(r'(^package [^;]+;\n)', r'\1\nimport net.minecraft.world.InteractionResult;\n', s, count=1, flags=re.M)
    s = s.replace('import net.minecraft.world.item.trading.VillagerTrades.ItemListing;', 'import com.wildminds.liveengine.platform.world.GameRegistrar.ItemListing;')
    s = re.sub(r'(\b\w+(?:\(\))?)\.location\(\)\.toString\(\)', lambda m: m.group(0) if 'TagKey' in m.group(1) else m.group(1) + '.identifier().toString()', s)
    s = re.sub(r'\.getDimension\(\)\.location\(\)', '.getDimension().identifier()', s)
    s = re.sub(r'\bthis\.dimension\.location\(\)', 'this.dimension.identifier()', s)
    s = re.sub(r'NbtUtils\.createUUID\(' + ARG + r'\)', r'new net.minecraft.nbt.IntArrayTag(net.minecraft.core.UUIDUtil.uuidToIntArray(\1))', s)
    s = re.sub(r'NbtUtils\.loadUUID\(' + ARG + r'\)', r'net.minecraft.core.UUIDUtil.uuidFromIntArray(((net.minecraft.nbt.IntArrayTag) (\1)).getAsIntArray())', s)
    s = re.sub(r'\b(player|to|sender|p|serverPlayer)\.server\b(?!\w)', r'\1.level().getServer()', s)
    s = re.sub(r'\b(server|player|sender)\.getServer\(\)', r'\1.level().getServer()', s)
    s = re.sub(r'\b(d|dragon|body)\.getServer\(\)', r'\1.level().getServer()', s)
    s = s.replace('Blocks.WHITE_WOOL', 'Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE)')
    s = re.sub(r' implements DyeableLeatherItem\b', '', s)
    s = re.sub(r', DyeableLeatherItem\b', '', s)
    s = s.replace('import net.minecraft.world.item.DyeableLeatherItem;\n', '')
    s = re.sub(r'\.getInventory\(\)\.items\b', '.getInventory().getNonEquipmentItems()', s)
    s = re.sub(r'\.isSolidRender\(' + ARG + r',\s*' + ARG + r'\)', '.isSolidRender()', s)
    s = s.replace('.restrictTo(', '.setHomeTo(')
    s = s.replace('EntityDataAccessor<Quaternionf>', 'EntityDataAccessor<org.joml.Quaternionfc>')
    s = re.sub(r'this\.setMaxUpStep\(' + ARG + r'\);', r'this.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT).setBaseValue(\1);', s)
    s = re.sub(r'(\w+)\.getDyeColor\(\)', r'\1.getDefaultInstance().get(net.minecraft.core.component.DataComponents.DYE)', s)
    s = s.replace('Operation.MULTIPLY_TOTAL', 'Operation.ADD_MULTIPLIED_TOTAL').replace('Operation.MULTIPLY_BASE', 'Operation.ADD_MULTIPLIED_BASE').replace('Operation.ADDITION', 'Operation.ADD_VALUE')
    s = re.sub(r'extends StructureProcessor\b', 'implements StructureProcessor', s)
    s = re.sub(r'SoundEvents\.(HORSE_SADDLE|ARMOR_EQUIP_\w+|HORSE_ARMOR)\b(?!\.value)', r'SoundEvents.\1.value()', s)
    return s
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        if '/platform/forge' in dp or '/render/gpu' in dp: continue
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read(); s = rewrite(o)
                if s != o: open(p, 'w').write(s)
