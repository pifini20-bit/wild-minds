package com.wildminds.liveengine.fauna.drive;

public final class RescueDrive implements Drive {
   public static final String ID = "rescue";

   @Override
   public String id() {
      return "rescue";
   }

   @Override
   public float score(DriveContext context) {
      return !context.unlocked("rescue") || !context.ownerFalling() && !context.holdsOwner() ? 0.0F : 1.0F;
   }

   @Override
   public boolean instant() {
      return true;
   }

   @Override
   public boolean needsASubject() {
      return true;
   }
}
