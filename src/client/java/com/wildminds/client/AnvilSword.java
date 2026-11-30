package com.wildminds.client;

import com.mojang.math.Axis;
import com.wildminds.smithing.EngravingAnvil;
import com.wildminds.smithing.RuneEngraving;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

final class AnvilSword {
   private record Placement(ClientLevel level, RuneEngraving.Workpiece work, long until) {}
   private record Drawing(BlockPos pos, float yaw, ItemStackRenderState model, int light) {}
   private static final Map<BlockPos,Placement> ACTIVE = new HashMap<>();
   private static final RenderStateDataKey<List<Drawing>> DRAWINGS = RenderStateDataKey.create();

   static void init() {
      ClientPlayNetworking.registerGlobalReceiver(RuneEngraving.Workpiece.TYPE,(work,ctx) -> {
         var level = ctx.client().level;
         if (level != null) ACTIVE.put(work.pos(),new Placement(level,work,level.getGameTime()+work.ticks()));
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> ACTIVE.values().removeIf(p ->
         mc.level != p.level || p.level.getGameTime() >= p.until || !p.level.getBlockState(p.work.pos()).is(EngravingAnvil.BLOCK)));
      LevelExtractionEvents.END_EXTRACTION.register(ctx -> {
         var mc = Minecraft.getInstance();
         var draws = new ArrayList<Drawing>();
         var selection = mc.gui.screen() instanceof EngravingScreen s && s.selectedSword().is(ItemTags.SWORDS) ? s : null;
         for (var p : ACTIVE.values()) {
            if (p.level == ctx.level() && (selection == null || !selection.station.equals(p.work.pos())))
               extract(draws,ctx.level(),p.work.pos(),p.work.sword());
         }
         if (selection != null) extract(draws,ctx.level(),selection.station,selection.selectedSword());
         ctx.levelState().setData(DRAWINGS,draws);
      });
      LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
         var camera = ctx.levelState().cameraRenderState.pos;
         var pose = ctx.poseStack();
         for (var d : ctx.levelState().getDataOrDefault(DRAWINGS,List.of())) {
            var bounds = d.model.getModelBoundingBox();
            var center = bounds.getCenter();
            pose.pushPose();
            pose.translate(d.pos.getX()+.5-camera.x,d.pos.getY()+14.01/16-camera.y,d.pos.getZ()+.5-camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(d.yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.ZP.rotationDegrees(45));
            float scale = (float)(.85/Math.max(.01,Math.max(bounds.getXsize(),bounds.getYsize())));
            pose.scale(scale,scale,scale);
            pose.translate(-center.x,-center.y,-bounds.minZ);
            d.model.submit(pose,ctx.submitNodeCollector(),d.light,OverlayTexture.NO_OVERLAY,0);
            pose.popPose();
         }
      });
   }

   private static void extract(List<Drawing> draws, ClientLevel level, BlockPos pos, ItemStack stack) {
      var station = level.getBlockState(pos);
      if (!station.is(EngravingAnvil.BLOCK)) return;
      var model = new ItemStackRenderState();
      Minecraft.getInstance().getItemModelResolver().updateForTopItem(model,stack,ItemDisplayContext.NONE,level,null,0);
      if (!model.isEmpty()) draws.add(new Drawing(pos,-station.getValue(HorizontalDirectionalBlock.FACING).toYRot(),
         model,LightCoordsUtil.getLightCoords(level,pos.above())));
   }

   static boolean hideInHand(ItemStack stack, ItemDisplayContext display, ItemOwner owner) {
      if (!(display.firstPerson() || display == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || display == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
         || !(owner instanceof Player player) || !stack.is(ItemTags.SWORDS)
         || display.leftHand() != (player.getMainArm() == HumanoidArm.LEFT)) return false;
      var mc = Minecraft.getInstance();
      if (player == mc.player && mc.gui.screen() instanceof EngravingScreen screen
         && screen.selectedSword().getItem() == stack.getItem()) return true;
      for (var p : ACTIVE.values()) {
         var w = p.work;
         if (player.level() == p.level && player.getId() == w.smith() && player.getInventory().getSelectedSlot() == w.slot()
               && stack.getItem() == w.sword().getItem()) return true;
      }
      return false;
   }
}
