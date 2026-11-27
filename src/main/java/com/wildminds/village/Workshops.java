package com.wildminds.village;

import com.finndog.moogs_structures.mixins.structures.StructurePoolAccessor;
import com.mojang.datafixers.util.Pair;
import com.wildminds.Config;
import com.wildminds.WildMinds;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;

/**
 * Wild Minds' workshops in the game's own villages: a bakery, a carpenter's workshop, an apiary, a miner's hut and a
 * lumber camp (data/wildminds/structure/village/STYLE/, each with its workstation, a chest by it, a bed, and a villager
 * of the village), one of each style for each kind of village. As a world starts they are added to the houses of the
 * game's villages (plains, taiga, snowy, savanna, desert), through Moog's Structure Lib's template pool accessor; their
 * footings are carried down to the ground by its pillar processor (wildminds:footing). A village of a dozen houses
 * has one or two of them, as made.
 */
public final class Workshops {
   public static final List<String> STYLES = List.of("plains", "taiga", "snowy", "savanna", "desert");
   public static final List<String> HOUSES = List.of("bakery", "carpentry", "apiary", "miners_hut", "lumber_camp");

   private Workshops() {
   }

   /** Adds the workshops to the game's village house pools (once per world start; the pools are made afresh each start). */
   public static void addTo(MinecraftServer server) {
      if (!Config.get.villages.workshops || Config.get.villages.workshopWeight <= 0) {
         return;
      }

      Registry<StructureTemplatePool> pools = server.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
      Holder<StructureProcessorList> footing = server.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST)
         .getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, Identifier.fromNamespaceAndPath("wildminds", "footing")));
      int weight = Config.get.villages.workshopWeight;
      int added = 0;
      for (String style : STYLES) {
         StructureTemplatePool pool = pools.getValue(Identifier.withDefaultNamespace("village/" + style + "/houses"));
         if (pool == null) {
            continue;
         }

         StructurePoolAccessor access = (StructurePoolAccessor)pool;
         List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(access.moogs_structures_getRawTemplates());
         ObjectArrayList<StructurePoolElement> templates = access.moogs_structures_getTemplates();
         for (String house : HOUSES) {
            String location = "wildminds:village/" + style + "/" + house;
            if (raw.stream().anyMatch(p -> location.equals(location(p.getFirst())))) {
               continue;
            }

            StructurePoolElement element = StructurePoolElement.single(location, footing).apply(StructureTemplatePool.Projection.RIGID);
            raw.add(Pair.of(element, weight));
            for (int i = 0; i < weight; i++) {
               templates.add(element);
            }

            added++;
         }

         access.moogs_structures_setRawTemplates(raw);
      }

      WildMinds.LOGGER.info("Wild Minds: {} workshops added to the game's villages", added);
   }

   /** Where a pool element's template is ("" if it is not a single template). */
   public static String location(StructurePoolElement element) {
      return element instanceof SinglePoolElement single ? single.getTemplateLocation().toString() : "";
   }
}
