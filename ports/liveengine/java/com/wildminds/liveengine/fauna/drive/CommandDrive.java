package com.wildminds.liveengine.fauna.drive;

import com.wildminds.liveengine.fauna.api.Order;

public final class CommandDrive implements Drive {
   public static final String ID = "command";

   @Override
   public String id() {
      return "command";
   }

   @Override
   public boolean needsASubject() {
      return true;
   }

   @Override
   public boolean occupies(DriveContext context) {
      return context.order() == Order.FOLLOW;
   }

   @Override
   public float score(DriveContext context) {
      return context.order() == Order.FREE ? 0.0F : context.listening() * 0.7F;
   }
}
