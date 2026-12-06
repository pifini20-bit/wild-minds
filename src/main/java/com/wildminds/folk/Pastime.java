package com.wildminds.folk;

import com.google.common.collect.ImmutableMap;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How the Wild Folk spend an idle hour, each as its personality leans: they sit a while on a bench or a step, read a
 * book (by a bookshelf, if there is one), go for a jog, do their squats, stand and gaze at the view, or go to one of the
 * landmarks about them and pass the time there as the place calls for (read at the library, sit at the cafe, gaze in the
 * park), saying what they think of it.
 */
public final class Pastime extends Behavior<Villager> {
   enum What { SIT, READ, JOG, EXERCISE, GAZE, VISIT }

   /** How often (in ticks idle, on average) one of them takes up a pastime. */
   static final int EVERY = 500;
   static final String SEAT = "wildminds_seat";
   private @Nullable What what;
   private @Nullable BlockPos to;
   private Landmarks.@Nullable Landmark visiting;
   private @Nullable ArmorStand seat;
   private ItemStack held = ItemStack.EMPTY;
   private int doing;
   private boolean there;
   private Vec3 from = Vec3.ZERO;
   private boolean back;

   public Pastime() {
      super(ImmutableMap.of(), 200, 1200);
   }

   static boolean free(Villager v) {
      return com.wildminds.Config.get.folk.pastimes && v instanceof WildFolk && v.isAlive() && !v.isBaby() && !v.isSleeping() && !v.isTrading() && !v.isPassenger()
         && v.getBrain().isActive(Activity.IDLE) && !v.getBrain().isActive(Activity.PANIC) && !com.wildminds.villager.ChatTalk.following(v);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      if (!free(v) || v.getRandom().nextInt(EVERY) != 0) {
         return false;
      }

      this.what = this.choose(level, v);
      return this.what != null;
   }

   /** What to do: weighed by personality (and trade); and only what can be done here. */
   private @Nullable What choose(ServerLevel level, Villager v) {
      Personality p = Personality.of(v);
      List<What> options = new ArrayList<>();
      List<Integer> weights = new ArrayList<>();
      add(options, weights, What.SIT, p == Personality.ELEGANT || p == Personality.NIGHT_OWL ? 4 : 2);
      add(options, weights, What.READ, p == Personality.DREAMY || p == Personality.ELEGANT ? 4 : job(v, "librarian", "cleric", "cartographer") ? 4 : 1);
      add(options, weights, What.JOG, p == Personality.ENERGETIC ? 5 : p == Personality.TOUGH || p == Personality.SUNNY ? 2 : 1);
      add(options, weights, What.EXERCISE, p == Personality.TOUGH ? 5 : p == Personality.ENERGETIC || job(v, "champion") ? 3 : 0);
      add(options, weights, What.GAZE, p == Personality.DREAMY || p == Personality.NIGHT_OWL ? 4 : 2);
      List<Landmarks.Landmark> marks = Landmarks.near(level, v.blockPosition(), 48.0);
      add(options, weights, What.VISIT, marks.isEmpty() ? 0 : 5);
      int total = weights.stream().mapToInt(Integer::intValue).sum();
      int roll = v.getRandom().nextInt(Math.max(1, total));
      for (int i = 0; i < options.size(); i++) {
         roll -= weights.get(i);
         if (roll < 0) {
            What w = options.get(i);
            return switch (w) {
               case SIT -> (this.to = seatNear(level, v.blockPosition(), 10)) != null ? w : null;
               case READ -> {
                  this.to = near(level, v.blockPosition(), 10, s -> s.is(Blocks.BOOKSHELF) || s.is(Blocks.LECTERN) || s.is(Blocks.CHISELED_BOOKSHELF));
                  yield w;
               }
               case JOG -> {
                  Vec3 far = LandRandomPos.getPos(v, 16, 4);
                  this.to = far == null ? null : BlockPos.containing(far);
                  yield this.to != null ? w : null;
               }
               case EXERCISE -> {
                  this.to = null;
                  yield w;
               }
               case GAZE -> (this.to = viewNear(level, v)) != null ? w : null;
               case VISIT -> {
                  this.visiting = marks.get(v.getRandom().nextInt(Math.min(3, marks.size())));
                  this.to = this.visiting.pos();
                  yield w;
               }
            };
         }
      }

      return null;
   }

   private static void add(List<What> options, List<Integer> weights, What w, int weight) {
      if (weight > 0) {
         options.add(w);
         weights.add(weight);
      }
   }

   static boolean job(Villager v, String... trades) {
      String job = v.getVillagerData().profession().unwrapKey().map(k -> k.identifier().getPath()).orElse("none");
      for (String t : trades) {
         if (t.equals(job)) {
            return true;
         }
      }

      return false;
   }

