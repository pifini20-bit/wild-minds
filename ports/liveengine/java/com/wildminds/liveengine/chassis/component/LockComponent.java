package com.wildminds.liveengine.chassis.component;

import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.melee.IMeleeAttackHandler;
import com.wildminds.liveengine.fauna.drive.EnmityDrive;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;

public class LockComponent implements IFaunaComponent {
   private static final double LOCK_KEEP = 96.0;
   private static final int VIEW_KEEP = 10;
   private static final Vector3f NO_VIEW = new Vector3f();
   private FaunaBase body;
   private boolean viewing;
   private float viewYaw;
   private float viewPitch;
   private int viewTick;

   @Override
   public void onAttach(FaunaBase host) {
      this.body = host;
   }

   @Nullable
   public static Entity targetOf(FaunaBase body) {
      LockComponent lock = body.componentRegistry.get(LockComponent.class);
      return lock == null ? null : lock.focused(FaunaBase.DATA_LOCK_TARGET);
   }

   @Nullable
   public static Entity focusOf(FaunaBase body) {
      LockComponent lock = body.componentRegistry.get(LockComponent.class);
      if (lock == null) {
         return null;
      } else {
         Entity target = lock.focused(FaunaBase.DATA_LOCK_TARGET);
         return target != null ? target : lock.focused(FaunaBase.DATA_GUARD_TARGET);
      }
   }

   @Nullable
   public static float[] viewOf(FaunaBase body) {
      LockComponent lock = body.componentRegistry.get(LockComponent.class);
      if (lock == null) {
         return null;
      } else if (body.level().isClientSide() && !body.liveengine$controlledHere()) {
         org.joml.Vector3fc seen = body.getData(FaunaBase.DATA_RIDER_VIEW);
         return seen.z() > 0.5F ? new float[]{seen.x(), seen.y()} : null;
      } else {
         return lock.fresh() ? new float[]{lock.viewYaw, lock.viewPitch} : null;
      }
   }

   public static Vec3 aimOf(FaunaBase body, Player rider) {
      float[] view = body.getControllingPassenger() == rider ? viewOf(body) : null;
      return view == null ? rider.getViewVector(1.0F) : Vec3.directionFromRotation(view[1], view[0]);
   }

   public void view(Player rider, boolean on, float yaw, float pitch) {
      if (!on || this.body.getControllingPassenger() == rider) {
         this.viewing = on && Float.isFinite(yaw) && Float.isFinite(pitch);
         if (this.viewing) {
            this.viewYaw = Mth.wrapDegrees(yaw);
            this.viewPitch = Mth.clamp(pitch, -90.0F, 90.0F);
            this.viewTick = this.body.tickCount;
         }

         if (!this.body.level().isClientSide()) {
            this.publishView();
         }
      }
   }

   private boolean fresh() {
      return this.viewing && this.body.tickCount - this.viewTick <= 10;
   }

   private void publishView() {
      Vector3f want = this.fresh() ? new Vector3f(this.viewYaw, this.viewPitch, 1.0F) : NO_VIEW;
      if (!this.body.<org.joml.Vector3fc>getData(FaunaBase.DATA_RIDER_VIEW).equals(want)) {
         this.body.setData(FaunaBase.DATA_RIDER_VIEW, new Vector3f(want));
      }
   }

   @Nullable
   private Entity focused(EntityDataAccessor<Integer> slot) {
      int id = this.body.<Integer>getData(slot);
      if (id < 0) {
         return null;
      } else {
         Entity entity = this.body.level().getEntity(id);
         return entity instanceof LivingEntity living && living.isAlive() ? entity : null;
      }
   }

   public void lock(Player rider, int id) {
      if (this.body.getControllingPassenger() == rider) {
         if (id < 0) {
            this.body.setData(FaunaBase.DATA_LOCK_TARGET, -1);
         } else if (this.body.isTame() && this.body.bondLevel(rider.getUUID()) >= SocialBookTuning.LOCK_LEVEL.i()) {
            Entity target = this.body.level().getEntity(id);
            if (target instanceof LivingEntity living && living.isAlive() && target != this.body && target != rider && !(this.body.distanceTo(target) > 96.0)) {
               this.body.setData(FaunaBase.DATA_LOCK_TARGET, id);
               this.body.urge(rider, target, false);
            }
         }
      }
   }

   @Override
   public void serverTick() {
      if (!(this.body.getControllingPassenger() instanceof Player rider)) {
         this.set(FaunaBase.DATA_LOCK_TARGET, -1);
         this.set(FaunaBase.DATA_GUARD_TARGET, -1);
         this.viewing = false;
         this.publishView();
      } else {
         this.publishView();
         if (this.body.<Integer>getData(FaunaBase.DATA_LOCK_TARGET) >= 0) {
            Entity target = this.focused(FaunaBase.DATA_LOCK_TARGET);
            if (target == null || this.body.distanceTo(target) > 96.0) {
               this.set(FaunaBase.DATA_LOCK_TARGET, -1);
            }
         }

         Entity foe = this.foe(rider);
         this.set(FaunaBase.DATA_GUARD_TARGET, foe == null ? -1 : foe.getId());
         IMeleeAttackHandler jaws = this.body.componentRegistry.get(IMeleeAttackHandler.class);
         if (foe != null && jaws != null && jaws.ready()) {
            this.body.strike(foe.getUUID());
         }
      }
   }

   @Nullable
   private Entity foe(Player rider) {
      if (this.body.isTame() && this.body.faunaMind() != null && this.body.bondLevel(rider.getUUID()) >= SocialBookTuning.GUARD_LEVEL.i()) {
         Entity foe = null;
         double best = this.body.strikeRange();

         for (Representation rep : EnmityDrive.enemies(this.body.faunaMind().context())) {
            if (!rep.id().equals(rider.getUUID())) {
               Entity entity = ((ServerLevel)this.body.level()).getEntity(rep.id());
               if (entity instanceof LivingEntity living && living.isAlive()) {
                  double gap = this.body.distanceTo(entity) - entity.getBbWidth() * 0.5;
                  if (gap <= best) {
                     best = gap;
                     foe = entity;
                  }
               }
            }
         }

         return foe;
      } else {
         return null;
      }
   }

   private void set(EntityDataAccessor<Integer> slot, int id) {
      if (this.body.<Integer>getData(slot) != id) {
         this.body.setData(slot, id);
      }
   }
}
