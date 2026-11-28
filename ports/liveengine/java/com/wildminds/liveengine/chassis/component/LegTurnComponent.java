package com.wildminds.liveengine.chassis.component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.core.limb.LegTurn;
import com.wildminds.liveengine.body.anim.binding.AnimationBindingLoader;
import com.wildminds.liveengine.chassis.FaunaBase;

public class LegTurnComponent implements IFaunaComponent {
   private FaunaBase body;
   private List<LegTurn.Leg> resolvedFrom;
   private LegTurn turn = new LegTurn(List.of());
   private final Map<String, float[]> written = new HashMap<>();

   public float[] writtenOn(String bone) {
      return this.written.computeIfAbsent(bone, b -> new float[]{Float.NaN, Float.NaN, Float.NaN, 0.0F, 0.0F, 0.0F});
   }

   @Override
   public void onAttach(FaunaBase host) {
      this.body = host;
   }

   private void resolve() {
      List<LegTurn.Leg> legs = AnimationBindingLoader.get(this.body.animBindingKey()).steps.turn;
      if (legs != this.resolvedFrom) {
         this.resolvedFrom = legs;
         this.turn = new LegTurn(legs);
      }
   }

   @Override
   public void clientTick() {
      FaunaFlightRotationComponent rotComp = this.body.componentRegistry.get(FaunaFlightRotationComponent.class);
      if (rotComp != null) {
         this.resolve();
         if (!this.turn.legs().isEmpty()) {
            Vec3 omega = rotComp.getLocalOmegaAtLag(0, 0.0F);
            this.turn.step(omega.x, omega.y, omega.z, !this.body.isFlying());
         }
      }
   }

   public LegTurn turn() {
      return this.turn;
   }

   public List<LegTurn.Leg> legs() {
      return this.turn.legs();
   }

   public double[] bend(int i, float partialTick, double[] out) {
      return this.turn.bend(i, partialTick, out);
   }

   @Override
   public void save(CompoundTag tag) {
   }

   @Override
   public void load(CompoundTag tag) {
   }
}
