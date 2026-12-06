package com.wildminds.folk;

import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;

/**
 * The Wild Folk's own voices (tools/sounds.py): a murmur, a hurt, a death, a yes and a no, a trade, a cheer and a hello. Each
 * is a sound event with a few takes (assets/wildminds/sounds.json). The game's villagers keep the game's.
 */
public final class Voices {
   public static final SoundEvent AMBIENT = make("folk.ambient");
   public static final SoundEvent HURT = make("folk.hurt");
   public static final SoundEvent DEATH = make("folk.death");
   public static final SoundEvent YES = make("folk.yes");
   public static final SoundEvent NO = make("folk.no");
   public static final SoundEvent TRADE = make("folk.trade");
   public static final SoundEvent CELEBRATE = make("folk.celebrate");
   public static final SoundEvent HELLO = make("folk.hello");

   private Voices() {
   }

   private static SoundEvent make(String name) {
      Identifier id = Identifier.fromNamespaceAndPath("wildminds", name);
      return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }

   public static void init() {
      // (loading this class registers the sounds)
      List.of(AMBIENT, HURT, DEATH, YES, NO, TRADE, CELEBRATE, HELLO);
   }

   private static boolean folk(Entity e) {
      return e instanceof WildFolk;
   }

   public static SoundEvent ambient(Entity e) {
      return folk(e) ? AMBIENT : SoundEvents.VILLAGER_AMBIENT;
   }

   public static SoundEvent yes(Entity e) {
      return folk(e) ? YES : SoundEvents.VILLAGER_YES;
   }

   public static SoundEvent no(Entity e) {
      return folk(e) ? NO : SoundEvents.VILLAGER_NO;
   }
}
