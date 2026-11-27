package com.wildminds.smithing;

import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * What the smithing blocks show: the cast on a casting table, the metal poured into it, the parts on a tool station,
 * the molten metal pooled in a smeltery. Shown by the game's own display entities (so any client sees them), each
 * marked as belonging to its block, and taken away with it.
 */
final class Shows {
   static final String TAG = "wildminds_show";

   private Shows() {
   }

   private static String key(BlockPos pos, String key) {
      return TAG + ":" + pos.asLong() + ":" + key;
   }

   private static @Nullable Display find(ServerLevel level, BlockPos pos, String key, double reach) {
      String tag = key(pos, key);
      for (Display d : level.getEntitiesOfClass(Display.class, new AABB(pos).inflate(reach), e -> e.entityTags().contains(tag))) {
         return d;
      }

      return null;
   }

   /** Shows {@code stack} lying flat on top of the block at {@code pos} ({@code dx}, {@code dz} from its middle), or nothing. */
   static void flat(ServerLevel level, BlockPos pos, String key, ItemStack stack, float dx, float y, float dz, float scale, float spin) {
      item(level, pos, key, stack, new Vector3f(dx, y, dz), scale, new Quaternionf().rotateX((float)(-Math.PI / 2)).rotateZ(spin), false);
   }

   static void item(ServerLevel level, BlockPos pos, String key, ItemStack stack, Vector3f at, float scale, Quaternionf turn) {
      item(level, pos, key, stack, at, scale, turn, false);
   }

   /**
    * Shows {@code stack} at {@code at} from the block at {@code pos}'s lower middle ({@code glow}: as bright as it is hot);
    * the display stands where it is shown, so it is lit as the world about it is.
    */
   static void item(ServerLevel level, BlockPos pos, String key, ItemStack stack, Vector3f at, float scale, Quaternionf turn, boolean glow) {
      Display found = find(level, pos, key, 12.0);
      if (stack.isEmpty()) {
         if (found != null) {
            found.discard();
         }

         return;
      }

      Display.ItemDisplay d = found instanceof Display.ItemDisplay i ? i : null;
      double x = pos.getX() + 0.5 + at.x;
      double y = pos.getY() + at.y;
      double z = pos.getZ() + 0.5 + at.z;
      if (d == null) {
         if (found != null) {
            found.discard();
         }

         d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
         d.addTag(TAG);
         d.addTag(key(pos, key));
         d.setPos(x, y, z);
         level.addFreshEntity(d);
      } else if (d.position().distanceToSqr(x, y, z) > 1.0E-4) {
         d.setPos(x, y, z);
      }

      if (!ItemStack.matches(d.getItemStack(), stack)) {
         d.setItemStack(stack.copyWithCount(1));
      }

      d.setItemTransform(ItemDisplayContext.FIXED);
      d.setTransformation(new Transformation(new Vector3f(), turn, new Vector3f(scale, scale, scale), new Quaternionf()));
      if (glow) {
         d.setBrightnessOverride(Brightness.FULL_BRIGHT);
      } else {
         d.setBrightnessOverride(null);
      }
   }

   /** Shows {@code state} as a box {@code size} big, its corner {@code from} the block at {@code pos} (or nothing), glowing. */
   static void box(ServerLevel level, BlockPos pos, String key, @Nullable BlockState state, Vector3f from, Vector3f size, double reach) {
      Display found = find(level, pos, key, reach);
      if (state == null || size.y <= 0.001F) {
         if (found != null) {
            found.discard();
         }

         return;
      }

      Display.BlockDisplay d = found instanceof Display.BlockDisplay b ? b : null;
      if (d == null) {
         if (found != null) {
            found.discard();
         }

         d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
         d.addTag(TAG);
         d.addTag(key(pos, key));
         d.setPos(pos.getX(), pos.getY(), pos.getZ());
         level.addFreshEntity(d);
      }

      if (d.getBlockState() != state) {
         d.setBlockState(state);
      }

      d.setBrightnessOverride(Brightness.FULL_BRIGHT);
      d.setTransformationInterpolationDuration(10);
      d.setTransformationInterpolationDelay(0);
      d.setTransformation(new Transformation(from, new Quaternionf(), size, new Quaternionf()));
   }

   /** Takes away all the block at {@code pos} shows. */
   static void clear(ServerLevel level, BlockPos pos, double reach) {
      String prefix = TAG + ":" + pos.asLong() + ":";
      for (Display d : level.getEntitiesOfClass(Display.class, new AABB(pos).inflate(reach),
         e -> e.entityTags().stream().anyMatch(t -> t.startsWith(prefix)))) {
         d.discard();
      }
   }
}
