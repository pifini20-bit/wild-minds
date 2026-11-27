package com.wildminds.smithing;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/** A tool part, of some material (kept on it): "Iron Pick Head". It tells what it would bring to a tool. */
public class PartItem extends Item {
   public final Part part;

   public PartItem(Part part, Properties properties) {
      super(properties);
      this.part = part;
   }

   public static @Nullable Material material(ItemStack s) {
      String id = s.get(Smithing.MATERIAL);
      return id == null ? null : Material.of(id);
   }

   /** A part of {@code part}, of {@code m}. */
   public static ItemStack of(Part part, Material m) {
      ItemStack s = new ItemStack(Smithing.part(part));
      s.set(Smithing.MATERIAL, m.id);
      s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(m.id), List.of()));
      return s;
   }

   @Override
   public Component getName(ItemStack s) {
      Material m = material(s);
      Component base = super.getName(s);
      return m == null ? base : Component.translatable("item.wildminds.part.named", m.named(), base);
   }

   @Override
   public void appendHoverText(ItemStack s, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
      Material m = material(s);
      if (m == null) {
         return;
      }

      if (this.part.head()) {
         out.accept(Component.translatable("smithing.wildminds.part.head", m.durability, fmt(m.speed), fmt(m.attack), Material.tierName(m.tier))
            .withStyle(ChatFormatting.GRAY));
      } else if (this.part.role == Part.Role.HANDLE) {
         out.accept(Component.translatable("smithing.wildminds.part.handle", fmt(m.handleDurability), fmt(m.handleSpeed), fmt(m.handleAttack))
            .withStyle(ChatFormatting.GRAY));
      } else {
         out.accept(Component.translatable("smithing.wildminds.part.extra", m.durability / 4).withStyle(ChatFormatting.GRAY));
      }

      out.accept(m.trait.named().copy().withStyle(ChatFormatting.GOLD).append(Component.literal(" - " + m.trait.does).withStyle(ChatFormatting.GRAY)));
      StringBuilder in = new StringBuilder();
      for (ToolType t : ToolType.values()) {
         if (t.parts.contains(this.part)) {
            in.append(in.isEmpty() ? "" : ", ").append(t.id);
         }
      }

      out.accept(Component.translatable("smithing.wildminds.part.used", in.toString()).withStyle(ChatFormatting.DARK_GRAY));
      grade(s.get(Smithing.GRADE), out);
   }

   /** How well it was made, and by whom. */
   static void grade(Grade g, Consumer<Component> out) {
      if (g == null) {
         return;
      }

      var q = g.quality();
      out.accept(Component.translatable("smithing.wildminds.grade", Component.literal(q.said).withStyle(q.colour), g.forge(), g.anvil())
         .withStyle(ChatFormatting.GRAY));
      if (!g.polished()) {
         out.accept(Component.translatable("smithing.wildminds.grade.unpolished").withStyle(ChatFormatting.DARK_GRAY));
      }

      if (!g.maker().isEmpty()) {
         out.accept(Component.translatable("smithing.wildminds.grade.maker", g.maker()).withStyle(ChatFormatting.DARK_GRAY));
      }
   }


   static String fmt(float f) {
      return String.format(java.util.Locale.ROOT, f == Math.round(f) ? "%.0f" : "%.2f", f);
   }
}
