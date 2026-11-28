package com.wildminds.liveengine.fauna.drive;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.fauna.know.Bend;
import com.wildminds.liveengine.fauna.know.Manner;
import com.wildminds.liveengine.fauna.know.Representation;

public final class EnmityDrive implements Drive {
   public static final String ID = "enmity";

   @Override
   public String id() {
      return "enmity";
   }

   @Override
   public boolean occupies(DriveContext context) {
      return true;
   }

   @Override
   public String store() {
      return null;
   }

   @Override
   public boolean satiates() {
      return false;
   }

   @Override
   public float score(DriveContext context) {
      Representation worst = worstEnemy(context, null);
      if (worst == null) {
         return 0.0F;
      } else {
         float menace = menace(context, worst);
         return menace <= 0.0F ? 0.0F : BidShape.felt(menace * (1.0F - context.calm(worst.id())), theta(context));
      }
   }

   public static float theta(DriveContext context) {
      return SurvivalTuning.ENMITY_THETA.at(context.courage());
   }

   @Nullable
   public static Representation worstEnemy(DriveContext context, @Nullable Representation current) {
      return Election.elect(context, current, rep -> menace(context, rep));
   }

   @Override
   public boolean needsASubject() {
      return true;
   }

   public static float menace(DriveContext context, Representation rep) {
      return menace(context, rep, 1.0F);
   }

   public static float menace(DriveContext context, Representation rep, float shadeShare) {
      return menace(context, rep, shadeShare, quarrel(rep));
   }

   public static float bristle(DriveContext context, Representation rep, float shadeShare) {
      return menace(context, rep, shadeShare, rep.anger());
   }

   @Nullable
   public static Representation worstBristling(DriveContext context) {
      return Election.elect(context, null, rep -> bristle(context, rep, 1.0F));
   }

   private static float quarrel(Representation rep) {
      float rest = Math.max(rep.anger() - rep.heat(), 0.0F);
      float press = Math.max(rep.crowding(), Manner.pressureFactor(rep.manner()));
      return rep.heat() + rest * Mth.clamp(press, 0.0F, 1.0F) * (1.0F - Mth.clamp(rep.word(), 0.0F, 1.0F));
   }

   private static float menace(DriveContext context, Representation rep, float shadeShare, float anger) {
      if (!rep.ritual() && !(anger <= 0.0F)) {
         float intensity = anger * rep.angerShare() * Bend.condition(context.healthFraction());
         float presence = Mth.clamp(rep.presence(), 0.0F, 1.0F);
         if (presence <= 0.0F) {
            return 0.0F;
         } else {
            float gate = rep.unreachableAt(context.age(), 200) ? 0.25F : 1.0F;
            double gap = context.estimate(rep).distanceTo(context.position());
            float nearness = Nearness.discount(gap, 48.0, 0.25F);
            float shade = 1.0F - Mth.clamp(rep.offering(), 0.0F, 1.0F) * Mth.clamp(shadeShare, 0.0F, 1.0F);
            return Mth.clamp(intensity * presence * gate * nearness * shade, 0.0F, 1.0F);
         }
      } else {
         return 0.0F;
      }
   }

   public static List<Representation> enemies(DriveContext context) {
      List<Representation> out = new ArrayList<>();

      for (Representation rep : context.known()) {
         if (menace(context, rep) > 0.0F) {
            out.add(rep);
         }
      }

      return out;
   }
}
