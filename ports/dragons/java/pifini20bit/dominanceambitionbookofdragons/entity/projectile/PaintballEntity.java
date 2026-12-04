package pifini20bit.dominanceambitionbookofdragons.entity.projectile;

import com.wildminds.liveengine.body.part.FaunaPartEntity;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.component.PaintComponent;
import pifini20bit.dominanceambitionbookofdragons.item.ModItems;
import pifini20bit.dominanceambitionbookofdragons.item.custom.PaintballItem;

public class PaintballEntity extends ThrowableItemProjectile {
   private static final byte BURST = 3;
   private static final int BURST_PARTICLES = 10;

   public PaintballEntity(EntityType<? extends PaintballEntity> type, Level level) {
      super(type, level);
   }

   public PaintballEntity(Level level, LivingEntity thrower) {
      super((EntityType)ModEntities.PAINTBALL.get(), thrower, level, new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike) ModItems.PAINTBALL.get()));
   }

   protected Item getDefaultItem() {
      return (Item)ModItems.PAINTBALL.get();
   }

   protected void onHitEntity(EntityHitResult result) {
      super.onHitEntity(result);
      if (!this.level().isClientSide()) {
         Entity hit = result.getEntity();
         if (hit instanceof FaunaPartEntity part) {
            hit = part.getParent();
         }

         if (hit instanceof DragonBase dragon) {
            PaintComponent.of(dragon).paint(this.getItem(), this.getOwner());
         }
      }
   }

   protected void onHit(HitResult result) {
      super.onHit(result);
      if (!this.level().isClientSide()) {
         this.level().broadcastEntityEvent(this, (byte)3);
         this.discard();
      }
   }

   public void handleEntityEvent(byte id) {
      if (id != 3) {
         super.handleEntityEvent(id);
      } else {
         int rgb = PaintballItem.rgb(this.getItem());
         Vector3f colour = new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);

         for (int i = 0; i < 10; i++) {
            this.level()
               .addParticle(
                  new DustParticleOptions(rgb, 1.2F),
                  this.getX(),
                  this.getY(),
                  this.getZ(),
                  (this.random.nextDouble() - 0.5) * 0.2,
                  this.random.nextDouble() * 0.15,
                  (this.random.nextDouble() - 0.5) * 0.2
               );
         }
      }
   }
}
