package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

/**
 * A tool's stats from its makings (ToolData), written into the game's own components (durability, how it mines, how
 * hard and fast it hits, its enchantments, its colours), so the game uses it as any tool; and its wear, experience,
 * levels and repair.
 */
public final class Tools {
   private Tools() {
   }

   /** Stats, as worked out. */
   public record Stats(int durability, float speed, float attack, int tier) {
   }

   public static Stats stats(ToolType type, ToolData d) {
      // its heads' stats, averaged; its handles' multipliers, averaged; its bindings' durability, added (as in Tinkers')
      float dur = 0;
      float speed = 0;
      float attack = 0;
      int heads = 0;
      int tier = 0;
      float hDur = 0;
      float hSpeed = 0;
      float hAttack = 0;
      int handles = 0;
      float extra = 0;
      for (int i = 0; i < type.parts.size(); i++) {
         Material m = d.material(i);
         switch (type.parts.get(i).role) {
            case HEAD, PLATING -> {
               dur += m.durability;
               speed += m.speed;
               attack += m.attack;
               tier = heads == 0 ? m.tier : Math.max(tier, m.tier);
               heads++;
            }
            case HANDLE -> {
               hDur += m.handleDurability;
               hSpeed += m.handleSpeed;
               hAttack += m.handleAttack;
               handles++;
            }
            case EXTRA, MAILLE -> extra += m.durability * 0.25F;
         }
      }

      heads = Math.max(1, heads);
      handles = Math.max(1, handles);
      dur = (dur / heads + extra) * (handles == 0 ? 1 : hDur / handles) * type.durability;
      speed = speed / heads * (hSpeed / handles) * type.speed;
      attack = type.attackBase + attack / heads * type.attackScale * (hAttack / handles);
      if (d.modifier(Modifier.DIAMOND) > 0) {
         dur += 500;
         attack += 0.5F;
         speed += 0.5F;
         tier = Math.max(tier, 3);
      }

      if (d.modifier(Modifier.EMERALD) > 0) {
         dur *= 1.5F;
         tier = Math.max(tier, 2);
      }

      if (d.modifier(Modifier.NETHERITE) > 0) {
         dur *= 1.2F;
         speed *= 1.2F;
         attack *= 1.2F;
         tier = 4;
      }

      speed += 2.0F * d.modifier(Modifier.HASTE) * (type.special == ToolType.Special.AREA ? 0.5F : 1.0F);
      attack += 1.25F * d.modifier(Modifier.SHARPNESS);
      if (d.has(Trait.ALIEN)) {
         float grow = 1.0F + 0.05F * (d.level() - 1);
         speed *= grow;
         attack *= grow;
         dur *= grow;
      }

      if (d.has(Trait.DURITAE)) {
         speed *= 0.9F;
      }

      // how well its parts were made
      dur *= d.grade().durability();
      speed *= d.grade().efficacy();
      attack *= d.grade().efficacy();
      return new Stats(Math.max(1, Math.round(dur)), speed, attack, tier);
   }

   private static TagKey<Block> incorrect(int tier) {
      return switch (tier) {
         case 0 -> BlockTags.INCORRECT_FOR_WOODEN_TOOL;
         case 1 -> BlockTags.INCORRECT_FOR_STONE_TOOL;
         case 2 -> BlockTags.INCORRECT_FOR_IRON_TOOL;
         case 3 -> BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
         default -> BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
      };
   }

   /** A new tool of {@code type}, of {@code materials} (head, handle, binding or guard). */
   public static ItemStack make(ToolType type, List<Material> materials, HolderLookup.Provider registries) {
      return make(type, materials, Grade.PLAIN, registries);
   }

   public static ItemStack make(ToolType type, List<Material> materials, Grade grade, HolderLookup.Provider registries) {
      ItemStack s = new ItemStack(Smithing.tool(type));
      List<String> ids = new ArrayList<>();
      for (Material m : materials) {
         ids.add(m.id);
      }

      s.set(Smithing.TOOL_DATA, new ToolData(ids, Map.of(), 0, 1, false, 0, grade));
      rebuild(s, registries);
      return s;
   }

   public static @Nullable ToolData data(ItemStack s) {
      return s.get(Smithing.TOOL_DATA);
   }

   public static @Nullable ToolType type(ItemStack s) {
      return s.getItem() instanceof ModularTool t ? t.type : null;
   }

