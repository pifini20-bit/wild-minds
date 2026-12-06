package com.wildminds.folk;

import com.wildminds.Config;
import com.wildminds.job.Workstations;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;

/**
 * Champions: the Wild Folk's fighters. No monster comes to be (of the night's own spawning) within reach of a champion's
 * home or weapon rack, so a place a champion lives can be lit as you like. And a champion doesn't run from monsters: it
 * draws its sword and goes at any that come near, and strikes them down.
 */
public final class Champions {
   /** Where the champions are, by level: their homes and racks (looked at again every few seconds). */
   private static final Map<ResourceKey<Level>, List<BlockPos>> GUARDED = new HashMap<>();
   private static final Map<Villager, Long> STRUCK = new WeakHashMap<>();
   private static final Map<Villager, ItemStack> HELD = new WeakHashMap<>();

   private Champions() {
   }

   public static boolean is(Villager v) {
      return v instanceof WildFolk && v.getVillagerData().profession().is(Workstations.CHAMPION) && !v.isBaby();
   }

   /** What a champion says of each setting of its mask (0 to 2). */
   static final String[] MASKS = {"on only when I fight", "on all the time", "off"};

   /** The champion's mask is set to the next of its three ways: on when it fights, always on, never. */
   public static void toggleMask(net.minecraft.server.level.ServerPlayer p, Villager v) {
      if (!is(v) || !(v instanceof WildFolk f)) {
         return;
      }

      f.setMaskMode(f.maskMode() + 1);
      String how = MASKS[f.maskMode()];
      Pastime.say(v, "Mask " + how + ". Got it.", "Alright: " + how + ".");
      p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("gui.wildminds.folk.mask.set", com.wildminds.villager.Names.of(v), how));
   }

   public static void tick(MinecraftServer server) {
      if (server.getTickCount() % 10 != 0) {
         return;
      }

      boolean look = server.getTickCount() % 100 == 0;
      for (ServerLevel level : server.getAllLevels()) {
         List<BlockPos> guarded = look ? new ArrayList<>() : null;
         for (WildFolk f : level.getEntities(Folk.WILD_FOLK, Champions::is)) {
            if (look) {
               f.getBrain().getMemory(MemoryModuleType.HOME).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos).ifPresent(guarded::add);
               f.getBrain().getMemory(MemoryModuleType.JOB_SITE).filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos).ifPresent(guarded::add);
            }

            fight(level, f);
         }

         if (look) {
            GUARDED.put(level.dimension(), guarded);
         }
      }
   }

   /** Whether a monster may not spawn at {@code pos}: a champion guards it. */
   public static boolean guards(LevelAccessor level, BlockPos pos) {
      int reach = Config.get.folk.championReach;
      if (reach <= 0 || !(level instanceof ServerLevel server)) {
         return false;
      }

      for (BlockPos g : GUARDED.getOrDefault(server.dimension(), List.of())) {
         if (g.distSqr(pos) <= (double)reach * reach) {
            return true;
         }
      }

      return false;
   }

   /** A champion goes at a monster near, and strikes it. */
   static void fight(ServerLevel level, WildFolk f) {
      if (f.isSleeping() || f.isTrading() || !f.isAlive()) {
         return;
      }

      Mob foe = level.getEntitiesOfClass(Mob.class, new AABB(f.blockPosition()).inflate(12.0, 4.0, 12.0), m -> m instanceof Enemy && m.isAlive()
         && f.hasLineOfSight(m)).stream().min(java.util.Comparator.comparingDouble(f::distanceToSqr)).orElse(null);
      if (foe == null) {
         ItemStack before = HELD.remove(f);
         if (before != null && f.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.IRON_SWORD)) {
            f.setItemSlot(EquipmentSlot.MAINHAND, before);
         }

         return;
      }

      if (!HELD.containsKey(f)) {
         HELD.put(f, f.getItemBySlot(EquipmentSlot.MAINHAND).copy());
         f.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
         Speech.force(f, Net.SHOUT, Component.literal(Pastime.pick(f, "Stand back! I'll handle this!", "Not on my watch!", "Have at you!",
            "Get behind me!")), 50, 0);
      }

      f.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new net.minecraft.world.entity.ai.behavior.EntityTracker(foe, true));
      if (f.distanceTo(foe) > 2.2F) {
         f.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(foe, 0.7F, 1));
         return;
      }

      long now = level.getGameTime();
      if (now - STRUCK.getOrDefault(f, 0L) < 16L) {
         return;
      }

      STRUCK.put(f, now);
      f.swing(InteractionHand.MAIN_HAND, true);
      float damage = 5.0F + f.getVillagerData().level();
      foe.hurtServer(level, level.damageSources().mobAttack(f), damage);
      foe.knockback(0.5, f.getX() - foe.getX(), f.getZ() - foe.getZ(), level.damageSources().mobAttack(f), damage);
      level.playSound(null, f.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.NEUTRAL, 0.8F, 1.0F);
   }
}
