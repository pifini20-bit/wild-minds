package com.wildminds.smithing;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/**
 * Smithing tongs: they carry a piece of hot metal (a Workpiece) between the forge, the anvil and the quench. Dropped,
 * the piece stays in them, with all its work; it cools in the air. The piece glows in them as hot as it is.
 */
public class Tongs extends Item {
   public Tongs(Properties properties) {
      super(properties);
   }

   public static @Nullable Workpiece piece(ItemStack s) {
      return s.get(Smithing.WORKPIECE);
   }

   /** Puts {@code piece} in the tongs {@code s} (null: empties them), as hot as it is at {@code now}. */
   public static void set(ItemStack s, @Nullable Workpiece piece, long now) {
      if (piece == null) {
         s.remove(Smithing.WORKPIECE);
         s.remove(DataComponents.CUSTOM_MODEL_DATA);
         return;
      }

      s.set(Smithing.WORKPIECE, piece);
      tint(s, piece, now);
   }

   static void tint(ItemStack s, Workpiece piece, long now) {
      Molten m = piece.molten();
      int colour = Workpiece.colour(m == null ? 0x888888 : m.colour, piece.heatNow(now));
      s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(true), List.of(), List.of(colour)));
   }

   @Override
   public void inventoryTick(ItemStack s, ServerLevel level, Entity owner, EquipmentSlot slot) {
      Workpiece piece = piece(s);
      if (piece != null && level.getGameTime() % 20L == 0L) {
         tint(s, piece, level.getGameTime());
      }
   }

   @Override
   public void appendHoverText(ItemStack s, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
      Workpiece piece = piece(s);
      if (piece == null) {
         out.accept(Component.translatable("smithing.wildminds.tongs.empty").withStyle(ChatFormatting.GRAY));
         return;
      }

      Molten m = piece.molten();
      out.accept(Component.translatable("smithing.wildminds.tongs.holding", piece.units(), Forge.metalName(m))
         .withStyle(ChatFormatting.GOLD));
      Part p = piece.part();
      if (p != null) {
         out.accept(Component.translatable("smithing.wildminds.tongs.shape", Component.translatable("item.wildminds." + p.id), piece.strikes(),
            piece.needed()).withStyle(ChatFormatting.GRAY));
      }

      if (piece.shaped()) {
         out.accept(Component.translatable("smithing.wildminds.tongs.quench").withStyle(ChatFormatting.AQUA));
      }
   }
}
