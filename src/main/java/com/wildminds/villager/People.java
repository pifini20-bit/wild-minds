package com.wildminds.villager;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.wildminds.Config;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.fauna.Species;
import com.wildminds.fauna.Trait;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.VillagerCalmDown;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * Villagers as people (Wild Minds' "people" mode): each has a mind of its own (perception, memory and temper only: the
 * game's brain still runs their day), and behaviours a person has are added to their brain's packages: they look back at
 * someone looking at them, greet those they know, step aside from someone standing in them, keep away from those who
 * hurt them or their neighbours (core); they stop to talk with one another (idle, meeting); in danger they make for
 * home or for the others, warn their neighbours and wait there, rather than scatter (panic). Each walks at their own
 * pace, and they mourn a neighbour who dies before them (WildMinds).
 */
public final class People {
   static final Species SPECIES = new Species("minecraft:villager")
      .band(Trait.AGGRESSION, 0.0F, 0.3F)
      .band(Trait.SYMPATHY, 0.3F, 1.0F)
      .band(Trait.ENERGY, 0.2F, 0.9F)
      .band(Trait.NERVOUSNESS, 0.2F, 0.8F)
      .sight(16.0)
      .flock(12.0)
      .space(1.2)
      .safe(16.0);
   static final Identifier PACE = Identifier.fromNamespaceAndPath("wildminds", "pace");

   private People() {
   }

   /** A villager's mind (made when first wanted). */
   public static FaunaMind mind(Villager v) {
      FaunaMind m = FaunaMind.of(v);
      if (m == null) {
         m = new FaunaMind(v, SPECIES, List.of(), Map.of(), () -> 1.0).calmWith(e -> v.getTradingPlayer() == e);
      }

      return m;
   }

   static boolean on() {
      return Config.get.people();
   }

   // ---- their brain's packages, with a person's behaviours (VillagerGoalPackagesMixin)

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> core(
      ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> vanilla) {
      return ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super Villager>>>builder()
         .addAll(vanilla)
         .add(Pair.of(0, new Perceive()))
         .add(Pair.of(0, new EyeContact()))
         .add(Pair.of(1, new PersonalSpace()))
         .add(Pair.of(1, new Wary()))
         .add(Pair.of(2, new Greet()))
         .build();
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> social(
      ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> vanilla) {
      return ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super Villager>>>builder()
         .addAll(vanilla)
         .add(Pair.of(1, new Converse()))
         .build();
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> panic(float speed) {
      return ImmutableList.of(Pair.of(0, VillagerCalmDown.create()), Pair.of(1, new SeekSafety(speed * 1.5F)));
   }

   // ---- each one's own pace, and the settings applied to those already about

   public static void pace(Villager v) {
      AttributeInstance speed = v.getAttribute(Attributes.MOVEMENT_SPEED);
      if (speed == null) {
         return;
      }

      if (on() && Config.get.villagers.personalPace) {
         double brisk = (mind(v).trait(Trait.ENERGY) - 0.5) * 0.24;
         speed.addOrUpdateTransientModifier(new AttributeModifier(PACE, brisk, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
      } else {
         speed.removeModifier(PACE);
      }
   }

   /** The settings changed: every villager about gets its brain made again (with or without a person's ways). */
   public static void refreshAll(MinecraftServer server) {
      for (ServerLevel level : server.getAllLevels()) {
         for (Villager v : level.getEntities(EntityTypes.VILLAGER, e -> true)) {
            Conversations.end(v);
            v.refreshBrain(level);
            pace(v);
         }
      }
   }
}
