package com.wildminds.liveengine.fauna.nature;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import com.wildminds.liveengine.fauna.behavior.Loaf;
import com.wildminds.liveengine.fauna.drive.DriveContext;
import com.wildminds.liveengine.fauna.drive.LoafDrive;
import com.wildminds.liveengine.fauna.know.Chests;

public final class LoafHandoff implements Handoff {
   private final Loaf loaf;
   @Nullable
   private BlockPos incumbent;

   public LoafHandoff(Loaf loaf) {
      this.loaf = loaf;
   }

   @Override
   public void brief(HandoffContext ctx) {
      DriveContext drives = ctx.drives();
      Chests.Chest best = LoafDrive.bestChest(drives, this.incumbent);
      this.incumbent = best == null ? null : best.at();
      this.loaf.sitOn(this.incumbent, best == null ? null : drives.whereIs(best.opener()));
   }

   @Override
   public void debrief(HandoffContext ctx) {
      boolean gaveUp = this.loaf.takeGaveUp() || ctx.routeFailed();
      BlockPos at = this.incumbent;
      if (at != null && gaveUp) {
         ctx.knowledge().faculty(Chests.class).ifPresent(chests -> chests.forget(at));
         this.incumbent = null;
      }
   }
}
