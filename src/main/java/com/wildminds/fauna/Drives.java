package com.wildminds.fauna;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The drives of a wild creature (Dragons Library's fauna.drive, without those of a tamed one: begging, bringing,
 * bucking, commands, friendship with an owner, perching on one, rescue), with the scoring each uses:
 * <ul>
 * <li>threat: fear of what it knows, near (an emergency bid; the timid feel it sooner, the hurt sooner still);</li>
 * <li>enmity: anger at the worst of those it is angry with, near (the brave act on it sooner);</li>
 * <li>space: strangers too close, not feared and not hated (the fierce and unsociable mind it sooner);</li>
 * <li>pack: loneliness for its kin, when they are off (the sociable feel it sooner);</li>
 * <li>play: with one of its kin, when its urge to play has built and it is not tired or uneasy;</li>
 * <li>curious: looking into a stranger it does not know, when curiosity has built (the bold, the calm);</li>
 * <li>rest: fatigue, more at night, when it feels safe;</li>
 * <li>explore: new ground round it, once curiosity has built (the energetic);</li>
 * <li>graze: hunger (sooner when its kin about are grazing: a herd grazes together), when it feels safe;</li>
 * <li>drink: thirst, when it feels safe and knows of water (not having found any lately);</li>
 * <li>wander: always, a little: what it does when nothing else calls.</li>
 * </ul>
 */
public final class Drives {
   public static final String THREAT = "threat";
   public static final String ENMITY = "enmity";
   public static final String SPACE = "space";
   public static final String PACK = "pack";
   public static final String PLAY = "play";
   public static final String CURIOUS = "curious";
   public static final String REST = "rest";
   public static final String EXPLORE = "explore";
   public static final String WANDER = "wander";
   public static final String GRAZE = "graze";
   public static final String DRINK = "drink";

   private Drives() {
   }

   /** All of them, the order they are listed in when shown. */
   public static List<Drive> wild() {
      return List.of(new Threat(), new Enmity(), new Space(), new Pack(), new Play(), new Curious(), new Rest(), new Graze(), new Drink(), new Explore(),
         new Wander());
   }

   // ---- threat

   /** Fear of one it knows, by how near it is (inside its safe distance, more the nearer). */
   public static float felt(FaunaMind mind, Representation r) {
      float fright = r.fright();
      if (fright <= 0.0F) {
         return 0.0F;
      }

      double safe = mind.safeDistance() * (1.0 + r.alarm * 0.5);
      double gap = r.estimate(mind.age()).distanceTo(mind.body().position());
      return fright * (float)Mth.clamp((safe * 1.5 - gap) / (safe * 0.5), 0.0, 1.0);
   }

   public static float threatStore(FaunaMind mind) {
      float sum = 0.0F;
      for (Representation r : mind.knowledge().all()) {
         sum += felt(mind, r);
      }

      return Mth.clamp(sum + mind.contagion(), 0.0F, 1.0F);
   }

   /** Where the threats are, each with how much it is feared. */
   public static List<Vec3> threatPoints(FaunaMind mind, List<Float> weights) {
      List<Vec3> out = new ArrayList<>();
      for (Representation r : mind.knowledge().all()) {
         float f = felt(mind, r);
         if (f > 0.01F) {
            out.add(r.estimate(mind.age()));
            weights.add(f);
         }
      }

      return out;
   }

   static final class Threat implements Drive {
      @Override
      public String id() {
         return THREAT;
      }

      @Override
      public boolean needsASubject() {
         return true;
      }

      @Override
      public float score(FaunaMind mind) {
         float store = threatStore(mind);
         if (store <= 0.0F) {
            return 0.0F;
         }

         float theta = BidShape.threshold(1.0F - mind.courage(), 0.15F, 0.6F) * BidShape.condition(mind.health());
         return BidShape.feltUrgent(store, theta);
      }

      @Override
      public float settles(FaunaMind mind) {
         return 1.0F + 2.0F * mind.trait(Trait.BRAVERY);
      }
   }

   // ---- enmity

   /** Whether it can fight this one at all: one in creative or spectating is not to be fought. */
   static boolean fightable(FaunaMind mind, Representation r) {
      Entity e = mind.body().level().getEntity(r.entityId);
      return e != null && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
   }

   public static float menace(FaunaMind mind, Representation r) {
      if (r.anger <= 0.0F || r.kin) {
         return 0.0F;
      }

      double gap = r.estimate(mind.age()).distanceTo(mind.body().position());
      float nearness = Mth.lerp((float)Mth.clamp(1.0 - gap / 48.0, 0.0, 1.0), 0.25F, 1.0F);
      return Mth.clamp(r.anger * r.angerShare() * BidShape.condition(mind.health()) * r.find(mind.age()) * nearness, 0.0F, 1.0F);
   }

