package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.Order;
import com.wildminds.liveengine.fauna.behavior.Rest;
import com.wildminds.liveengine.fauna.drive.DriveContext;
import com.wildminds.liveengine.fauna.drive.PackDrive;
import com.wildminds.liveengine.fauna.drive.RestDrive;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Crowding;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.maneuver.Ground;

public final class RestHandoff implements Handoff {
   private final Rest rest;

   public RestHandoff(Rest rest) {
      this.rest = rest;
   }

   @Override
   public void brief(HandoffContext ctx) {
      Knowledge knowledge = ctx.knowledge();
      AnimalHandle handle = ctx.handle();
      long age = ctx.age();
      if (knowledge.bed() == null) {
         knowledge.searchBed(handle, age);
      }

      boolean staying = Halter.of(handle).order() == Order.STAY;
      this.rest.bedDownAt(staying ? null : knowledge.bed(), Ground.arrivalTolerance(handle));
      DriveContext drives = ctx.drives();
      this.rest
         .huddleBy(
            staying ? null : PackDrive.centroid(drives),
            Crowding.huddle(handle.bounds().getXsize(), drives.trait(Trait.SYMPATHY), drives.trait(Trait.NERVOUSNESS))
         );
      this.rest.overcome(RestDrive.overcome(drives));
      if (this.rest.wantsConfirmation(handle)) {
         knowledge.confirmBed(handle, age);
         this.rest.confirmed();
         this.rest.bedDownAt(knowledge.bed(), Ground.arrivalTolerance(handle));
      }
   }
}
