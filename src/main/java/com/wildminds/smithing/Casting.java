package com.wildminds.smithing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A casting table (a cast on it: molten metal poured in takes its shape; with no cast but an ingot, nugget or part laid
 * on it, molten gold poured round it makes a cast of it) or a casting basin (a block's worth of metal makes a block).
 * Poured full, the metal cools a while, and then the thing is there to take.
 */
public class Casting extends SmithyEntity {
   ItemStack cast = ItemStack.EMPTY;
   ItemStack output = ItemStack.EMPTY;
   @Nullable Molten fluid;
   int amount;
   int needed;
   ItemStack result = ItemStack.EMPTY;
   /** The cast is used up (it was the thing a gold cast is made round). */
   boolean consumes;
   int cool = -1;

   public Casting(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   boolean basin() {
      return this.kind() == Smithy.CASTING_BASIN;
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.store("cast", ItemStack.OPTIONAL_CODEC, this.cast);
      out.store("output", ItemStack.OPTIONAL_CODEC, this.output);
      out.store("result", ItemStack.OPTIONAL_CODEC, this.result);
      out.putString("fluid", this.fluid == null ? "" : this.fluid.id);
      out.putInt("amount", this.amount);
      out.putInt("needed", this.needed);
      out.putBoolean("consumes", this.consumes);
      out.putInt("cool", this.cool);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.cast = in.read("cast", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
      this.output = in.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
      this.result = in.read("result", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
      this.fluid = Molten.of(in.getStringOr("fluid", ""));
      this.amount = in.getIntOr("amount", 0);
      this.needed = in.getIntOr("needed", 0);
      this.consumes = in.getBooleanOr("consumes", false);
      this.cool = in.getIntOr("cool", -1);
   }

   private record Recipe(int needed, ItemStack result, boolean consumes) {
   }

   /** What pouring {@code m} here would make; null if nothing. */
   private @Nullable Recipe recipe(Molten m) {
      if (this.basin()) {
         return m.block() == null ? null : new Recipe(Molten.BLOCK, new ItemStack(m.block()), false);
      }

      if (this.cast.getItem() instanceof CastItem c) {
         ItemStack r = c.takes(m) ? c.result(m) : ItemStack.EMPTY;
         return r.isEmpty() ? null : new Recipe(c.millibuckets(), r, c.single());
      }

      String shape = CastItem.shapeOf(this.cast);
      if (shape != null && m == Molten.GOLD) {
         return new Recipe(2 * Molten.INGOT, new ItemStack(Smithing.cast(shape)), true);
      }

      return null;
   }

   /** Why {@code m} could not be poured here (a key to tell), or null if it could. */
   @Nullable String wouldTake(Molten m) {
      if (!this.output.isEmpty() || this.cool >= 0) {
         return "smithing.wildminds.casting.busy";
      }

      if (this.fluid != null && this.fluid != m) {
         return "smithing.wildminds.casting.other";
      }

      if (!this.basin() && this.cast.isEmpty()) {
         return "smithing.wildminds.casting.no_cast";
      }

      return this.recipe(m) == null ? "smithing.wildminds.casting.cannot" : null;
   }

   /** How much more of {@code m} it takes. */
   int room(Molten m) {
      if (this.wouldTake(m) != null) {
         return 0;
      }

      Recipe r = this.recipe(m);
      return r == null ? 0 : r.needed() - this.amount;
   }

   void pour(ServerLevel level, Molten m, int mb) {
      if (this.fluid == null) {
         Recipe r = this.recipe(m);
         if (r == null) {
            return;
         }

         this.fluid = m;
         this.needed = r.needed();
         this.result = r.result();
         this.consumes = r.consumes();
      }

      this.amount += mb;
      if (this.amount >= this.needed) {
         this.cool = this.fluid.coolTicks(this.needed);
      }

      this.changed();
   }

   @Override
   void tick(ServerLevel level) {
      if (this.cool < 0) {
         return;
      }

      if (this.cool-- > 0) {
         if (this.cool % 6 == 0) {
            level.sendParticles(ParticleTypes.WHITE_SMOKE, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.05,
               this.worldPosition.getZ() + 0.5, 1, 0.2, 0.0, 0.2, 0.01);
         }

         return;
      }

      this.output = this.result;
      this.result = ItemStack.EMPTY;
      if (this.consumes) {
         this.cast = ItemStack.EMPTY;
      }

      this.fluid = null;
      this.amount = 0;
      this.needed = 0;
      this.cool = -1;
      level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
      this.changed();
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return true;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      if (!this.output.isEmpty()) {
         give(player, this.output);
         this.output = ItemStack.EMPTY;
         level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
         this.changed();
         return true;
      }

      if (this.cool >= 0 || this.fluid != null) {
         tell(player, "smithing.wildminds.casting.cooling");
         return true;
      }

      if (this.basin()) {
         tell(player, "smithing.wildminds.casting.basin");
         return true;
      }

      if (stack.isEmpty()) {
         if (!this.cast.isEmpty()) {
            give(player, this.cast);
            this.cast = ItemStack.EMPTY;
            this.changed();
         } else {
            tell(player, "smithing.wildminds.casting.hint");
         }

         return true;
      }

      // a blank sand cast pressed round the thing laid on the table: a sand cast of it (the thing back)
      if ((stack.is(Smithing.BLANK_SAND_CAST) || stack.is(Smithing.BLANK_RED_SAND_CAST)) && !this.cast.isEmpty()
         && !(this.cast.getItem() instanceof CastItem)) {
         String shape = CastItem.shapeOf(this.cast);
         if (shape != null) {
            give(player, this.cast);
            this.cast = new ItemStack(Smithing.cast(shape, stack.is(Smithing.BLANK_SAND_CAST) ? CastItem.Kind.SAND : CastItem.Kind.RED_SAND));
            consume(player, stack, 1);
            level.playSound(null, this.worldPosition, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            tell(player, "smithing.wildminds.casting.cast_set");
            this.changed();
            return true;
         }
      }

      if (this.cast.isEmpty() && (stack.getItem() instanceof CastItem || CastItem.shapeOf(stack) != null)) {
         this.cast = stack.copyWithCount(1);
         consume(player, stack, 1);
         level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.0F);
         tell(player, this.cast.getItem() instanceof CastItem ? "smithing.wildminds.casting.cast_set" : "smithing.wildminds.casting.pattern_set");
         this.changed();
         return true;
      }

      return false;
   }

   @Override
   void show(ServerLevel level) {
      BlockPos at = this.worldPosition;
      if (this.basin()) {
         float full = this.needed <= 0 ? 0.0F : (float)this.amount / this.needed;
         Shows.box(level, at, "fluid", this.fluid == null ? null : Smithing.look(this.fluid), new Vector3f(0.15F, 0.25F, 0.15F),
            new Vector3f(0.7F, 0.7F * full, 0.7F), 2.0);
         Shows.item(level, at, "output", this.output, new Vector3f(0.0F, 0.6F, 0.0F), 0.65F, new Quaternionf());
         return;
      }

      Shows.flat(level, at, "cast", this.cast, 0.0F, 1.01F, 0.0F, 0.6F, 0.0F);
      float full = this.needed <= 0 ? 0.0F : (float)this.amount / this.needed;
      Shows.box(level, at, "fluid", this.fluid == null ? null : Smithing.look(this.fluid), new Vector3f(0.22F, 1.0F, 0.22F),
         new Vector3f(0.56F, 0.03F * full + 0.005F, 0.56F), 2.0);
      Shows.flat(level, at, "output", this.output, 0.0F, 1.04F, 0.0F, 0.6F, 0.0F);
   }

   @Override
   void removed(ServerLevel level) {
      for (ItemStack s : new ItemStack[]{this.cast, this.output}) {
         Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, s);
      }
   }
}
