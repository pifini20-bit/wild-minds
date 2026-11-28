#!/usr/bin/env python3
"""Third batch of 1.20.1 -> 26.2 rewrites (JSON reload listeners, registries, spawning, levels). Usage: codemod3.py DIR..."""
import re, sys, os
ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'
def rewrite(s):
    # JSON reload listeners: 26.2's takes a codec (here, JSON itself) and a file converter
    s = re.sub(r'extends SimpleJsonResourceReloadListener\b(?!<)', 'extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement>', s)
    s = re.sub(r'super\((?:GSON|gson|\w+\.GSON),\s*("[^"]*"|\w+)\);', r'super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json(\1));', s)
    # registries: get(id) is a holder now; getValue(id) the value
    s = re.sub(r'\((\w+(?:<[^>]*>)?(?:<\?>)?)\)\s*BuiltInRegistries\.(\w+)\.get\(', r'(\1)BuiltInRegistries.\2.getValue(', s)
    s = re.sub(r'BuiltInRegistries\.(\w+)\.getOptional\(', r'BuiltInRegistries.\1.getOptional(', s)
    s = re.sub(r'BuiltInRegistries\.(\w+)\.holders\(\)', r'BuiltInRegistries.\1.listElements()', s)
    s = re.sub(r'BuiltInRegistries\.(\w+)::getHolder\b', r'BuiltInRegistries.\1::get', s)
    s = s.replace('.registryOrThrow(', '.lookupOrThrow(')
    # spawning
    s = re.sub(r'\bMobSpawnType\b', 'EntitySpawnReason', s)
    s = s.replace('import net.minecraft.world.entity.EntitySpawnReason;\nimport net.minecraft.world.entity.EntitySpawnReason;', 'import net.minecraft.world.entity.EntitySpawnReason;')
    s = re.sub(r'\.create\((level|this\.level\(\)|serverLevel|world|lvl)\)', r'.create(\1, net.minecraft.world.entity.EntitySpawnReason.NATURAL)', s)
    s = re.sub(r'\b(mob|entity|made|body|creature|e)\.moveTo\(', r'\1.snapTo(', s)
    s = s.replace('ChunkPos.asLong(', 'ChunkPos.pack(')
    s = re.sub(r'\.getSharedSpawnPos\(\)', '.getRespawnData().pos()', s)
    s = s.replace('GameRules.RULE_DOMOBSPAWNING', 'net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS')
    s = re.sub(r'getGameRules\(\)\.getBooleanOr\(([\w.]+), false\)', r'getGameRules().get(\1)', s)
    s = s.replace('.isNaturalSpawningAllowed(', '.canSpawnEntitiesInChunk(')
    s = re.sub(r'\.getDayTime\(\)', '.getOverworldClockTime()', s)
    s = re.sub(r'\(\(LongTag\)(\w+)\)\.getAsLong\(\)', r'((LongTag)\1).longValue()', s)
    s = re.sub(r'\.getOwnerUUID\(\)', '.ownerUuid()', s)
    return s
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read(); s = rewrite(o)
                if s != o: open(p, 'w').write(s)
