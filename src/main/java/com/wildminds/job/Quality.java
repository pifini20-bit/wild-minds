package com.wildminds.job;

import com.wildminds.villager.Names;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * How well a thing was made: crude, common, fine, superior or a masterwork. It comes of the maker's skill, its
 * workshop (whether it had the anvil, the water, the fire... its work called for), its mood, the help it was given, and
 * its luck; a mishap along the way leaves its mark. Tools, weapons and armour of better make last longer (a masterwork
 * also lasts as if enchanted), and carry their maker's mark; food and the like come out a few more to the batch.
 */
public enum Quality {
   CRUDE("Crude", ChatFormatting.DARK_GRAY, 0.8F, 0),
   COMMON("Common", ChatFormatting.GRAY, 1.0F, 0),
   FINE("Fine", ChatFormatting.GREEN, 1.2F, 0),
   SUPERIOR("Superior", ChatFormatting.AQUA, 1.4F, 1),
   MASTERWORK("Masterwork", ChatFormatting.GOLD, 1.7F, 2);

   public final String said;
   public final ChatFormatting colour;
   /** How much longer tools of this make last. */
   final float durability;
   /** How many more a batch of things that stack gives. */
   final int extra;

   Quality(String said, ChatFormatting colour, float durability, int extra) {
      this.said = said;
      this.colour = colour;
      this.durability = durability;
      this.extra = extra;
   }

   public static Quality of(int i) {
      return values()[Math.max(0, Math.min(values().length - 1, i))];
   }

   /** "a fine", "a masterwork". */
   public String a() {
      return this == SUPERIOR ? "a superior" : this == MASTERWORK ? "a masterwork" : this == CRUDE ? "a crude" : this == FINE ? "a fine" : "a";
   }

   /**
    * How well {@code v} made its last thing: from its skill (each level a step towards masterwork), the share of its work
    * done at the right station, the hands lent, its mood, and the mishaps.
    */
   static Quality roll(Villager v, double stations, int helped, int mishaps, RandomSource r) {
      return roll(v, stations, helped, mishaps, 0.0, r);
   }

   /** As above, with {@code care} more (a master's care asked for) or less (a quick job). */
   static Quality roll(Villager v, double stations, int helped, int mishaps, double care, RandomSource r) {
      int skill = Math.max(1, v.getVillagerData().level());
      double score = care + 0.55 + (skill - 1) * 0.55 + (stations - 0.5) * 1.4 + Math.min(3, helped) * 0.25 - mishaps * 0.4 + r.nextGaussian() * 0.75;
      switch (com.wildminds.villager.Voice.mood(v)) {
         case CHEERFUL -> score += 0.3;
         case CROSS, AFRAID, GRIEVING -> score -= 0.4;
         case SLEEPY, GLUM -> score -= 0.15;
         default -> {
         }
      }

      return of((int)Math.floor(score));
   }

   /** {@code made}, as it comes from {@code v}'s hands at this quality. */
   ItemStack apply(ServerLevel level, Villager v, ItemStack made) {
      if (made.isDamageableItem()) {
         int max = made.getMaxDamage();
         made.set(DataComponents.MAX_DAMAGE, Math.max(1, Math.round(max * this.durability)));
         if (this == MASTERWORK) {
            level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.UNBREAKING).ifPresent(e -> made.enchant(e, 1));
         }
      }

      if (made.getMaxStackSize() > 1) {
         if (made.getCount() > 1 && this.extra > 0) {
            made.setCount(Math.min(made.getMaxStackSize(), made.getCount() + this.extra));
         }

         return made;
      }

      // its maker's mark
      String by = Names.of(v) + ", " + Workshop.job(v).getString();
      Component line = this == COMMON ? Component.literal("Made by " + by).withStyle(ChatFormatting.GRAY)
         : Component.literal(this.said + " work").withStyle(this.colour).append(Component.literal(" by " + by).withStyle(ChatFormatting.GRAY));
      made.set(DataComponents.LORE, new ItemLore(List.of(line.copy().withStyle(s -> s.withItalic(false)))));
      return made;
   }
}
