package com.wildminds.villager;

import com.wildminds.liveengine.Representation;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Gifts, handed over for real. Given in chat ("this is for you", holding something), one of it is tossed from the
 * player's hand to the villager; dropped (Q) while looking at a villager near, it is theirs to take, and they go to it.
 * They catch it, and hold it up in their hands: food they eat (crumbs, munching) and it is gone; flowers they keep in
 * hand a while, then pocket; treasure and the rest go into their pockets (if full, set down at their feet: nothing is
 * lost); something rotten they throw back down in disgust. How they take it to heart: Gifts.react.
 */
public final class Gifts {
   static final double CATCH = 2.0;
   /** A gift on its way: the item, to whom, from whom, until when they will go for it. */
   record Flying(ItemEntity item, Villager to, String from, @Nullable ServerPlayer giver, long until) {
   }

   /** A gift in their hands: what it is, what they had in hand before, until when, and what becomes of it. */
   record Held(ItemStack stack, ItemStack before, long until, Kind kind) {
   }

   enum Kind {
      FOOD, FLOWER, TREASURE, ROTTEN, OTHER
   }

   private static final List<Flying> FLYING = new ArrayList<>();
   private static final Map<Villager, Held> HELD = new WeakHashMap<>();

   private Gifts() {
   }

   /** {@code p} hands {@code one} to {@code v}: tossed from their hand to the villager's. */
   static void toss(Villager v, ServerPlayer p, ItemStack one) {
      ServerLevel level = p.level();
      Vec3 from = p.getEyePosition().add(p.getViewVector(1.0F).scale(0.4)).add(0.0, -0.3, 0.0);
      Vec3 to = v.position().add(0.0, v.getBbHeight() * 0.6, 0.0);
      // a gentle underhand toss: it comes down at the villager, not over them
      Vec3 throwV = to.subtract(from).scale(0.085).add(0.0, 0.12, 0.0);
      ItemEntity item = new ItemEntity(level, from.x, from.y, from.z, one, throwV.x, throwV.y, throwV.z);
      item.setThrower(p);
      // (theirs: no one else picks it up meanwhile, the game's own villager pick-up neither)
      item.setPickUpDelay(Short.MAX_VALUE);
      level.addFreshEntity(item);
      FLYING.add(new Flying(item, v, p.getName().getString(), p, level.getGameTime() + 200L));
   }

   /** An item just come into the world: if a player dropped it looking at a villager near, it is a gift for them. */
   public static void dropped(ItemEntity item) {
      if (!(item.getOwner() instanceof ServerPlayer p) || !People.on() || item.getAge() > 2) {
         return;
      }

      for (Flying f : FLYING) {
         if (f.item == item) {
            return;
         }
      }

      Villager v = ChatTalk.lookedAt(p, 6.0);
      if (v != null && !v.isSleeping() && !v.isBaby()) {
         item.setPickUpDelay(Short.MAX_VALUE);
         FLYING.add(new Flying(item, v, p.getName().getString(), p, p.level().getGameTime() + 200L));
      }
   }

   /** After its brain's step: a gift held stays in its hand (the game's showing its wares would take it away). */
   public static void keepInHand(Villager v) {
      Held h = HELD.get(v);
      if (h != null && h.kind != Kind.ROTTEN && !h.stack.isEmpty() && v.getMainHandItem() != h.stack) {
         v.setItemSlot(EquipmentSlot.MAINHAND, h.stack);
      }
   }

   /** What {@code v} holds as a gift now (empty if nothing). */
   public static ItemStack holding(Villager v) {
      Held h = HELD.get(v);
      return h == null ? ItemStack.EMPTY : h.stack;
   }

   public static void tick(MinecraftServer server) {
      for (Iterator<Flying> it = FLYING.iterator(); it.hasNext(); ) {
         Flying f = it.next();
         Villager v = f.to;
         long now = v.level().getGameTime();
         if (!f.item.isAlive() || !v.isAlive() || now > f.until) {
            it.remove();
            if (f.item.isAlive()) {
               // not taken: anyone's again
               f.item.setPickUpDelay(10);
            }

            continue;
         }

         Vec3 chest = v.position().add(0.0, v.getBbHeight() * 0.5, 0.0);
         double flat = Math.hypot(f.item.getX() - v.getX(), f.item.getZ() - v.getZ());
         boolean reach = f.item.onGround() && flat < 3.0 && Math.abs(f.item.getY() - v.getY()) < 2.0;
         if (f.item.position().distanceTo(chest) < CATCH || reach) {
            it.remove();
            ItemStack stack = f.item.getItem().copy();
            f.item.discard();
            take(v, stack, f.from, f.giver);
         } else if (f.item.onGround() && now % 10L == 0L && !v.isTrading()) {
            // it landed short: they go to it
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(f.item.position(), 0.6F, 0));
         }
      }

