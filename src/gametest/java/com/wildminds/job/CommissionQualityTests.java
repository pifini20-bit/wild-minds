package com.wildminds.job;

import com.mojang.serialization.JsonOps;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public class CommissionQualityTests {
   @GameTest(environment = "wildminds-test:day")
   public void exceptionalCommissionRewards(GameTestHelper test) {
      var level = test.getLevel();
      var maker = test.spawn(EntityTypes.VILLAGER, 1, 2, 1);
      maker.setVillagerData(maker.getVillagerData().withProfession(level.registryAccess(), Workstations.BAKER));
      var enchants = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
      var eater = test.spawn(EntityTypes.COW, 2, 2, 1);
      var sharpness = enchants.getOrThrow(Enchantments.SHARPNESS);
      var protection = enchants.getOrThrow(Enchantments.PROTECTION);
      test.assertTrue(Quality.grade(7, false) == Quality.MASTERWORK, "Ordinary stock keeps its original ceiling");
      for (int i = 0; i < 3; i++) {
         var grade = Quality.grade(5 + 0.75 * i, true);
         test.assertTrue(grade.ordinal() == 5 + i, "Commission threshold " + i);
         var sword = grade.apply(level, maker, new ItemStack(Items.IRON_SWORD));
         new Extras(false, 1, "minecraft:sharpness", 1, -1, "Ada").apply(level, sword);
         test.assertTrue(sword.getEnchantments().getLevel(sharpness) == 6 + i, "Requested enchant preserves bonus");
         var armour = grade.apply(level, maker, new ItemStack(Items.IRON_CHESTPLATE));
         test.assertTrue(armour.getEnchantments().getLevel(protection) == 5 + i, "Protection bonus");
         test.assertTrue(sword.has(DataComponents.UNBREAKABLE) == (i == 2), "Top grade durability");
         test.assertTrue(sword.has(DataComponents.DEATH_PROTECTION) == (i == 2), "Unique grade property");
         test.assertTrue(sword.has(DataComponents.DAMAGE_RESISTANT) == (i > 0), "Dropped item resistance");
         var bread = grade.apply(level, maker, new ItemStack(Items.BREAD, 3));
         test.assertTrue(bread.getCount() == 6 + i, "Baker's yield");
         eater.removeAllEffects();
         bread.get(DataComponents.CONSUMABLE).onConsume(level, eater, bread);
         test.assertTrue(eater.hasEffect(MobEffects.REGENERATION), "Eating grants regeneration");
         test.assertTrue(eater.getEffect(MobEffects.REGENERATION).getAmplifier() == (i == 2 ? 1 : 0), "Food potency");
         test.assertTrue(eater.hasEffect(MobEffects.ABSORPTION) == (i > 0), "Higher grades grant absorption");
      }

      var cake = Quality.MYTHIC.apply(level, maker, new ItemStack(Items.CAKE));
      eater.removeAllEffects();
      cake.get(DataComponents.CONSUMABLE).onConsume(level, eater, cake);
      test.assertTrue(eater.hasEffect(MobEffects.ABSORPTION), "A commissioned cake can be eaten in hand");
      var dyed = new Extras(false, 1, "", 0, 3, "Guild").apply(level, Quality.MYTHIC.apply(level, maker, new ItemStack(Items.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE))));
      test.assertTrue(dyed.has(DataComponents.DAMAGE_RESISTANT) && dyed.has(DataComponents.LORE), "Colour preserves grade and engraving");

      var work = Work.of(maker);
      work.made("bread", Quality.FINE);
      var order = new Work.Order(UUID.randomUUID(), "Patron", "bread", 2, 1, 3, 0).made(Quality.EXISTENCE);
      var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
      var saved = Work.Order.CODEC.encodeStart(ops, order).getOrThrow();
      var loaded = Work.Order.CODEC.parse(ops, saved).getOrThrow();
      test.assertTrue(work.deliveryGrade("bread", 0, 2, loaded.grades()) == Quality.FINE, "Legacy batch");
      test.assertTrue(work.deliveryGrade("bread", 1, 2, loaded.grades()) == Quality.EXISTENCE, "Reserved batch survives saving");
      maker.discard();
      eater.discard();
      test.succeed();
   }
}