   public static @Nullable Representation worstEnemy(FaunaMind mind, @Nullable Representation current) {
      return Election.elect(current, mind.knowledge().all(), r -> fightable(mind, r) ? menace(mind, r) : 0.0);
   }

   static final class Enmity implements Drive {
      @Override
      public String id() {
         return ENMITY;
      }

      @Override
      public boolean needsASubject() {
         return true;
      }

      @Override
      public float score(FaunaMind mind) {
         Representation worst = worstEnemy(mind, null);
         if (worst == null) {
            return 0.0F;
         }

         return BidShape.felt(menace(mind, worst), BidShape.threshold(mind.courage(), 0.15F, 0.7F));
      }
   }

   // ---- space

   public static float held(Representation r) {
      if (r.kin || !r.visible || r.anger > 0.3F || r.alarm > 0.4F || r.familiarity > 0.7F) {
         return 0.0F;
      }

      return r.crowding * (1.0F - r.familiarity);
   }

   public static @Nullable Representation worstCrowder(FaunaMind mind) {
      return Election.elect(null, mind.knowledge().all(), r -> held(r));
   }

   static final class Space implements Drive {
      @Override
      public String id() {
         return SPACE;
      }

      @Override
      public float score(FaunaMind mind) {
         float sum = 0.0F;
         for (Representation r : mind.knowledge().all()) {
            sum += held(r);
         }

         if (sum <= 0.0F) {
            return 0.0F;
         }

         float prickly = mind.trait(Trait.AGGRESSION) * 0.5F + (1.0F - mind.trait(Trait.SYMPATHY)) * 0.5F;
         return BidShape.felt(Mth.clamp(sum, 0.0F, 1.0F), BidShape.threshold(prickly, 0.3F, 0.9F));
      }
   }

   // ---- pack

   /** The middle of its kin in sight; null with none. */
   public static @Nullable Vec3 kinCentre(FaunaMind mind) {
      Vec3 sum = Vec3.ZERO;
      int n = 0;
      for (Representation r : mind.knowledge().all()) {
         if (r.kin && r.find(mind.age()) > 0.3F) {
            sum = sum.add(r.estimate(mind.age()));
            n++;
         }
      }

      return n == 0 ? null : sum.scale(1.0 / n);
   }

   static final class Pack implements Drive {
      @Override
      public String id() {
         return PACK;
      }

      @Override
      public String store() {
         return Reservoirs.COMPANY;
      }

      @Override
      public boolean needsASubject() {
         return true;
      }

      @Override
      public float score(FaunaMind mind) {
         Vec3 centre = kinCentre(mind);
         if (centre == null) {
            return 0.0F;
         }

         float pressure = BidShape.beyond(centre.distanceTo(mind.body().position()), mind.flockRadius(), mind.sight());
         float apart = mind.reservoirs().level(Reservoirs.COMPANY);
         return BidShape.felt(apart, BidShape.threshold(mind.trait(Trait.SYMPATHY), 0.2F, 0.8F)) * BidShape.gate(pressure, apart);
      }
   }

   // ---- play

   /** Fear and anger about it now, 0 to 1: what keeps a creature from resting, playing or looking into things. */
   public static float unease(FaunaMind mind) {
      float anger = 0.0F;
      for (Representation r : mind.knowledge().all()) {
         anger = Math.max(anger, menace(mind, r));
      }

      return Mth.clamp(threatStore(mind) + anger, 0.0F, 1.0F);
   }

   public static @Nullable Representation playmate(FaunaMind mind, @Nullable Representation current) {
      return Election.elect(current, mind.knowledge().all(), r -> r.kin && r.visible && r.alarm < 0.1F
         ? 1.0 / (1.0 + r.pos.distanceTo(mind.body().position())) : 0.0);
   }

   static final class Play implements Drive {
      @Override
      public String id() {
         return PLAY;
      }

      @Override
      public String store() {
         return Reservoirs.PLAY;
      }

      @Override
      public boolean needsASubject() {
         return true;
      }

      @Override
      public float score(FaunaMind mind) {
         if (playmate(mind, null) == null) {
            return 0.0F;
         }

         float need = mind.reservoirs().level(Reservoirs.PLAY);
         float theta = BidShape.threshold(mind.trait(Trait.ENERGY), 0.3F, 0.9F);
         // the young play most
         return BidShape.feltUnder(need, theta, 0.45F) * (1.0F - mind.reservoirs().level(Reservoirs.FATIGUE)) * (1.0F - unease(mind)) * (0.4F + 0.8F * mind.youth());
      }
   }

