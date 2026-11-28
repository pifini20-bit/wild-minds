package com.wildminds.liveengine.chassis.component;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import com.wildminds.liveengine.chassis.FaunaBase;

public class LeadComponent implements IFaunaComponent {
   private static final double SLACK = 6.0;
   private FaunaBase body;

   @Override
   public void onAttach(FaunaBase host) {
      this.body = host;
   }

   @Override
   public void serverTick() {
      Entity holder = this.body.getLeashHolder();
      if (holder != null && !(this.body.distanceTo(holder) <= 6.0)) {
         this.body
            .level()
            .playSound(null, this.body.getX(), this.body.getY(), this.body.getZ(), SoundEvents.LEASH_KNOT_BREAK, this.body.getSoundSource(), 1.0F, 1.0F);
         this.body.dropLeash(true, true);
      }
   }
}
