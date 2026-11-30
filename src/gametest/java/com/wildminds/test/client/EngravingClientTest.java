package com.wildminds.test.client;

import com.wildminds.client.EngravingScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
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
            p.setShiftKeyDown(true);
            UseItemCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND);
         });
         context.waitFor(client -> client.gui.screen() instanceof EngravingScreen);
         context.runOnClient(mc -> {
            var screen = (EngravingScreen)mc.gui.screen();
            var root = (Button)screen.children().getFirst();
            root.onPress(null);
         });
         context.waitTicks(3);
         context.takeScreenshot("wildminds-blade-engraving");
         context.runOnClient(mc -> {
            var screen = (EngravingScreen)mc.gui.screen();
            ((Button)screen.children().stream().filter(w -> w instanceof Button b && b.getMessage().getString().equals("Cut into blade")).findFirst().orElseThrow()).onPress(null);
         });
         context.waitTicks(10);
         server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            if (p.getOffhandItem().getCount() != 1 || !p.getMainHandItem().get(DataComponents.ITEM_MODEL).getPath().endsWith("/cleave")
                  || Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE) - before - 1.5) > 0.001) {
               throw new AssertionError("The selected blade mark, cost and damage must agree");
            }
         });
      }
   }
}
