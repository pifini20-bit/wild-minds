package com.wildminds.job;

import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.Unit;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.CustomData;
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
   MASTERWORK("Masterwork", ChatFormatting.GOLD, 1.7F, 2),
   LEGENDARY("Legendary", ChatFormatting.YELLOW, 2.0F, 3),
   MYTHIC("Mythic", ChatFormatting.LIGHT_PURPLE, 2.5F, 4),
   EXISTENCE("Existence-class", ChatFormatting.DARK_AQUA, 1.0F, 5);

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

   private static final String GRADE_KEY = "wildminds_production_grade";

   public void stamp(ItemStack stack) {
      var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
      data.putString(GRADE_KEY, name());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
   }

   public static Quality on(ItemStack stack) {
      var data = stack.get(DataComponents.CUSTOM_DATA);
      if (data != null) {
         String grade = data.copyTag().getStringOr(GRADE_KEY, "");
         for (Quality q : values()) if (q.name().equals(grade)) return q;
      }
      // Older releases recorded the maker's grade in the inscription.
      for (var line : stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines()) {
         String mark = line.getString();
         for (Quality q : values()) if (mark.startsWith(q.said + " work by ")) return q;
         if (mark.startsWith("Master-tempered by ")) return MASTERWORK;
         if (mark.startsWith("Well-tempered by ")) return SUPERIOR;
      }
      return COMMON;
   }

   /** "a fine", "a masterwork". */
   public String a() {
      return this == COMMON ? "a" : (this == EXISTENCE ? "an " : "a ") + said.toLowerCase(Locale.ROOT);
   }

   /**
    * How well {@code v} made its last thing: from its skill (each level a step towards masterwork), the share of its work
    * done at the right station, the hands lent, its mood, and the mishaps.
    */
   static Quality roll(Villager v, double stations, int helped, int mishaps, Work.Order order, RandomSource r) {
      if (order != null && order.luckLevel() == 256) return EXISTENCE;
      double care = order == null ? 0 : order.extras().quality();
      int skill = Math.max(1, v.getVillagerData().level());
      double score = care + 0.55 + (skill - 1) * 0.55 + (stations - 0.5) * 1.4 + Math.min(3, helped) * 0.25 - mishaps * 0.4 + r.nextGaussian() * 0.75;
      switch (com.wildminds.villager.Voice.mood(v)) {
         case CHEERFUL -> score += 0.3;
         case CROSS, AFRAID, GRIEVING -> score -= 0.4;
         case SLEEPY, GLUM -> score -= 0.15;
         default -> {
         }
      }

      if (order != null) score += 0.5 * Math.log1p(order.luckLevel()) / Math.log(2);
      return grade(score, order != null);
   }

   static Quality grade(double score, boolean ordered) {
      if (ordered) {
         if (score >= 6.5) return EXISTENCE;
         if (score >= 5.75) return MYTHIC;
         if (score >= 5) return LEGENDARY;
      }
      return of(Math.min(MASTERWORK.ordinal(), (int)Math.floor(score)));
   }

   /** {@code made}, as it comes from {@code v}'s hands at this quality. */
   ItemStack apply(ServerLevel level, Villager v, ItemStack made) {
      if (this != COMMON) stamp(made);
      boolean exceptional = ordinal() >= LEGENDARY.ordinal();
      if (exceptional) {
         made.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
         if (made.isDamageableItem()) {
            var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            for (var key : List.of(Enchantments.SHARPNESS, Enchantments.POWER, Enchantments.PIERCING, Enchantments.PROTECTION)) {
               var enchantment = enchantments.getOrThrow(key);
               if (enchantment.value().isSupportedItem(made)) {
                  made.enchant(enchantment, enchantment.value().getMaxLevel() + ordinal() - MASTERWORK.ordinal());
                  break;
               }
            }
         }
      }
      if (this == MYTHIC || this == EXISTENCE) {
         made.set(DataComponents.DAMAGE_RESISTANT, Items.NETHERITE_INGOT.components().get(DataComponents.DAMAGE_RESISTANT));
      }
      if (this == EXISTENCE) {
         made.set(DataComponents.DEATH_PROTECTION, Items.TOTEM_OF_UNDYING.components().get(DataComponents.DEATH_PROTECTION));
      }
      if (made.isDamageableItem()) {
         int max = made.getMaxDamage();
         made.set(DataComponents.MAX_DAMAGE, Math.max(1, Math.round(max * this.durability)));
         if (this == EXISTENCE) {
            made.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
         } else if (ordinal() >= MASTERWORK.ordinal()) {
            level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.UNBREAKING).ifPresent(e -> made.enchant(e, ordinal() - MASTERWORK.ordinal() + 1));
         }
      }

      if (made.getMaxStackSize() > 1) {
         if ((exceptional || made.getCount() > 1) && this.extra > 0) {
            made.setCount(Math.min(made.getMaxStackSize(), made.getCount() + this.extra));
         }

         if (!exceptional) return made;
      }

      // its maker's mark
      String by = Names.of(v) + ", " + Workshop.job(v).getString();
      Component line = this == COMMON ? Component.literal("Made by " + by).withStyle(ChatFormatting.GRAY)
         : Component.literal(this.said + " work").withStyle(this.colour).append(Component.literal(" by " + by).withStyle(ChatFormatting.GRAY));
      var lines = new ArrayList<>(made.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
      lines.add(line.copy().withStyle(s -> s.withItalic(false)));
      if (this == MYTHIC || this == EXISTENCE) {
         lines.add(Component.literal("Survives fire and lava when dropped").withStyle(ChatFormatting.GRAY));
      }
      if (exceptional && v.getVillagerData().profession().is(Workstations.BAKER)) {
         String effect = season(made);
         if (!effect.isEmpty()) lines.add(Component.literal(effect).withStyle(ChatFormatting.GREEN));
      }
      made.set(DataComponents.LORE, new ItemLore(lines));
      return made;
   }

   private String season(ItemStack food) {
      Consumable base = food.get(DataComponents.CONSUMABLE);
      if (food.is(Items.CAKE)) {
         // A placed cake is a vanilla block. The commissioned cake can also be eaten in hand.
         base = Items.BREAD.components().get(DataComponents.CONSUMABLE);
         food.set(DataComponents.FOOD, Items.BREAD.components().get(DataComponents.FOOD));
      }
      if (base == null) return "";
      var effects = new ArrayList<>(base.onConsumeEffects());
      effects.add(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, this == EXISTENCE ? 1 : 0)));
      String description = this == EXISTENCE ? "Regeneration II (8s)" : "Regeneration I (8s)";
      if (this != LEGENDARY) {
         effects.add(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, this == EXISTENCE ? 1 : 0)));
         description += this == EXISTENCE ? ", Absorption II (60s)" : ", Absorption I (60s)";
      }
      food.set(DataComponents.CONSUMABLE, new Consumable(base.consumeSeconds(), base.animation(), base.sound(), base.hasConsumeParticles(), effects));
      return description;
   }
}