   /** Writes its stats into the game's components afresh (after it is made, modified, repaired, broken). */
   public static void rebuild(ItemStack s, HolderLookup.Provider registries) {
      ToolData d = data(s);
      ToolType type = type(s);
      if (d == null || type == null) {
         return;
      }

      Stats st = stats(type, d);
      if (type.armor()) {
         armor(s, type, d, st, registries);
         return;
      }

      int damage = Math.min(s.getDamageValue(), st.durability());
      s.set(DataComponents.MAX_DAMAGE, st.durability());
      s.set(DataComponents.MAX_STACK_SIZE, 1);
      s.setDamageValue(d.broken() ? st.durability() : Math.min(damage, st.durability() - 1));
      // how it mines (nothing, broken)
      List<Tool.Rule> rules = new ArrayList<>();
      if (!d.broken()) {
         rules.add(Tool.Rule.deniesDrops(BuiltInRegistries.BLOCK.getOrThrow(incorrect(st.tier()))));
         if (type.weapon()) {
            rules.add(Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F));
            rules.add(Tool.Rule.overrideSpeed(BuiltInRegistries.BLOCK.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE));
            rules.add(Tool.Rule.overrideSpeed(BuiltInRegistries.BLOCK.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F));
         } else {
            for (TagKey<Block> tag : type.mines) {
               rules.add(Tool.Rule.minesAndDrops(BuiltInRegistries.BLOCK.getOrThrow(tag), st.speed()));
            }
         }
      }

