package com.wildminds.smithing;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/**
 * A gold cast: set on a casting table, molten metal poured into it takes its shape (an ingot, a nugget, a tool part).
 * Casts are made by pouring molten gold around the thing itself, on a table with no cast. They never wear out.
 */
public class CastItem extends Item {
   /** "ingot", "nugget", or a part's id. */
   public final String shape;

   public CastItem(String shape, Properties properties) {
      super(properties);
      this.shape = shape;
   }

   public @Nullable Part part() {
      return Part.of(this.shape);
   }

   /** Molten metal it takes. */
   public int millibuckets() {
      Part p = this.part();
      return p != null ? p.millibuckets() : this.shape.equals("nugget") ? Molten.NUGGET : Molten.INGOT;
   }

   /** What {@code m}, poured into it, makes (empty if it cannot). */
   public ItemStack result(Molten m) {
      Part p = this.part();
      if (p != null) {
         return m.material == null ? ItemStack.EMPTY : PartItem.of(p, m.material);
      }

      Item made = this.shape.equals("nugget") ? m.nugget() : m.ingot();
      return made == null ? ItemStack.EMPTY : new ItemStack(made);
   }

   /** The shape {@code s} would make a cast of, if any: an ingot, a nugget, a tool part. */
   public static @Nullable String shapeOf(ItemStack s) {
      Part p = Smithing.part(s);
      if (p != null) {
         return p.id;
      }

      for (Molten m : Molten.values()) {
         if (m.ingot() != null && s.is(m.ingot())) {
            return "ingot";
         }

         if (m.nugget() != null && s.is(m.nugget())) {
            return "nugget";
         }
      }

      return null;
   }

   @Override
   public void appendHoverText(ItemStack s, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
      out.accept(Component.translatable("smithing.wildminds.cast.takes", this.millibuckets()).withStyle(ChatFormatting.GRAY));
   }
}
