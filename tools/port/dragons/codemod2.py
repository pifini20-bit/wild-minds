#!/usr/bin/env python3
"""Second batch of 1.20.1 -> 26.2 rewrites for the Live Engine and Dragons (after tools/port/codemod.py).
Usage: codemod2.py <dir>...   (rewrites .java files in place; safe to run again)"""
import re, sys, os
ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'

def rewrite(s):
    # CompoundTag UUIDs: 26.2 stores them with a codec
    s = re.sub(r'\.putUUID\(' + ARG + r',\s*' + ARG + r'\)', r'.store(\1, net.minecraft.core.UUIDUtil.CODEC, \2)', s)
    s = re.sub(r'\.hasUUID\(' + ARG + r'\)', r'.read(\1, net.minecraft.core.UUIDUtil.CODEC).isPresent()', s)
    s = re.sub(r'\.getUUID\(' + ARG + r'\)', r'.read(\1, net.minecraft.core.UUIDUtil.CODEC).orElse(null)', s)
    s = re.sub(r'\bBlockPathTypes\b', 'PathType', s)
    s = s.replace('import net.minecraft.world.level.pathfinder.PathType;', 'import net.minecraft.world.level.pathfinder.PathType;')
    s = re.sub(r'\.getMinBuildHeight\(\)', '.getMinY()', s)
    s = re.sub(r'\.getMaxBuildHeight\(\)', '.getMaxY() + 1', s)
    s = re.sub(r'(?<![\w.])getMinBuildHeight\(\)', 'getMinY()', s)
    s = re.sub(r'(?<![\w.])getMaxBuildHeight\(\)', '(getMaxY() + 1)', s)
    s = re.sub(r'\.isClientSide\b(?!\()', '.isClientSide()', s)
    s = re.sub(r'\b(level\(\)|level|this\.level|world|serverLevel|server)\.random\b', r'\1.getRandom()', s)
    s = re.sub(r'\b(chunkPos|pos|chunk|cp|cpos|at|here|origin)\.([xz])\b(?!\()', r'\1.\2()', s)
    return s

for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read(); s = rewrite(o)
                if s != o: open(p, 'w').write(s)
