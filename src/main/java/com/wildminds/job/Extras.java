package com.wildminds.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;

/**
 * What a player asks for besides the thing itself, at a villager's counter: that it be made from their own materials
 * (they hand them over, and pay only for the work); how much care it takes (quick and cheap, or a master's care: dearer,
 * slower, and more likely fine work); an enchantment worked into it; a colour (leather dyed, wool, carpet and beds of
 * a colour, a shield's face painted); and a name engraved on it.
 */
public record Extras(boolean own, int care, String enchant, int level, int dye, String engrave) {
   public static final Extras NONE = new Extras(false, 1, "", 0, -1, "");
   public static final String[] CARE = {"Quick", "Standard", "Master's care"};
   static final double[] CARE_PRICE = {0.8, 1.0, 1.5};
   static final double[] CARE_TIME = {0.7, 1.0, 1.5};
   /** What the care adds to how well it comes out (Quality's score: a step is 1). */
   static final double[] CARE_QUALITY = {-0.6, 0.0, 0.8};
   public static final int ENGRAVE = 24;

   public static final Codec<Extras> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.BOOL.optionalFieldOf("own", false).forGetter(Extras::own),
      Codec.INT.optionalFieldOf("care", 1).forGetter(Extras::care),
      Codec.STRING.optionalFieldOf("enchant", "").forGetter(Extras::enchant),
      Codec.INT.optionalFieldOf("level", 0).forGetter(Extras::level),
      Codec.INT.optionalFieldOf("dye", -1).forGetter(Extras::dye),
      Codec.STRING.optionalFieldOf("engrave", "").forGetter(Extras::engrave)
   ).apply(i, Extras::new));

   public static final StreamCodec<RegistryFriendlyByteBuf, Extras> STREAM = StreamCodec.of((buf, x) -> {
      buf.writeBoolean(x.own);
      buf.writeVarInt(x.care);
      buf.writeUtf(x.enchant, 96);
      buf.writeVarInt(x.level);
      buf.writeVarInt(x.dye + 1);
      buf.writeUtf(x.engrave, 64);
   }, buf -> new Extras(buf.readBoolean(), buf.readVarInt(), buf.readUtf(96), buf.readVarInt(), buf.readVarInt() - 1, buf.readUtf(64)));

   /** As it may be: its care one of the three, its colour one of the sixteen (or none), its engraving short and plain. */
   public Extras clean() {
      StringBuilder words = new StringBuilder();
      for (char c : this.engrave.toCharArray()) {
         if (c >= 32 && c != 127 && c != '§' && words.length() < ENGRAVE) {
            words.append(c);
         }
      }

      boolean enchanted = !this.enchant.isEmpty() && this.level > 0;
      return new Extras(this.own, Math.max(0, Math.min(2, this.care)), enchanted ? this.enchant : "", enchanted ? Math.min(10, this.level) : 0,
         this.dye >= 0 && this.dye < 16 ? this.dye : -1, words.toString().strip());
   }

   public boolean plain() {
      return !this.own && this.care == 1 && this.enchant.isEmpty() && this.dye < 0 && this.engrave.isEmpty();
   }

   /** What {@code times} makings cost with these, at {@code base} emeralds each for the thing alone. */
   public static int cost(int base, Extras x, int times) {
      double each = base;
      if (x.own) {
         // (their materials: only the work is paid for)
         each = Math.max(1.0, each * 0.4);
      }

      each *= CARE_PRICE[Math.max(0, Math.min(2, x.care))];
      if (!x.enchant.isEmpty()) {
         each += 3 + 3 * x.level;
      }

      if (x.dye >= 0) {
         each += 1;
      }

      int total = (int)Math.max(1, Math.round(each * times));
      return total + (x.engrave.isBlank() ? 0 : 1);
   }

   /** How much longer (or shorter) the work takes with these. */
   public double time() {
      return CARE_TIME[Math.max(0, Math.min(2, this.care))] * (1.0 + 0.15 * this.level);
   }

   double quality() {
      return CARE_QUALITY[Math.max(0, Math.min(2, this.care))];
   }

   /** These, said briefly ("your materials, master's care, Efficiency II, red, engraved \"Ada\""); "" if none. */
   public String said(String enchantName) {
      List<String> out = new ArrayList<>();
      if (this.own) {
         out.add("your materials");
      }

      if (this.care != 1) {
         out.add(CARE[this.care].toLowerCase(java.util.Locale.ROOT));
      }

      if (!this.enchant.isEmpty()) {
         out.add(enchantName + " " + roman(this.level));
      }

      if (this.dye >= 0) {
         out.add(colour(this.dye));
      }

      if (!this.engrave.isEmpty()) {
         out.add("engraved \"" + this.engrave + "\"");
      }

      return String.join(", ", out);
   }

   public static String colour(int dye) {
      return DyeColor.byId(dye).getName().replace('_', ' ');
   }

   public static String roman(int n) {
      return switch (n) {
         case 1 -> "I";
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         default -> Integer.toString(n);
      };
   }

   /** Whether {@code s} can be had in a colour (leather dyed, wool, carpet and beds of a colour, a shield painted). */
   public static boolean dyeable(ItemStack s) {
      return s.is(ItemTags.CAULDRON_CAN_REMOVE_DYE) || s.is(ItemTags.WOOL) || s.is(ItemTags.WOOL_CARPETS) || s.is(ItemTags.BEDS) || s.is(Items.SHIELD);
   }

   /** {@code made}, with these worked into it: its enchantment, its colour, its engraving. */
   public ItemStack apply(ServerLevel level, ItemStack made) {
      ItemStack out = made;
      if (this.dye >= 0) {
         DyeColor c = DyeColor.byId(this.dye);
         if (out.is(ItemTags.WOOL)) {
            out = out.transmuteCopy(Items.WOOL.pick(c), out.getCount());
         } else if (out.is(ItemTags.WOOL_CARPETS)) {
            out = out.transmuteCopy(Items.CARPET.pick(c), out.getCount());
         } else if (out.is(ItemTags.BEDS)) {
            out = out.transmuteCopy(Items.BED.pick(c), out.getCount());
         } else if (out.is(Items.SHIELD)) {
            out.set(DataComponents.BASE_COLOR, c);
         } else if (out.is(ItemTags.CAULDRON_CAN_REMOVE_DYE)) {
            out.set(DataComponents.DYED_COLOR, new DyedItemColor(c.getTextureDiffuseColor()));
         }
      }

      if (!this.enchant.isEmpty() && this.level > 0) {
         Identifier id = Identifier.tryParse(this.enchant);
         if (id != null) {
            ItemStack target = out;
            level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(Registries.ENCHANTMENT, id))
               .ifPresent(e -> target.enchant(e, this.level));
         }
      }

      if (!this.engrave.isEmpty()) {
         ItemLore lore = out.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
         List<Component> lines = new ArrayList<>(lore.lines());
         lines.add(Component.literal("Engraved: “" + this.engrave + "”").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)));
         out.set(DataComponents.LORE, new ItemLore(lines));
      }

      return out;
   }
}