      s.set(DataComponents.TOOL, new Tool(rules, 1.0F, 0, !type.weapon()));
      s.set(DataComponents.WEAPON, new Weapon(0, type == ToolType.HAND_AXE || type == ToolType.BROAD_AXE ? 5.0F : 0.0F));
      ItemAttributeModifiers.Builder attrs = ItemAttributeModifiers.builder();
      attrs.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, d.broken() ? 0.0 : st.attack(),
         AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
      attrs.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
         type.attackSpeed * (d.has(Trait.LIGHTWEIGHT) ? 1.1 : 1.0) - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
      if (d.has(Trait.AQUADYNAMIC)) {
         attrs.add(Attributes.SUBMERGED_MINING_SPEED, new AttributeModifier(Tools.id("aquadynamic"), 4.0,
            AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND);
      }
      s.set(DataComponents.ATTRIBUTE_MODIFIERS, attrs.build());
      // the enchantments its modifiers stand for
      HolderLookup.RegistryLookup<Enchantment> ench = registries.lookupOrThrow(Registries.ENCHANTMENT);
      ItemEnchantments.Mutable e = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
      put(e, ench, type.weapon() ? Enchantments.LOOTING : Enchantments.FORTUNE, d.modifier(Modifier.LUCK));
      put(e, ench, Enchantments.SILK_TOUCH, d.modifier(Modifier.SILKY));
      put(e, ench, Enchantments.FIRE_ASPECT, d.modifier(Modifier.FIERY));
      put(e, ench, Enchantments.KNOCKBACK, d.modifier(Modifier.KNOCKBACK) + (d.has(Trait.HEAVY) ? 1 : 0)
         + (type.special == ToolType.Special.BONK ? 1 : 0));
      s.set(DataComponents.ENCHANTMENTS, e.toImmutable());
      s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
      if (d.has(Trait.FIREPROOF)) {
         s.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(registries.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE)));
      } else {
         s.remove(DataComponents.DAMAGE_RESISTANT);
      }

      // its parts' materials (its model draws each part in its own material), and whether it is broken
      List<String> mats = new ArrayList<>();
      for (int i = 0; i < type.parts.size(); i++) {
         mats.add(d.material(i).id);
      }

      s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(d.broken()), mats, List.of()));
   }

   /** Armour: its protection, toughness and durability from its plating and maille, worn as its plating looks. */
   private static void armor(ItemStack s, ToolType type, ToolData d, Stats st, HolderLookup.Provider registries) {
      Material plating = d.material(0);
      int share = switch (type) {
         case HELMET, BOOTS -> 3;
         case CHESTPLATE -> 8;
         default -> 6;
      };
      double armor = plating.armor() * share / 20.0;
      double tough = plating.toughness();
      if (d.modifier(Modifier.DIAMOND) > 0) {
         armor += 1.0;
         tough += 1.0;
      }

      if (d.modifier(Modifier.NETHERITE) > 0) {
         tough += 1.0;
      }

      int damage = Math.min(s.getDamageValue(), st.durability() - 1);
      s.set(DataComponents.MAX_DAMAGE, st.durability());
      s.set(DataComponents.MAX_STACK_SIZE, 1);
      s.setDamageValue(Math.max(0, damage));
      net.minecraft.world.entity.EquipmentSlot slot = type.slot();
      EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
      ItemAttributeModifiers.Builder attrs = ItemAttributeModifiers.builder();
      Identifier mid = Tools.id("armor." + slot.getName());
      attrs.add(Attributes.ARMOR, new AttributeModifier(mid, Math.round(armor * 2) / 2.0, AttributeModifier.Operation.ADD_VALUE), group);
      if (tough > 0) {
         attrs.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(mid, tough, AttributeModifier.Operation.ADD_VALUE), group);
      }

      if (plating == Material.NETHERITE || d.modifier(Modifier.NETHERITE) > 0) {
         attrs.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(mid, 0.1, AttributeModifier.Operation.ADD_VALUE), group);
      }

      s.set(DataComponents.ATTRIBUTE_MODIFIERS, attrs.build());
      s.remove(DataComponents.TOOL);
      s.remove(DataComponents.WEAPON);
      s.set(DataComponents.EQUIPPABLE, net.minecraft.world.item.equipment.Equippable.builder(slot)
         .setEquipSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON)
         .setAsset(ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, Tools.id("plate_" + plating.id))).build());
      HolderLookup.RegistryLookup<Enchantment> ench = registries.lookupOrThrow(Registries.ENCHANTMENT);
      ItemEnchantments.Mutable e = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
      put(e, ench, Enchantments.UNBREAKING, d.modifier(Modifier.REINFORCED));
      s.set(DataComponents.ENCHANTMENTS, e.toImmutable());
      s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
      if (d.has(Trait.FIREPROOF)) {
         s.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(registries.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE)));
      }

      s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(false), List.of(d.material(0).id, d.material(1).id), List.of()));
   }

   private static void put(ItemEnchantments.Mutable e, HolderLookup.RegistryLookup<Enchantment> ench, ResourceKey<Enchantment> key, int level) {
      if (level > 0) {
         ench.get(key).ifPresent(h -> e.set(h, level));
      }
   }

   // ---- wear

   /**
    * {@code s} wears by {@code by} in {@code player}'s hands (unless sturdy or reinforced spare it), and gains
    * experience; worn out, it breaks (and stops working until it is repaired).
    */
   public static void wear(ItemStack s, int by, @Nullable ServerPlayer player, RandomSource r) {
      ToolData d = data(s);
      if (d == null || d.broken() || (player != null && player.getAbilities().instabuild)) {
         return;
      }

      int took = 0;
      for (int i = 0; i < by; i++) {
         if (d.has(Trait.STURDY) && r.nextInt(3) == 0 || d.has(Trait.DURITAE) && r.nextInt(4) == 0) {
            continue;
         }

         int reinforced = d.modifier(Modifier.REINFORCED);
         if (reinforced > 0 && r.nextInt(reinforced + 1) != 0) {
            continue;
         }

         took++;
      }

      if (took > 0) {
         int damage = s.getDamageValue() + took;
         if (damage >= s.getMaxDamage()) {
            s.set(Smithing.TOOL_DATA, d.withBroken(true));
            s.setDamageValue(s.getMaxDamage());
            if (player != null) {
               rebuild(s, player.level().registryAccess());
               player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.8F,
                  0.8F);
               player.sendOverlayMessage(Component.translatable("smithing.wildminds.broke", s.getHoverName()).withStyle(ChatFormatting.RED));
            }

            return;
         }

         s.setDamageValue(damage);
      }

      gain(s, 1, player);
   }

   /** {@code s} gains {@code xp} experience; enough, and it goes up a level (a modifier slot more). */
   public static void gain(ItemStack s, int xp, @Nullable ServerPlayer player) {
      ToolData d = data(s);
      if (d == null || d.level() >= ToolData.MAX_LEVEL) {
         return;
      }

      int now = d.xp() + xp;
      int level = d.level();
      boolean up = false;
      while (level < ToolData.MAX_LEVEL && now >= (100 << (level - 1))) {
         now -= 100 << (level - 1);
         level++;
         up = true;
      }

      s.set(Smithing.TOOL_DATA, d.withXp(now, level));
      if (up && player != null) {
         player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.3F);
         player.sendSystemMessage(Component.translatable("smithing.wildminds.level_up", s.getHoverName(), level).withStyle(ChatFormatting.GOLD));
      }
   }

   /** Mends {@code s} by {@code amount} (a broken tool, mended, works again). */
   public static void mend(ItemStack s, int amount, HolderLookup.Provider registries) {
      ToolData d = data(s);
      if (d == null || amount <= 0) {
         return;
      }

      int damage = Math.max(0, s.getDamageValue() - amount);
      if (d.broken()) {
         s.set(Smithing.TOOL_DATA, d.withBroken(false));
         s.setDamageValue(damage);
         rebuild(s, registries);
      } else {
         s.setDamageValue(damage);
      }
   }

   /** How much one unit of its head's material mends a tool. */
   public static int repairUnit(ItemStack s) {
      ToolType type = type(s);
      return Math.max(1, s.getMaxDamage() / (type != null && type.broad() ? 8 : 4));
   }

   /** Its id, for its model's layers. */
   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("wildminds", path);
   }
}
