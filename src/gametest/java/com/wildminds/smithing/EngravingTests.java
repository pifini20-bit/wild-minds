package com.wildminds.smithing;

import com.wildminds.test.TestPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public class EngravingTests {
   @GameTest(environment = "minecraft:default")
   public void engravingLimitsAndLegacy(GameTestHelper test) {
      var smith = TestPlayers.inLevel(test,GameType.SURVIVAL,1,2,2,"Runesmith");
      var pos = smith.blockPosition().east();
      smith.level().setBlockAndUpdate(pos,EngravingAnvil.BLOCK.defaultBlockState());
      var shards = new ItemStack(Items.AMETHYST_SHARD,40);
      smith.setItemInHand(InteractionHand.OFF_HAND,shards);
      if (Rune.ALL.size()!=100 || Rune.ALL.stream().map(Rune::name).distinct().count()!=100 ||
            Rune.ALL.stream().map(r -> r.glyph().getString()).distinct().count()!=100) throw new AssertionError("Rune catalogue");
      for (var grade : com.wildminds.job.Quality.values()) {
         var marked = new ItemStack(Items.BREAD);
         grade.stamp(marked);
         if (com.wildminds.job.Quality.on(marked.copy()) != grade) throw new AssertionError("Grade lost on copy");
         int previous = 101;
         for (int size : List.of(0,2,3,4)) {
            int odds = RuneEngraving.successPercent(grade,size);
            if (odds >= previous || odds <= 0) throw new AssertionError("Cut odds must decrease with depth");
            if (size > 0 && grade.ordinal() > 0 && odds <= RuneEngraving.successPercent(
                  com.wildminds.job.Quality.of(grade.ordinal()-1),size)) throw new AssertionError("Rank must improve odds");
            previous = odds;
         }
      }
      for (var item : List.of(Items.IRON_SWORD,Items.BOW,Items.IRON_AXE,Items.IRON_CHESTPLATE,Items.BREAD,Items.DIRT)) {
         int limit = 5;
         var gear = new ItemStack(item, item == Items.BREAD ? 12 : 1);
         smith.setItemInHand(InteractionHand.MAIN_HAND,gear);
         int before = shards.getCount();
         for (int i=1;i<=limit;i++) {
            RuneEngraving.finish(smith,new RuneEngraving.Cut(RuneEngraving.begin(smith,pos),i-1,i), () -> 0);
         }
         if (gear.getCount()!=1 || RuneEngraving.marks(gear).size()!=limit || before-shards.getCount()!=limit-1)
            throw new AssertionError("Wrong rune cap or cost for "+item);
      }
      var legacy = new ItemStack(Items.DIAMOND_SWORD);
      legacy.set(DataComponents.ITEM_MODEL,Identifier.fromNamespaceAndPath("wildminds","engraved/diamond_sword/cleave"));
      smith.setItemInHand(InteractionHand.MAIN_HAND,legacy);
      int before = shards.getCount();
      RuneEngraving.finish(smith,new RuneEngraving.Cut(RuneEngraving.begin(smith,pos),20,10));
      if (shards.getCount()!=before) throw new AssertionError("Duplicate rune consumed a shard");
      var saved = legacy.copy();
      RuneEngraving.finish(smith,new RuneEngraving.Cut(RuneEngraving.begin(smith,pos),20,99), () -> 99);
      if (!ItemStack.isSameItemSameComponents(legacy,saved) || shards.getCount()!=before-1)
         throw new AssertionError("Failed cut changed the item or charged the wrong cost");
      before = shards.getCount();
      RuneEngraving.finish(smith,new RuneEngraving.Cut(RuneEngraving.begin(smith,pos),20,99), () -> 0);
      if (!RuneEngraving.marks(legacy).equals(List.of(10,20,99))) throw new AssertionError("Legacy sword lost its opening pair");
      long token = RuneEngraving.begin(smith,pos);
      smith.level().removeBlock(pos,false);
      RuneEngraving.finish(smith,new RuneEngraving.Cut(token,99,50));
      if (shards.getCount()!=before-1 || RuneEngraving.marks(legacy).size()!=3) throw new AssertionError("Cut without anvil");
      test.succeed();
   }
}
