package com.wildminds.smithing;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A smith's forge: a fire (coal, charcoal, wood, a bucket of lava...) to heat metal for forging by hand. Lay ingots on
 * it (up to eight of a metal make one piece); a lit fire alone brings them only to a dull red, so work the bellows
 * (crouch and use it with an empty hand) to drive it hotter, up to an orange or yellow heat; too long too hot and the
 * metal scales, which costs it quality. Take the piece off with tongs when it is hot enough, and bring it back to
 * reheat it; its work stays with it.
 */
public class Forge extends SmithyEntity {
   /** Ticks of fuel left. */
   int fuel;
   /** How hot the fire is (as a workpiece's heat). */
   float heat;
   long blowing;
   @Nullable Workpiece piece;
   private int scaling;

   public Forge(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.putInt("fuel", this.fuel);
      out.putFloat("heat", this.heat);
      out.storeNullable("piece", Workpiece.CODEC, this.piece);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.fuel = in.getIntOr("fuel", 0);
      this.heat = in.getFloatOr("heat", 0.0F);
      this.piece = in.read("piece", Workpiece.CODEC).orElse(null);
   }

   boolean lit() {
      return this.fuel > 0;
   }

   @Override
   void tick(ServerLevel level) {
      long now = level.getGameTime();
      boolean blown = now < this.blowing;
      if (this.fuel > 0) {
         // (the fire banks, burning slowly, with nothing on it)
         this.fuel -= this.piece != null || blown ? 1 : (now % 4L == 0L ? 1 : 0);
         float target = blown ? 1.05F : 0.6F;
         this.heat += (target - this.heat) * (blown ? 0.015F : 0.01F);
      } else {
         this.heat = Math.max(0.0F, this.heat - 0.004F);
      }

      if (this.piece != null) {
         float h = this.piece.heat();
         float to = h < this.heat ? h + (this.heat - h) * 0.04F : Math.max(this.heat, h - 0.002F);
         this.piece = this.piece.withHeat(to, now);
         if (to > Workpiece.BURNING) {
            // too hot too long: it scales
            if (++this.scaling >= 60) {
               this.scaling = 0;
               this.piece = this.piece.scaled();
               level.playSound(null, this.worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.7F, 0.7F);
               level.sendParticles(ParticleTypes.LAVA, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5,
                  3, 0.15, 0.05, 0.15, 0.0);
            }
         } else {
            this.scaling = 0;
         }

         if (now % 10L == 0L) {
            this.show(level);
            this.setChanged();
         }
      }

      boolean lit = this.fuel > 0;
      BlockState s = this.getBlockState();
      if (s.getValue(SmithyBlock.LIT) != lit) {
         level.setBlock(this.worldPosition, s.setValue(SmithyBlock.LIT, lit), 3);
      }

      if (lit && now % (blown ? 2L : 8L) == 0L) {
         level.sendParticles(blown ? ParticleTypes.FLAME : ParticleTypes.SMOKE, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.05,
            this.worldPosition.getZ() + 0.5, blown ? 3 : 1, 0.2, 0.05, 0.2, 0.01);
      }
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return true;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      long now = level.getGameTime();
      if (stack.getItem() instanceof Tongs) {
         Workpiece held = Tongs.piece(stack);
         if (held == null) {
            if (this.piece == null) {
               tell(player, "smithing.wildminds.forge.nothing");
               return true;
            }

            Tongs.set(stack, this.piece.withHeat(this.piece.heat(), now), now);
            this.piece = null;
            level.playSound(null, this.worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 1.0F);
            this.changed();
            return true;
         }

         if (this.piece == null) {
            this.piece = held.cooled(now);
            Tongs.set(stack, null, now);
            level.playSound(null, this.worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 0.8F);
            tell(player, "smithing.wildminds.forge.reheat");
            this.changed();
            return true;
         }

         if (held.metal().equals(this.piece.metal()) && held.strikes() == 0 && this.piece.strikes() == 0 && held.units() + this.piece.units() <= 8) {
            this.piece = this.piece.withUnits(this.piece.units() + held.units());
            Tongs.set(stack, null, now);
            this.changed();
            return true;
         }

         tell(player, "smithing.wildminds.forge.occupied");
         return true;
      }

      if (stack.is(Items.LAVA_BUCKET)) {
         this.fuel += 20000;
         if (!player.getAbilities().instabuild) {
            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
         }

         level.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
         this.changed();
         return true;
      }

      Molten metal = ingotOf(stack);
      if (metal != null) {
         if (this.piece != null && (!this.piece.metal().equals(metal.id) || this.piece.strikes() > 0 || this.piece.units() >= 8)) {
            tell(player, "smithing.wildminds.forge.occupied");
            return true;
         }

         this.piece = this.piece == null ? Workpiece.of(metal, 1, 0.0F, now) : this.piece.withUnits(this.piece.units() + 1);
         consume(player, stack, 1);
         level.playSound(null, this.worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
         tell(player, Component.translatable("smithing.wildminds.forge.laid", this.piece.units(), metalName(metal)).withStyle(ChatFormatting.GRAY));
         if (!this.lit()) {
            tell(player, Component.translatable("smithing.wildminds.forge.no_fuel").withStyle(ChatFormatting.GOLD));
         }

         this.changed();
         return true;
      }

      if (level.fuelValues().isFuel(stack)) {
         int burn = level.fuelValues().burnDuration(stack);
         if (this.fuel > 64000) {
            tell(player, "smithing.wildminds.forge.fuel_full");
            return true;
         }

         this.fuel += burn;
         consume(player, stack, 1);
         level.playSound(null, this.worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.0F);
         this.changed();
         return true;
      }

      if (stack.isEmpty()) {
         if (player.isShiftKeyDown()) {
            // the bellows
            if (!this.lit()) {
               tell(player, "smithing.wildminds.forge.no_fuel");
               return true;
            }

            this.blowing = Math.max(this.blowing, now) + 40L;
            this.blowing = Math.min(this.blowing, now + 120L);
            level.playSound(null, this.worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.25F, 0.4F + level.getRandom().nextFloat() * 0.1F);
            level.sendParticles(ParticleTypes.FLAME, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5,
               8, 0.25, 0.1, 0.25, 0.03);
            player.swing(hand, true);
         }

         this.report(player, now);
         return true;
      }

      return false;
   }

   private void report(Player player, long now) {
      Component piece = this.piece == null ? Component.translatable("smithing.wildminds.forge.empty")
         : Component.translatable("smithing.wildminds.forge.piece", this.piece.units(), metalName(this.piece.molten()), Workpiece.glow(this.piece.heat()));
      tell(player, Component.translatable("smithing.wildminds.forge.status", Workpiece.glow(this.heat), this.fuel / 20, piece)
         .withStyle(ChatFormatting.GRAY));
   }

   /** A metal, as named: "iron". */
   static Component metalName(@Nullable Molten m) {
      return m == null ? Component.literal("?") : m.material != null ? m.material.named() : m.named();
   }

   /** The metal {@code s} is an ingot of, if it can be forged. */
   static @Nullable Molten ingotOf(ItemStack s) {
      for (Molten m : Molten.values()) {
         Item ingot = m.ingot();
         if (ingot != null && s.is(ingot) && Workpiece.forgeable(m)) {
            return m;
         }
      }

      return null;
   }

   @Override
   void show(ServerLevel level) {
      Shows.item(level, this.worldPosition, "piece", Forging.look(this.piece, level.getGameTime()), new org.joml.Vector3f(0.0F, 1.02F, 0.0F), 0.55F,
         new org.joml.Quaternionf().rotateX((float)(-Math.PI / 2)).rotateZ(0.3F), this.piece != null && this.piece.heatNow(level.getGameTime()) >= Workpiece.WORKABLE);
   }

   @Override
   void removed(ServerLevel level) {
      Forging.drop(level, this.worldPosition, this.piece);
      this.piece = null;
   }

   /** A forge near a villager smith counts for its heat while it burns. */
   static boolean heat(BlockState s) {
      return Smithy.of(s) == Smithy.FORGE && s.getValue(SmithyBlock.LIT);
   }
}