   // ---- curious

   public static float novelty(FaunaMind mind, Representation r) {
      if (r.kin || !r.visible || r.alarm > 0.25F || r.anger > 0.25F) {
         return 0.0F;
      }

      double gap = r.pos.distanceTo(mind.body().position());
      return (1.0F - r.familiarity) * (float)Mth.clamp(1.0 - gap / mind.sight(), 0.1, 1.0);
   }

   public static @Nullable Representation curiosity(FaunaMind mind, @Nullable Representation current) {
      return Election.elect(current, mind.knowledge().all(), r -> novelty(mind, r));
   }

   static final class Curious implements Drive {
      @Override
      public String id() {
         return CURIOUS;
      }

      @Override
      public String store() {
         return Reservoirs.CURIOSITY;
      }

      @Override
      public boolean needsASubject() {
         return true;
      }

      @Override
      public float score(FaunaMind mind) {
         Representation r = curiosity(mind, null);
         if (r == null) {
            return 0.0F;
         }

         float need = mind.reservoirs().level(Reservoirs.CURIOSITY) * novelty(mind, r);
         float keen = mind.trait(Trait.BRAVERY) * (1.0F - 0.5F * mind.trait(Trait.NERVOUSNESS));
         return BidShape.feltUnder(need, BidShape.threshold(keen, 0.2F, 0.8F), 0.4F) * (1.0F - unease(mind));
      }
   }

   // ---- rest, explore, wander

   static final class Rest implements Drive {
      @Override
      public String id() {
         return REST;
      }

      @Override
      public float score(FaunaMind mind) {
         float debt = mind.reservoirs().level(Reservoirs.FATIGUE);
         if (debt <= 0.0F) {
            return 0.0F;
         }

         float languor = 1.0F - mind.trait(Trait.ENERGY);
         float awake = BidShape.threshold(languor, 0.7F, 0.95F);
         float asleep = BidShape.threshold(languor, 0.2F, 0.4F);
         float theta = mind.resting() ? 0.05F : Mth.lerp(mind.nightness(), awake, asleep);
         return BidShape.felt(debt, theta) * (1.0F - unease(mind));
      }
   }

   /** Whether any of its kin in sight is grazing now. */
   static boolean kinGrazing(FaunaMind mind) {
      for (Representation r : mind.knowledge().all()) {
         if (r.kin && r.visible && r.pos.distanceTo(mind.body().position()) < mind.flockRadius()) {
            FaunaMind km = mind.body().level().getEntity(r.entityId) instanceof net.minecraft.world.entity.LivingEntity e ? FaunaMind.of(e) : null;
            if (km != null && km.holds(GRAZE)) {
               return true;
            }
         }
      }

      return false;
   }

   static final class Graze implements Drive {
      @Override
      public String id() {
         return GRAZE;
      }

      @Override
      public String store() {
         return Reservoirs.HUNGER;
      }

      @Override
      public float score(FaunaMind mind) {
         float hunger = mind.reservoirs().level(Reservoirs.HUNGER);
         if (hunger <= 0.05F) {
            return 0.0F;
         }

         // (seeing its herd grazing, it is soon hungry too)
         float theta = (kinGrazing(mind) ? 0.27F : 0.45F) + 0.15F * mind.nightness();
         return BidShape.felt(hunger, theta) * (1.0F - unease(mind));
      }
   }

   static final class Drink implements Drive {
      @Override
      public String id() {
         return DRINK;
      }

      @Override
      public String store() {
         return Reservoirs.THIRST;
      }

      @Override
      public float score(FaunaMind mind) {
         float thirst = mind.reservoirs().level(Reservoirs.THIRST);
         if (thirst <= 0.05F || mind.age() < mind.dryUntil) {
            return 0.0F;
         }

         return BidShape.felt(thirst, 0.5F) * (1.0F - unease(mind));
      }
   }

   static final class Explore implements Drive {
      @Override
      public String id() {
         return EXPLORE;
      }

      @Override
      public String store() {
         return Reservoirs.CURIOSITY;
      }

      @Override
      public float score(FaunaMind mind) {
         // new ground, once curiosity has built (exploring spends it, as looking into things does)
         float need = mind.reservoirs().level(Reservoirs.CURIOSITY);
         return 0.12F * mind.knowledge().freshGround(mind.body().position()) * mind.trait(Trait.ENERGY) * need * (1.0F - mind.reservoirs().level(Reservoirs.FATIGUE));
      }
   }

   static final class Wander implements Drive {
      @Override
      public String id() {
         return WANDER;
      }

      @Override
      public float score(FaunaMind mind) {
         return 0.05F;
      }
   }
}
