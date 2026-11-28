package com.wildminds.liveengine.chassis.component;

import net.minecraft.world.entity.player.Player;
import com.wildminds.liveengine.body.physics.PhysicsSheet;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.compat.Modifiers;

public class FinComponent implements IFaunaComponent {
   public static final String FINS = "fins";
   private FaunaBase body;
   private boolean applied;

   @Override
   public void onAttach(FaunaBase host) {
      this.body = host;
   }

   public static boolean split(FaunaBase body) {
      return body.componentRegistry.get(FinComponent.class) != null && body.<Boolean>getData(FaunaBase.DATA_FINS);
   }

   public void hold(Player rider, boolean on) {
      if (this.body.getControllingPassenger() == rider) {
         Integer level = this.body.species().drives().gates().get("fins");
         this.body
            .setData(FaunaBase.DATA_FINS, on && level != null && this.body.isTame() && this.body.isFlying() && this.body.bondLevel(rider.getUUID()) >= level);
      }
   }

   @Override
   public void serverTick() {
      if (this.body.<Boolean>getData(FaunaBase.DATA_FINS) && (!this.body.isFlying() || !(this.body.getControllingPassenger() instanceof Player))) {
         this.body.setData(FaunaBase.DATA_FINS, false);
      }

      this.apply();
   }

   @Override
   public void clientTick() {
      this.apply();
   }

   private void apply() {
      boolean on = this.body.<Boolean>getData(FaunaBase.DATA_FINS);
      if (on != this.applied) {
         Modifiers.scaleFlyingSpeed(this.body, "fins", PhysicsSheet.of(this.body).fins().speed(), on);
         this.applied = on;
      }
   }
}
