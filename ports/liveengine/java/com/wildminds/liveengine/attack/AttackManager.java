package com.wildminds.liveengine.attack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import com.wildminds.liveengine.attack.data.AttackDefinition;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.network.SyncOmniAttackDefinitionsPacket;
import com.wildminds.liveengine.platform.Logs;

public class AttackManager extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get();
   private static final Gson GSON = new GsonBuilder().create();
   private static AttackManager instance;
   private Map<Identifier, AttackDefinition> attacks = new HashMap<>();

   public AttackManager() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("attacks"));
      instance = this;
   }

   public static AttackManager getInstance() {
      if (instance == null) {
         instance = new AttackManager();
      }

      return instance;
   }

   protected void apply(Map<Identifier, JsonElement> objectIn, @NotNull ResourceManager resourceManagerIn, @NotNull ProfilerFiller profilerIn) {
      Map<Identifier, AttackDefinition> parsed = new HashMap<>();

      for (Entry<Identifier, JsonElement> entry : objectIn.entrySet()) {
         Identifier id = entry.getKey();
         AttackDefinition.CODEC
            .parse(JsonOps.INSTANCE, entry.getValue())
            .resultOrPartial(err -> LOGGER.error("Failed to parse attack definition {}: {}", id, err))
            .ifPresent(def -> parsed.put(id, def));
      }

      LOGGER.debug("Loaded {} attack definitions", parsed.size());
      this.attacks = parsed;
   }

   public AttackDefinition getAttack(Identifier id) {
      return this.attacks.get(id);
   }

   public Map<Identifier, AttackDefinition> getAllAttacks() {
      return Collections.unmodifiableMap(this.attacks);
   }

   public void put(Identifier id, AttackDefinition definition) {
      Map<Identifier, AttackDefinition> next = new HashMap<>(this.attacks);
      next.put(id, definition);
      this.attacks = next;
   }

   public void replaceDefinitions(Map<Identifier, AttackDefinition> newAttacks) {
      this.attacks = newAttacks;
      LOGGER.debug("Synced {} attack definitions from server", this.attacks.size());
   }

   public void syncToClient(ServerPlayer player) {
      FaunaNetwork.sendToPlayer(new SyncOmniAttackDefinitionsPacket(this.attacks), player);
   }

   public void syncToAllClients() {
      FaunaNetwork.sendToAllClients(new SyncOmniAttackDefinitionsPacket(this.attacks));
   }
}
