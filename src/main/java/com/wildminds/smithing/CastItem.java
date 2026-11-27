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
   public final Kind kind;

   /**
    * What a cast is made of, as in Tinkers' Construct: gold (lasts for ever), sand (used up in one casting, and will not
    * take the hottest metals), red sand (used up in one casting, takes any metal).
    */
   public enum Kind {
      GOLD(""),
      SAND("sand_"),
      RED_SAND("red_sand_");

      public final String prefix;

      Kind(String prefix) {
         this.prefix = prefix;
      }
   }

   public CastItem(String shape, Kind kind, Properties properties) {
      super(properties);
      this.shape = shape;
      this.kind = kind;
   }

   /** Whether it is used up in one casting. */
   public boolean single() {
      return this.kind != Kind.GOLD;
   }

   /** Whether it can take {@code m} (sand cannot take the hottest metals). */
   public boolean takes(Molten m) {
      return this.kind != Kind.SAND || m.temperature < 1000;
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
      if (this.single()) {
         out.accept(Component.translatable(this.kind == Kind.SAND ? "smithing.wildminds.cast.sand" : "smithing.wildminds.cast.red_sand")
            .withStyle(ChatFormatting.DARK_GRAY));
      }
   }
}
