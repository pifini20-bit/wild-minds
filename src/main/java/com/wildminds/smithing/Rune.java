package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Save IDs are ten families of ten stones. Keep the family and stone order stable. */
public record Rune(int id, String name) {
   public enum Art {
      WIND("attack speed", Attributes.ATTACK_SPEED, .10, true, "Wind Breeze Gust Squall Zephyr Draft Tempest Gale Cyclone Jet"),
      STONE("attack damage", Attributes.ATTACK_DAMAGE, 1.3, false, "Stone Flint Granite Basalt Obsidian Slate Marble Shale Quartz Onyx"),
      STEEL("armour", Attributes.ARMOR, 1.6, false, "Edge Guard Iron Steel Rivet Plate Helm Buckler Aegis Bastion"),
      ROAD("movement speed", Attributes.MOVEMENT_SPEED, .045, true, "Path Trail Stride Sprint Dash Fleet Chase Wayfarer Journey Horizon"),
      DELVE("block break speed", Attributes.BLOCK_BREAK_SPEED, .12, true, "Pick Vein Delve Quarry Seam Bore Tunnel Shaft Lode Cavern"),
      REACH("block reach", Attributes.BLOCK_INTERACTION_RANGE, .55, false, "Span Branch Palm Grasp Hand Bough Hook Reach Arc Bridge"),
      TIDE("underwater mining", Attributes.SUBMERGED_MINING_SPEED, .18, false, "Tide Brook River Reef Eddy Surge Foam Current Ocean Pearl"),
      FEATHER("safe fall distance", Attributes.SAFE_FALL_DISTANCE, 1.8, false, "Plume Feather Wing Down Kite Glide Drift Finch Wren Heron"),
      ROOT("knockback resistance", Attributes.KNOCKBACK_RESISTANCE, .09, false, "Root Oak Cedar Birch Pine Willow Maple Aspen Alder Yew"),
      HEART("max health", Attributes.MAX_HEALTH, 1.5, false, "Heart Pulse Vigor Bloom Seed Sap Bud Thorn Rose Laurel");

      final String label, names;
      final Holder<Attribute> attribute;
      final double base;
      final boolean percent;
      Art(String label, Holder<Attribute> attribute, double base, boolean percent, String names) {
         this.label = label; this.attribute = attribute; this.base = base; this.percent = percent; this.names = names;
      }
      AttributeModifier.Operation operation() {
         return percent ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE;
      }
   }

   private static final FontDescription FONT = new FontDescription.Resource(Identifier.withDefaultNamespace("alt"));
   public static final List<Rune> ALL = catalog();

   private static List<Rune> catalog() {
      var result = new ArrayList<Rune>();
      for (Art art : Art.values()) for (String name : art.names.split(" ")) result.add(new Rune(result.size(), name));
      return List.copyOf(result);
   }

   public static boolean valid(int id) { return id >= 0 && id < ALL.size(); }
   public Art art(boolean first) { return Art.values()[first ? id / 10 : id % 10]; }
   public String affinity(boolean first) { return art(first).label; }
   public double power(boolean first, int link) {
      int rank = first ? id % 10 : id / 10;
      return art(first).base * (0.64 + 0.04 * rank) * (first ? 1 : 0.6) / (1 + 0.5 * link);
   }
   public String effect(boolean first, int link) {
      Art art = art(first);
      double value = power(first, link);
      return String.format(Locale.ROOT, "+%.2f%s %s", art.percent ? value * 100 : value, art.percent ? "%" : "", art.label);
   }
   public Component glyph() {
      // Two letters encode the family's row and the rune's column in the enchanting alphabet.
      return Component.literal("" + (char)('a' + id / 10) + (char)('a' + id % 10))
         .withStyle(s -> s.withFont(FONT).withColor(ChatFormatting.LIGHT_PURPLE).withItalic(false));
   }
}
