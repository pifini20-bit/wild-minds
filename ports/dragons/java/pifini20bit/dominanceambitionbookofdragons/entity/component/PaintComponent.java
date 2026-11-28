package pifini20bit.dominanceambitionbookofdragons.entity.component;

import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.chassis.FaunaBase;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.PaintKinds;
import pifini20bit.dominanceambitionbookofdragons.item.custom.PaintballItem;
import pifini20bit.dominanceambitionbookofdragons.network.Strip;

public class PaintComponent implements Washable {
   private static final int DRIP_TICKS = 6;
   private static final double DRIP_FALL = 0.08;
   private static final String WASHED = "washed";
   private DragonBase dragon;
   @Nullable
   private Identifier kind;
   private long until;
   private int wet;
   private boolean glowing;

   public static PaintComponent of(DragonBase dragon) {
      return (PaintComponent)dragon.componentRegistry.get(PaintComponent.class);
   }

   public void onAttach(FaunaBase host) {
      this.dragon = (DragonBase)host;
   }

   public boolean keeps() {
      if (this.kind == null) {
         return false;
      } else {
         PaintKinds.Kind paint = PaintKinds.get(this.kind);
         return paint == null || paint.keepsFromDespawn();
      }
   }

   public void paint(ItemStack stack, @Nullable Entity by) {
      PaintKinds.Kind paint = PaintKinds.of(stack);
      if (paint != null && stack.getItem() instanceof PaintballItem ball) {
         long var10 = this.dragon.level().getGameTime();
         int rgb = PaintballItem.rgb(stack);
         this.kind = paint.id();
         this.until = var10 + paint.lastsTicks();
         this.wet = 0;
         this.dragon.setPaint(rgb);
         if (paint.glowTicks() > 0) {
            this.dragon.addEffect(new MobEffectInstance(MobEffects.GLOWING, paint.glowTicks(), 0, false, false));
            this.glowing = true;
         }

         this.dragon
            .level()
            .playSound(null, this.dragon.getX(), this.dragon.getY(), this.dragon.getZ(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.NEUTRAL, 1.0F, 1.2F);
         if (paint.tracked() && by instanceof ServerPlayer player && !player.getUUID().equals(this.dragon.getOwnerUUID())) {
            DragonRegistryData registry = this.registry();
            if (registry != null) {
               registry.painted()
                  .painted(
                     this.dragon.getUUID(),
                     this.dragon.getDragonType().name(),
                     rgb,
                     ball.glow(),
                     var10,
                     this.until,
                     player.getUUID(),
                     this.dragon.getX(),
                     this.dragon.getY(),
                     this.dragon.getZ(),
                     this.dimension()
                  );
            }
         }
      }
   }

   public void serverTick() {
      if (this.kind != null) {
         long now = this.dragon.level().getGameTime();
         if (now >= this.until) {
            this.end("worn");
         } else {
            DragonRegistryData registry = this.registry();
            if (registry != null && registry.painted().takenOff(this.dragon.getUUID())) {
               registry.painted().tookOff(this.dragon.getUUID());
               this.clean();
            } else {
               PaintKinds.Kind paint = PaintKinds.get(this.kind);
               if (paint != null && this.washing(paint)) {
                  if (++this.wet >= paint.washTicks()) {
                     this.end("washed");
                     return;
                  }
               } else {
                  this.wet = 0;
               }
            }
         }
      }
   }

   @Override
   public boolean wash(@Nullable Player by) {
      if (this.kind == null) {
         return false;
      } else {
         this.end("washed");
         return true;
      }
   }

   private boolean washing(PaintKinds.Kind paint) {
      return paint.washesInWater() && this.dragon.isInWater() ? true : paint.washesInRain() && this.dragon.isInWaterOrRain() && !this.dragon.isInWater();
   }

   public void clientTick() {
      int rgb = this.dragon.paint();
      if (rgb != -1 && (this.dragon.tickCount + this.dragon.getId()) % 6 == 0) {
         AABB box = this.dragon.getBoundingBox();
         double x = box.minX + this.dragon.getRandom().nextDouble() * box.getXsize();
         double y = box.minY + this.dragon.getRandom().nextDouble() * box.getYsize();
         double z = box.minZ + this.dragon.getRandom().nextDouble() * box.getZsize();
         Vector3f colour = new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
         this.dragon.level().addParticle(new DustParticleOptions(colour, 0.8F), x, y, z, 0.0, -0.08, 0.0);
      }
   }

   public void gone() {
      if (this.kind != null) {
         PaintKinds.Kind paint = PaintKinds.get(this.kind);
         DragonRegistryData registry = this.registry();
         if (registry != null) {
            if (this.dragon.getOwnerUUID() != null) {
               registry.painted().forget(this.dragon.getUUID(), this.dragon.getOwnerUUID());
            }

            registry.painted().ended(this.dragon.getUUID(), "gone", this.dragon.level().getGameTime(), paint == null ? 0L : paint.fadedTicks());
         }

         this.kind = null;
      }
   }

   private void end(String why) {
      PaintKinds.Kind paint = this.kind == null ? null : PaintKinds.get(this.kind);
      DragonRegistryData registry = this.registry();
      if (registry != null) {
         MinecraftServer server = this.dragon.level().getServer();

         for (UUID painter : registry.painted().painters(this.dragon.getUUID())) {
            ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(painter);
            if (player != null) {
               Strip.say(
                  player,
                  Component.translatable(
                     "book.dominanceambitionbookofdragons.strip.paint." + why, new Object[]{Component.translatable(this.dragon.getType().getDescriptionId())}
                  )
               );
            }
         }

         long keep = paint != null && !"washed".equals(why) ? paint.fadedTicks() : 0L;
         registry.painted().ended(this.dragon.getUUID(), why, this.dragon.level().getGameTime(), keep);
      }

      this.clean();
   }

   private void clean() {
      if (this.glowing) {
         this.dragon.removeEffect(MobEffects.GLOWING);
      }

      this.glowing = false;
      this.kind = null;
      this.wet = 0;
      this.dragon.setPaint(-1);
   }

   @Nullable
   private DragonRegistryData registry() {
      MinecraftServer server = this.dragon.level().getServer();
      return server == null ? null : DragonRegistryData.get(server);
   }

   private String dimension() {
      return this.dragon.level().dimension().identifier().toString();
   }

   public void save(CompoundTag tag) {
      int rgb = this.dragon.paint();
      if (this.kind != null && rgb != -1) {
         CompoundTag paint = new CompoundTag();
         paint.putString("Kind", this.kind.toString());
         paint.putLong("Until", this.until);
         paint.putInt("Wet", this.wet);
         paint.putInt("Rgb", rgb);
         paint.putBoolean("Glowing", this.glowing);
         tag.put("Paint", paint);
      }
   }

   public void load(CompoundTag tag) {
      if (tag.contains("Paint")) {
         CompoundTag paint = tag.getCompoundOrEmpty("Paint");
         this.kind = Identifier.tryParse(paint.getStringOr("Kind", ""));
         this.until = paint.getLongOr("Until", 0L);
         this.wet = paint.getIntOr("Wet", 0);
         this.glowing = paint.getBooleanOr("Glowing", false);
         this.dragon.setPaint(this.kind == null ? -1 : paint.getIntOr("Rgb", 0));
      }
   }
}
