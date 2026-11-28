#!/usr/bin/env python3
"""Fourth batch of 1.20.1 -> 26.2 rewrites. Usage: codemod4.py DIR..."""
import re, sys, os
ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'
def rewrite(s):
    s = re.sub(r'(\w+(?:\(\))?)\.getMoonPhase\(\)', r'(int) (\1.getOverworldClockTime() / 24000L % 8L)', s)
    s = s.replace('GameRules.RULE_NATURAL_REGENERATION', 'net.minecraft.world.level.gamerules.GameRules.NATURAL_HEALTH_REGENERATION')
    s = s.replace('GameRules.RULE_MOBGRIEFING', 'net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING')
    s = re.sub(r'(\bsound|\bevent|\bsoundEvent)\.getLocation\(\)', r'\1.location()', s)
    s = re.sub(r'\.getType\(\)\.is\((\w+(?:\.getKey\(\))?)\)', r'.getType().builtInRegistryHolder().is(\1)', s)
    s = re.sub(r'\.getPixelRGBA\(' + ARG + r',\s*' + ARG + r'\)', r'.getPixelABGRCompat(\1, \2)', s)
    s = re.sub(r'(\w+)\.getPixelABGRCompat\(', r'net.minecraft.util.ARGB.toABGR(\1.getPixel(', s)
    s = re.sub(r'net\.minecraft\.util\.ARGB\.toABGR\((\w+)\.getPixel\(' + ARG + r',\s*' + ARG + r'\)', r'net.minecraft.util.ARGB.toABGR(\1.getPixel(\2, \3))', s)
    s = s.replace('.setPixelRGBA(', '.setPixelABGR(')
    s = re.sub(r'new DynamicTexture\((\w+)\)', r'new DynamicTexture(() -> "liveengine", \1)', s)
    s = re.sub(r'\.getTagType\(("[^"]*")\)', r'.getTagTypeCompat(\1)', s)
    s = re.sub(r'(\w+)\.getTagTypeCompat\(("[^"]*")\)', r'(\1.get(\2) == null ? 0 : \1.get(\2).getId())', s)
    s = re.sub(r'\.get(Long|Byte|Int)Array\(("[^"]*")\)(?!\s*\.)', lambda m: '.get%sArray(%s).orElse(new %s[0])' % (m.group(1), m.group(2), m.group(1).lower() if m.group(1) != 'Int' else 'int'), s)
    s = re.sub(r'\b(body|this\.body|entity|mob)\.getServer\(\)', r'\1.level().getServer()', s)
    s = re.sub(r'(?<![\w.])this\.getServer\(\)', 'this.level().getServer()', s)
    s = re.sub(r'\bhasImpulse\b', 'needsSync', s)
    s = s.replace('import net.minecraft.world.item.SwordItem;\n', '')
    s = re.sub(r'item instanceof SwordItem\b', 'item.getDefaultInstance().is(net.minecraft.tags.ItemTags.SWORDS)', s)
    s = re.sub(r'\bmc\.screen\b', 'mc.gui.screen()', s)
    return s
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read(); s = rewrite(o)
                if s != o: open(p, 'w').write(s)
