package com.wildminds.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wildminds.smithing.Rune;
import com.wildminds.smithing.RuneEngraving;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Bake the item's own model, then draw its saved inscription on the two faces. */
final class RuneInlay implements SpecialModelRenderer<List<Integer>> {
   private final boolean diagonal;
   private RuneInlay(boolean diagonal) { this.diagonal = diagonal; }

   static void init() {
      ModelLoadingPlugin.register(plugin -> plugin.modifyItemModelAfterBake().register((base, context) -> {
         String path = context.itemId().getPath();
         boolean handheld = path.endsWith("_sword") || path.endsWith("_axe") || path.endsWith("_pickaxe")
            || path.endsWith("_shovel") || path.endsWith("_hoe");
         var baker = context.bakingContext().blockModelBaker();
         var template = baker.getModel(Identifier.withDefaultNamespace(handheld ? "item/iron_sword" : "item/iron_chestplate"));
         var overlay = new SpecialModelWrapper<>(new RuneInlay(handheld),
            ModelRenderProperties.fromResolvedModel(baker,template,template.getTopTextureSlots()),context.transformation());
         return (state, gear, resolver, display, level, owner, seed) -> {
            base.update(state,gear,resolver,display,level,owner,seed);
            if (gear.has(RuneEngraving.MARKS)) overlay.update(state,gear,resolver,display,level,owner,seed);
         };
      }));
   }
   @Override public List<Integer> extractArgument(ItemStack stack) { return RuneEngraving.marks(stack); }
   @Override public void getExtents(Consumer<Vector3fc> points) {
      points.accept(new Vector3f(.23f,.33f,.46f));
      points.accept(new Vector3f(.92f,.93f,.54f));
   }
   @Override public void submit(List<Integer> marks, PoseStack pose, SubmitNodeCollector nodes,
                                int light, int overlay, boolean foil, int outline) {
      var text = Component.empty();
      marks.forEach(id -> text.append(Rune.ALL.get(id).glyph()));
      for (int side : new int[]{1,-1}) {
         pose.pushPose();
         pose.translate(diagonal ? .48f : .5f, diagonal ? .48f : .5f, .5f+side*.034f);
         if (diagonal) pose.mulPose(Axis.ZP.rotationDegrees(45));
         if (side < 0) pose.mulPose(Axis.YP.rotationDegrees(180));
         float scale = .008f;
         pose.scale(scale,-scale,scale);
         int width = net.minecraft.client.Minecraft.getInstance().font.width(text);
         float x = diagonal ? (side < 0 ? -width : 0) : -width/2f;
         nodes.submitText(pose,x,-4,text.getVisualOrderText(),false,Font.DisplayMode.NORMAL,light,0xffffffff,0,0);
         pose.popPose();
      }
   }
}
