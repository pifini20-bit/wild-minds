package com.wildminds.test.client;

import com.wildminds.client.EngravingScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import com.wildminds.smithing.EngravingAnvil;
import com.wildminds.smithing.Rune;
import com.wildminds.smithing.RuneEngraving;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class EngravingClientTest implements FabricClientGameTest {
   @Override public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(getClass().getSimpleName())) return;
      try (var world = context.worldBuilder().create()) {
         var server = world.getServer();
         server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.AMETHYST_SHARD, 2));
         });
         context.waitTicks(10);
         double before = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getAttributeValue(Attributes.ATTACK_DAMAGE));
         server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            var pos = p.blockPosition().north(2);
            p.level().setBlockAndUpdate(pos,EngravingAnvil.BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.EAST));
            var footing = p.blockPosition();
            p.teleportTo(p.getX()+.35,footing.getY()+1,p.getZ());
            p.level().setBlockAndUpdate(footing,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(pos).add(0,.75,0));
            var hit = new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
            UseBlockCallback.EVENT.invoker().interact(p,p.level(),InteractionHand.MAIN_HAND,hit);
         });
         context.waitFor(client -> client.gui.screen() instanceof EngravingScreen);
         context.runOnClient(mc -> {
            var screen = (EngravingScreen)mc.gui.screen();
            var search = (EditBox)screen.children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow();
            search.setValue("Stone");
            press(screen,"Stone");
            search.setValue("Laurel");
            press(screen,"Laurel");
         });
         context.waitTicks(3);
         context.takeScreenshot("wildminds-blade-engraving");
         context.runOnClient(mc -> {
            var screen = (EngravingScreen)mc.gui.screen();
            press(screen,"amethyst");
         });
         context.waitTicks(5);
         context.takeScreenshot("engraving-seal-opening");
         context.waitTicks(6);
         context.takeScreenshot("engraving-graver-tracing");
         context.runOnClient(mc -> checkHand(mc,true));
         server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            if (p.getOffhandItem().getCount() != 1 || !RuneEngraving.marks(p.getMainHandItem()).equals(java.util.List.of(10,99))
                  || Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE) - before - Rune.ALL.get(10).power(true,0)) > 0.001) {
               throw new AssertionError("The selected blade mark, cost and damage must agree");
            }
         });
         context.waitTicks(12);
         context.takeScreenshot("wildminds-anvil-and-inlay");
         context.waitTicks(5);
         context.takeScreenshot("engraving-seal-release");
         server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            var pos = p.blockPosition().below().north(2);
            p.level().sendParticles(EngravingAnvil.FRACTURE,pos.getX()+.5,pos.getY()+.94,pos.getZ()+.5,1,0,0,0,0);
         });
         context.waitTicks(18);
         context.takeScreenshot("engraving-fractured-seal");
         context.runOnClient(mc -> checkHand(mc,false));
         context.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.Screen(
               net.minecraft.network.chat.Component.literal("Rune inlays")) {
            @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float tick) {
               var samples = java.util.List.of(Items.IRON_SWORD,Items.BREAD,Items.STONE);
               g.fill(0,0,width,height,0xff231e29);
               for (int i=0; i<samples.size(); i++) {
                  var item = new ItemStack(samples.get(i));
                  item.set(RuneEngraving.MARKS,java.util.List.of(10,99,20,33,66));
                  g.pose().pushMatrix();
                  g.pose().translate(width/2f-130+92*i,height/2f-40);
                  g.pose().scale(5f,5f);
                  g.item(item,0,0);
                  g.pose().popMatrix();
               }
            }
         }));
         context.waitTicks(3);
         context.takeScreenshot("wildminds-five-rune-items");
      }
   }
   private static void checkHand(net.minecraft.client.Minecraft mc, boolean onAnvil) {
      var model = new net.minecraft.client.renderer.item.ItemStackRenderState();
      mc.getItemModelResolver().updateForLiving(model,mc.player.getMainHandItem(),
         net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,mc.player);
      if (model.isEmpty() != onAnvil) throw new AssertionError("Sword must appear in only one place during a cut");
   }

   private static void press(EngravingScreen screen, String suffix) {
      ((Button)screen.children().stream().filter(w -> w instanceof Button b && b.visible && b.active &&
         b.getMessage().getString().endsWith(suffix)).findFirst().orElseThrow()).onPress(null);
   }
}