   @Override
   protected void start(ServerLevel level, Villager v, long time) {
      this.doing = 0;
      this.there = this.to == null;
      this.back = false;
      this.from = v.position();
      if (this.what == What.VISIT && this.visiting != null) {
         // at a place, they do what it is for
         this.what = switch (this.visiting.kind()) {
            case LIBRARY, GALLERY -> What.READ;
            case CAFE, TAVERN, BAKERY, HOME -> What.SIT;
            case ARMORY -> What.EXERCISE;
            case PARK, GARDEN, VIEWPOINT, MONUMENT, BEACH -> What.GAZE;
            default -> What.GAZE;
         };
         this.to = this.what == What.SIT ? java.util.Objects.requireNonNullElse(seatNear(level, this.visiting.pos(), 6), this.visiting.pos())
            : this.visiting.pos();
         if (this.what == What.SIT && seatNear(level, this.visiting.pos(), 6) == null) {
            this.what = What.GAZE;
         }

         this.there = false;
      }

      if (this.to != null) {
         float speed = this.what == What.JOG ? 0.75F : 0.5F;
         v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(this.to, speed, this.what == What.SIT ? 0 : 2));
      }
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      return v.isAlive() && !v.isSleeping() && !v.isTrading() && !v.getBrain().isActive(Activity.PANIC) && v.getBrain().isActive(Activity.IDLE)
         && this.doing < this.length(v) && !com.wildminds.villager.ChatTalk.following(v);
   }

   private int length(Villager v) {
      return switch (this.what == null ? What.GAZE : this.what) {
         case SIT -> 400;
         case READ -> 360;
         case JOG -> 600;
         case EXERCISE -> 160;
         case GAZE -> 200;
         case VISIT -> 300;
      };
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      if (!this.there) {
         // on the way (if it can't get there in a while, it does it where it is)
         if (this.to != null && (v.blockPosition().closerThan(this.to, this.what == What.SIT ? 1.5 : 3.0) || time % 20 == 0 && v.getNavigation().isDone()
            && !v.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET))) {
            this.arrive(level, v);
         }

         if (this.what != What.JOG) {
            return;
         }
      }

      this.doing++;
      switch (this.what == null ? What.GAZE : this.what) {
         case EXERCISE -> {
            // squats: down and up
            v.setPose(this.doing / 10 % 2 == 0 ? Pose.CROUCHING : Pose.STANDING);
            if (this.doing == 40) {
               say(v, "One... two... three...", "Feel the burn!", "Squats! Every day!", "Hup! Hup!");
            }
         }
         case JOG -> {
            if (this.there && !this.back) {
               this.back = true;
               v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(BlockPos.containing(this.from), 0.75F, 1));
            }

            if (this.doing == 60) {
               say(v, "Keep it up!", "Huff... huff...", "Nothing like a good run!", "Race you!");
            }
         }
         case READ -> {
            v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(v.blockPosition().relative(v.getDirection(), 2).below()));
            if (this.doing == 100) {
               say(v, "Hmm, fascinating...", "Just one more chapter.", "Oh! I didn't see that coming.", "What a story.");
            }
         }
         case GAZE -> {
            if (this.doing == 1) {
               long t = level.getOverworldClockTime() % 24000L;
               boolean dusk = t > 11500L && t < 13500L;
               if (this.visiting != null) {
                  sayAbout(v, this.visiting);
               } else if (dusk) {
                  say(v, "What a sunset.", "Look at that sky.", "The day's going out like a candle.");
               } else {
                  say(v, "What a view.", "Breathtaking.", "I could stand here all day.", "Isn't it beautiful?");
               }
            }
         }
         case SIT -> {
            if (this.doing == 80) {
               if (this.visiting != null) {
                  sayAbout(v, this.visiting);
               } else {
                  say(v, "Ahh, it's nice to sit.", "My feet thank me.", "Just resting my eyes.", "This is the life.");
               }
            }
         }
         default -> {
         }
      }
   }

   private void arrive(ServerLevel level, Villager v) {
      this.there = true;
      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      if (this.what == What.SIT && this.to != null) {
         this.seat = sit(level, v, this.to);
      } else if (this.what == What.READ) {
         this.held = v.getItemBySlot(EquipmentSlot.MAINHAND).copy();
         v.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOOK));
      } else if (this.what == What.GAZE) {
         Vec3 look = v.getEyePosition().add(v.getLookAngle().multiply(16.0, 0.0, 16.0));
         v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(BlockPos.containing(look)));
      }
   }

   @Override
   protected void stop(ServerLevel level, Villager v, long time) {
      if (this.seat != null) {
         v.stopRiding();
         this.seat.discard();
         this.seat = null;
      }

      if (this.what == What.READ && v.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.BOOK)) {
         v.setItemSlot(EquipmentSlot.MAINHAND, this.held);
      }

      if (v.getPose() == Pose.CROUCHING) {
         v.setPose(Pose.STANDING);
      }

      this.held = ItemStack.EMPTY;
      this.what = null;
      this.visiting = null;
      this.to = null;
   }

   // ---- what they say

   static void say(Villager v, String... lines) {
      String line = lines[v.getRandom().nextInt(lines.length)];
      Speech.say(v, Net.SPEECH, Component.literal(line), 60 + line.length() * 2);
   }

   static void sayAbout(Villager v, Landmarks.Landmark l) {
      String n = l.name();
      Personality p = Personality.of(v);
      String line = switch (l.kind()) {
         case CAFE -> pick(v, "Nothing beats a cup at " + n + ".", "I could spend all day at " + n + ".", "Oh, " + n + "! My favourite spot.");
         case TAVERN -> pick(v, "A drink at " + n + "? Don't mind if I do.", n + " is the heart of this place.", "Good company at " + n + " tonight.");
         case BAKERY -> pick(v, "Smell that? Fresh bread at " + n + "!", "I'm getting a pie from " + n + ".");
         case LIBRARY -> pick(v, "So many books at " + n + ".", "Shh... this is " + n + ".", "I'll read here a while.");
         case PARK, GARDEN -> pick(v, n + " is lovely this time of day.", "Look at the flowers in " + n + "!", "I love a walk through " + n + ".");
         case VIEWPOINT, BEACH -> pick(v, "The view from " + n + "...", "You can see for miles from " + n + ".", "I come to " + n + " to think.");
         case MONUMENT -> pick(v, "Have you seen " + n + "? Magnificent.", "They say " + n + " has a story.");
         case ARMORY -> pick(v, "Training at " + n + ". Got to stay sharp.", "Nice steel at " + n + ".");
         case HOSPITAL -> pick(v, "Glad we have " + n + ".", "I hope nobody needs " + n + " today.");
         case MARKET -> pick(v, "What's new at " + n + "?", "Bargains at " + n + "!");
         default -> pick(v, "I like " + n + ".", "Ah, " + n + ".", n + ". Good place.");
      };
      if (p == Personality.ELEGANT && v.getRandom().nextBoolean()) {
         line = line + " Simply divine.";
      } else if (p == Personality.ENERGETIC && v.getRandom().nextBoolean()) {
         line = line + " Woo!";
      }

      Speech.say(v, Net.SPEECH, Component.literal(line), 80 + line.length() * 2);
   }

   public static String pick(Villager v, String... lines) {
      return lines[v.getRandom().nextInt(lines.length)];
   }

   // ---- where

   /** A step or a bottom slab with room above, near {@code at}, or null. */
   static @Nullable BlockPos seatNear(ServerLevel level, BlockPos at, int r) {
      return near(level, at, r, s -> s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == Half.BOTTOM
         || s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == SlabType.BOTTOM);
   }

   private static @Nullable BlockPos near(ServerLevel level, BlockPos at, int r, java.util.function.Predicate<BlockState> is) {
      BlockPos best = null;
      double bestD = Double.MAX_VALUE;
      for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -2, -r), at.offset(r, 2, r))) {
         if (is.test(level.getBlockState(p)) && level.getBlockState(p.above()).isAir() && level.getBlockState(p.above(2)).isAir()) {
            double d = p.distSqr(at);
            if (d < bestD) {
               bestD = d;
               best = p.immutable();
            }
         }
      }

      return best;
   }

   /** A spot with a view: the highest open ground about it (or the water's edge). */
   private static @Nullable BlockPos viewNear(ServerLevel level, Villager v) {
      BlockPos best = null;
      int bestY = v.getBlockY();
      for (int i = 0; i < 12; i++) {
         Vec3 p = LandRandomPos.getPos(v, 14, 6);
         if (p == null) {
            continue;
         }

         BlockPos b = BlockPos.containing(p);
         boolean water = level.getFluidState(b.below().north(2)).is(net.minecraft.tags.FluidTags.WATER);
         if (b.getY() > bestY || water && best == null) {
            bestY = b.getY();
            best = b;
         }
      }

      return best != null ? best : v.blockPosition();
   }

   /** Sits {@code v} on the step or slab at {@code pos}: on an unseen seat, taken away again when it gets up. */
   static @Nullable ArmorStand sit(ServerLevel level, Villager v, BlockPos pos) {
      ArmorStand seat = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.TRIGGERED);
      if (seat == null) {
         return null;
      }

      seat.setInvisible(true);
      seat.setNoGravity(true);
      seat.setInvulnerable(true);
      seat.setSilent(true);
      seat.addTag(SEAT);
      ((com.wildminds.mixin.ArmorStandAccessor)seat).wildminds$setMarker(true);
      seat.snapTo(pos.getX() + 0.5, pos.getY() + 0.5 - 0.6, pos.getZ() + 0.5, v.getYRot(), 0.0F);
      level.addFreshEntity(seat);
      if (!v.startRiding(seat, true, false)) {
         seat.discard();
         return null;
      }

      return seat;
   }

   /** A seat no one sits on (left from before the world was saved): taken away. */
   public static void loaded(net.minecraft.world.entity.Entity e) {
      if (e instanceof ArmorStand a && a.entityTags().contains(SEAT) && a.getPassengers().isEmpty()) {
         a.discard();
      }
   }

   static String name(Villager v) {
      return Names.of(v);
   }
}