      for (Iterator<Map.Entry<Villager, Held>> it = HELD.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<Villager, Held> e = it.next();
         Villager v = e.getKey();
         Held h = e.getValue();
         long now = v.level().getGameTime();
         if (!v.isAlive()) {
            it.remove();
            continue;
         }

         if (h.kind == Kind.FOOD && now % 6L == 0L && v.level() instanceof ServerLevel level) {
            // munching
            Vec3 mouth = v.getEyePosition().add(v.getLookAngle().scale(0.3)).add(0.0, -0.15, 0.0);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, h.stack.getItem()), mouth.x, mouth.y, mouth.z, 3, 0.05, 0.05, 0.05, 0.05);
            if (now % 12L == 0L) {
               v.playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 0.9F + v.getRandom().nextFloat() * 0.2F);
            }
         }

         if (now < h.until) {
            // (kept in hand: the game's showing its wares to a player looking at it would take it away)
            if (h.kind != Kind.ROTTEN && v.getMainHandItem() != h.stack) {
               v.setItemSlot(EquipmentSlot.MAINHAND, h.stack);
            }

            continue;
         }

         it.remove();
         v.setItemSlot(EquipmentSlot.MAINHAND, h.before);
         if (h.kind == Kind.FOOD) {
            v.playSound(SoundEvents.PLAYER_BURP, 0.5F, 1.0F);
         } else if (h.kind != Kind.ROTTEN) {
            // pocketed (or, pockets full, set down)
            ItemStack left = v.getInventory().addItem(h.stack);
            if (!left.isEmpty() && v.level() instanceof ServerLevel level) {
               v.spawnAtLocation(level, left);
            }
         }
      }
   }

   static Kind kind(ItemStack s) {
      if (s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.POISONOUS_POTATO)) {
         return Kind.ROTTEN;
      }

      if (s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.SMALL_FLOWERS)) {
         return Kind.FLOWER;
      }

      if (s.is(Items.EMERALD) || s.is(Items.DIAMOND) || s.is(Items.GOLD_INGOT)) {
         return Kind.TREASURE;
      }

      return s.has(net.minecraft.core.component.DataComponents.FOOD) ? Kind.FOOD : Kind.OTHER;
   }

   /** {@code v} takes {@code stack} from {@code from}: holds it up, says so, takes it to heart. */
   static void take(Villager v, ItemStack stack, String from, @Nullable ServerPlayer giver) {
      long now = v.level().getGameTime();
      Kind kind = kind(stack);
      ItemStack before = v.getItemBySlot(EquipmentSlot.MAINHAND).copy();
      Held old = HELD.remove(v);
      if (old != null) {
         // (what they held from before goes into their pockets)
         v.getInventory().addItem(old.stack);
         before = old.before;
      }

      v.setItemSlot(EquipmentSlot.MAINHAND, stack);
      // looking at it in their hands
      v.getBrain().setMemoryWithExpiry(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(v.position().add(v.getLookAngle().scale(0.6)).add(0.0, 0.6, 0.0)), 30L);
      long hold = switch (kind) {
         case FOOD -> 70L;
         case FLOWER -> 140L;
         case ROTTEN -> 25L;
         default -> 60L;
      };
      HELD.put(v, new Held(stack, before, now + hold, kind));
      boolean hungry = kind == Kind.FOOD && Meals.hungry(v);
      if (kind == Kind.FOOD) {
         Meals.fed(v, from);
      }

      String line = hungry ? Meals.pick(v.getRandom(), "Oh, thank you! I haven't eaten all day.", "Food! You're a lifesaver, " + from + ".",
         "Bless you. I was starving.") : react(v, kind, from, giver);
      if (kind == Kind.ROTTEN && v.level() instanceof ServerLevel level) {
         // thrown back down
         ItemEntity away = v.spawnAtLocation(level, stack.copy());
         if (away != null) {
            away.setDeltaMovement(v.getLookAngle().scale(-0.25).add(0.0, 0.25, 0.0));
            away.setPickUpDelay(40);
         }

         HELD.put(v, new Held(ItemStack.EMPTY, before, now + 5L, Kind.ROTTEN));
         v.setItemSlot(EquipmentSlot.MAINHAND, before);
      }

      ChatTalk.say(v, line);
      ChatTalk.remember(v, giver, "(hands you " + stack.getHoverName().getString() + ")", line);
   }

   /** How a gift is taken to heart (warmth, prices now and then, particles, its mood); what they say to it. */
   static String react(Villager v, Kind kind, String from, @Nullable ServerPlayer giver) {
      var r = v.getRandom();
      long now = v.level().getGameTime();
      float warmth;
      String answer;
      switch (kind) {
         case ROTTEN -> {
            warmth = -0.05F;
            answer = ChatTalk.pick(r, "Ew! What is this?!", "Is this a joke? Disgusting!", "I'm not eating that!");
            v.setUnhappyCounter(40);
         }
         case FLOWER -> {
            warmth = 0.15F;
            answer = ChatTalk.pick(r, "Flowers! For me? How lovely!", "Oh, they're beautiful! Thank you!", "Flowers! You've made my day!");
         }
         case TREASURE -> {
            warmth = 0.12F;
            answer = ChatTalk.pick(r, "Oh my! That's very generous!", "For me? You're too kind!", "I'll treasure it!");
         }
         case FOOD -> {
            warmth = 0.08F;
            answer = ChatTalk.pick(r, "Thank you, I was getting hungry!", "Oh, a snack! Thanks!", "Mmm, delicious. You're a good one.");
         }
         default -> {
            warmth = 0.03F;
            answer = ChatTalk.pick(r, "Oh, thank you. ...What is it?", "Um... thanks? I'll find a use for it.", "How... thoughtful.");
         }
      }

      Life life = Life.of(v);
      if (giver != null) {
         var mind = People.mind(v);
         mind.knowledge().feel(mind, giver, 0.0F, 0.0F);
         Representation known = mind.knowledge().get(giver.getUUID());
         if (known != null) {
            known.befriend(warmth);
         }

         if (warmth > 0.05F && !life.within(Life.PRAISED, 1200L, now)) {
            v.getGossips().add(giver.getUUID(), GossipType.MINOR_POSITIVE, warmth > 0.1F ? 5 : 3);
         }
      }

      if (warmth > 0.05F) {
         v.level().broadcastEntityEvent(v, (byte)14);
         life.note(Life.PRAISED, from, now);
      } else if (warmth < 0.0F) {
         v.level().broadcastEntityEvent(v, (byte)13);
         life.note(Life.INSULTED, from, now);
      }

      return answer;
   }
}
