package com.wildminds.liveengine.chassis.component.ranged.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import com.wildminds.liveengine.chassis.component.melee.data.MeleeAttackDefinition;
import com.wildminds.liveengine.compat.Effects;
import com.wildminds.liveengine.fauna.core.PairSession;
import com.wildminds.liveengine.platform.Logs;

public class FaunaAttackManager extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static FaunaAttackManager instance;
   private Map<Identifier, MeleeAttackDefinition> meleeAttacks = new HashMap<>();
   public static final Map<String, String> RAW_JSON = new HashMap<>();

   public FaunaAttackManager() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("fauna/melee"));
      instance = this;
   }

   public static FaunaAttackManager getInstance() {
      if (instance == null) {
         instance = new FaunaAttackManager();
      }

      return instance;
   }

   protected void apply(Map<Identifier, JsonElement> objectIn, @NotNull ResourceManager resourceManagerIn, @NotNull ProfilerFiller profilerIn) {
      Map<Identifier, MeleeAttackDefinition> parsedMelee = new HashMap<>();
      RAW_JSON.clear();

      for (Entry<Identifier, JsonElement> entry : objectIn.entrySet()) {
         Identifier fileId = entry.getKey();

         try {
            String type = entry.getValue().isJsonObject() ? GsonHelper.getAsString(entry.getValue().getAsJsonObject(), "type", "ranged") : "ranged";
            if ("melee".equalsIgnoreCase(type)) {
               MeleeAttackDefinition.CODEC
                  .parse(JsonOps.INSTANCE, entry.getValue())
                  .resultOrPartial(s -> LOGGER.error("Failed to parse melee attack definition {}: {}", fileId, s))
                  .ifPresent(def -> parsedMelee.put(fileId, def));
            }
         } catch (Exception var9) {
            LOGGER.error("Parsing error loading melee attack definition {}", fileId, var9);
         }
      }

      LOGGER.debug("Loaded {} melee body attack definitions", parsedMelee.size());
      parsedMelee.forEach((id, def) -> def.onHit().ifPresent(onHit -> {
         if (Effects.instance(onHit.effect(), 1, 0).isEmpty()) {
            LOGGER.error("Melee attack {} names on_hit effect {}, and no effect has that id", id, onHit.effect());
         }
      }));
      this.meleeAttacks = Collections.unmodifiableMap(parsedMelee);
      PairSession.noteLongestStrike(parsedMelee.values().stream().mapToInt(def -> def.windupTicks() + def.activeTicks()).max().orElse(0));

      for (Entry<Identifier, MeleeAttackDefinition> kept : parsedMelee.entrySet()) {
         JsonElement source = objectIn.get(kept.getKey());
         if (source != null) {
            RAW_JSON.put(kept.getKey().toString(), source.toString());
         }
      }
   }

   public void acceptSynced(Map<Identifier, MeleeAttackDefinition> synced) {
      this.meleeAttacks = Collections.unmodifiableMap(new HashMap<>(synced));
   }

   public MeleeAttackDefinition getMeleeAttack(Identifier id) {
      return id != null ? this.meleeAttacks.get(id) : null;
   }
}
