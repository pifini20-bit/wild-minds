#!/usr/bin/env python3
"""Trims NeoForge's NeoForgeMod (copied into ports/neoforge) to what makes sense on Fabric: the registries and
types the ported mods use. Run after re-copying the class; javaprune is tools/port/javaprune.py."""
import re, subprocess, sys
f = sys.argv[1]
DROP = """VERSION_CHECK_CAT COMMAND_ARGUMENT_TYPES BIOME_MODIFIER_SERIALIZERS STRUCTURE_MODIFIER_SERIALIZERS
ENUM_COMMAND_ARGUMENT_TYPE MODID_COMMAND_ARGUMENT_TYPE ADD_FEATURES_BIOME_MODIFIER_TYPE REMOVE_FEATURES_BIOME_MODIFIER_TYPE
ADD_SPAWNS_BIOME_MODIFIER_TYPE REMOVE_SPAWNS_BIOME_MODIFIER_TYPE ADD_CARVERS_BIOME_MODIFIER_TYPE REMOVE_CARVERS_BIOME_MODIFIER_TYPE
ADD_SPAWN_COSTS_BIOME_MODIFIER_TYPE REMOVE_SPAWN_COSTS_BIOME_MODIFIER_TYPE NONE_STRUCTURE_MODIFIER_TYPE
ADD_SPAWNS_STRUCTURE_MODIFIER_TYPE REMOVE_SPAWNS_STRUCTURE_MODIFIER_TYPE CLEAR_SPAWNS_STRUCTURE_MODIFIER_TYPE TICKET_TYPES
GENERATE_FORCED_TICKET BLOCK_TICKET BLOCK_WITH_NATURAL_SPAWNING_TICKET ENTITY_TICKET ENTITY_WITH_NATURAL_SPAWNING_TICKET
ATTRIBUTE_TYPES ENVIRONMENT_ATTRIBUTES serverStopping onConfigLoad onConfigFileChange loadComplete preInit NAMETAG_DISTANCE
POISON_DAMAGE USE_SELECTORS_PERMISSION registerPermissionNodes""".split()
subprocess.run([sys.executable, __file__.replace('trim_neoforgemod.py', 'javaprune.py'), f, '--drop'] + DROP, check=True)
s = open(f).read()
ctor = re.search(r'public NeoForgeMod\(IEventBus modEventBus, Dist dist, ModContainer container\) \{', s)
end = s.index('\n    }\n', ctor.end())
s = s[:ctor.end()] + '''
        LOGGER.info(NEOFORGEMOD, "NeoForge shim loading for MC {}", SharedConstants.getCurrentVersion().name());
        modEventBus.addListener(this::registerFluids);
        modEventBus.addListener(this::registerLootData);
        ATTRIBUTES.register(modEventBus);
        HOLDER_SET_TYPES.register(modEventBus);
        VANILLA_FLUID_TYPES.register(modEventBus);
        ENTITY_PREDICATE_CODECS.register(modEventBus);
        DATA_COMPONENT_PREDICATE_TYPES.register(modEventBus);
        SLOT_DISPLAY_TYPES.register(modEventBus);
        INGREDIENT_TYPES.register(modEventBus);
        FLUID_INGREDIENT_TYPES.register(modEventBus);
        CONDITION_CODECS.register(modEventBus);
        GLOBAL_LOOT_MODIFIER_SERIALIZERS.register(modEventBus);
        modEventBus.register(NeoForgeDataMaps.class);''' + s[end:]
s = s.replace('enableMilkFluid || DatagenModLoader.isRunningDataGen()', 'enableMilkFluid')
open(f, 'w').write(s)
