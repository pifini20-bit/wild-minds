package com.wildminds.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wildminds.smithing.RuneEngraving;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.special.SpecialModelRenderer;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Bake the item's own model, then draw its saved inscription on the two faces. */
final class RuneInlay implements SpecialModelRenderer<List<Integer>> {
   private final boolean diagonal, blade;
   private final Vector3f min, max;
   private RuneInlay(boolean diagonal, boolean blade, Vector3f min, Vector3f max) {
      this.diagonal = diagonal; this.blade = blade; this.min = min; this.max = max;
   }

   static void init() {
      ModelLoadingPlugin.register(plugin -> plugin.modifyItemModelAfterBake().register((base, context) -> {
         String path = context.itemId().getPath();
         boolean handheld = path.endsWith("_sword") || path.endsWith("_axe") || path.endsWith("_pickaxe")
            || path.endsWith("_shovel") || path.endsWith("_hoe");
         var baker = context.bakingContext().blockModelBaker();
         var source = context.sourceModel() instanceof CuboidItemModelWrapper.Unbaked cuboid ? cuboid : null;
         var modelId = source == null ? Identifier.withDefaultNamespace(handheld ? "item/iron_sword" : "item/iron_chestplate") : source.model();
         var template = baker.getModel(modelId);
         var textures = template.getTopTextureSlots();
         var min = new Vector3f(Float.POSITIVE_INFINITY);
         var max = new Vector3f(Float.NEGATIVE_INFINITY);
         for (var quad : template.bakeTopGeometry(textures,baker,BlockModelRotation.IDENTITY).getAll()) {
            for (int i=0; i<4; i++) {
               min.min(quad.position(i));
               max.max(quad.position(i));
            }
         }
         if (!min.isFinite()) { min.set(0,0,.46875f); max.set(1,1,.53125f); }
         var transform = source == null ? context.transformation() : Transformation.compose(context.transformation(),source.transformation());
         var overlay = new SpecialModelWrapper<>(new RuneInlay(handheld,path.endsWith("_sword"),min,max),
            ModelRenderProperties.fromResolvedModel(baker,template,textures),transform);
         return (state, gear, resolver, display, level, owner, seed) -> {
            if (AnvilSword.hideInHand(gear,display,owner)) return;
            base.update(state,gear,resolver,display,level,owner,seed);
            if (gear.has(RuneEngraving.MARKS)) overlay.update(state,gear,resolver,display,level,owner,seed);
         };
      }));
   }
   @Override public List<Integer> extractArgument(ItemStack stack) { return RuneEngraving.marks(stack); }
   @Override public void getExtents(Consumer<Vector3fc> points) {
      points.accept(min);
      points.accept(max);
   }
   @Override public void submit(List<Integer> marks, PoseStack pose, SubmitNodeCollector nodes,
                                int light, int overlay, boolean foil, int outline) {
      float width = max.x-min.x, height = max.y-min.y;
      int columns = diagonal ? marks.size() : (marks.size()+1)/2;
      int rows = diagonal ? 1 : 2;
      float step = Math.min(width*(diagonal ? .60f : .70f)/columns,height*.52f/rows);
      float size = Math.min(step*.96f,diagonal ? .17f : .26f);
      float cx = (min.x+max.x)/2, cy = (min.y+max.y)/2;
      for (int side : new int[]{1,-1}) {
         pose.pushPose();
         pose.translate(cx,cy,side > 0 ? max.z+.002f : min.z-.002f);
         if (diagonal) pose.mulPose(Axis.ZP.rotationDegrees(45));
         if (side < 0) pose.mulPose(Axis.YP.rotationDegrees(180));
         if (blade) {
            float unit = Math.min(width,height);
            nodes.submitCustomGeometry(pose,RenderTypes.entityCutout(BLADE_TEXTURE),(matrix,vertices) -> {
               // Cell 100 is the paired vine and crescent at the shoulder of the blade.
               etching(vertices,matrix,100,side*(-.075f)*unit,side*.19f*unit,light,overlay);
               for (int i=0; i<marks.size(); i++) {
                  etching(vertices,matrix,marks.get(i),side*(.072f+.095f*i)*unit,.098f*unit,light,overlay);
               }
            });
         } else nodes.submitCustomGeometry(pose,RenderTypes.entityCutout(TEXTURE),(matrix,vertices) -> {
            for (int i=0; i<marks.size(); i++) {
               int row = i/columns, count = Math.min(columns,marks.size()-row*columns);
               float x = diagonal ? side*(i+.5f)*step : (i%columns-(count-1)*.5f)*step;
               float y = diagonal ? 0 : (.5f-row)*size;
               glyph(vertices,matrix,marks.get(i),x,y,size,light,overlay);
            }
         });
         pose.popPose();
      }
   }

   static final Identifier BLADE_TEXTURE = Identifier.fromNamespaceAndPath("wildminds","textures/item/blade_etchings.png");
   private static void etching(VertexConsumer vertices, PoseStack.Pose pose, int id, float x, float size, int light, int overlay) {
      float u = (id%16)/16f, v = (id/16)/8f, r = Math.abs(size)/2;
      float u2 = u+1/16f;
      if (size < 0) { float swap = u; u = u2; u2 = swap; }
      corner(vertices,pose,x-r,r,u,v,light,overlay);
      corner(vertices,pose,x-r,-r,u,v+1/8f,light,overlay);
      corner(vertices,pose,x+r,-r,u2,v+1/8f,light,overlay);
      corner(vertices,pose,x+r,r,u2,v,light,overlay);
   }

   static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("wildminds","textures/item/rune_inlays.png");

   private static void glyph(VertexConsumer vertices, PoseStack.Pose pose, int id, float x, float y,
                             float size, int light, int overlay) {
      float u = (id%16)/16f, v = (id/16)/16f, uvSize = 1/16f, r = size/2;
      corner(vertices,pose,x-r,y+r,u,v,light,overlay);
      corner(vertices,pose,x-r,y-r,u,v+uvSize,light,overlay);
      corner(vertices,pose,x+r,y-r,u+uvSize,v+uvSize,light,overlay);
      corner(vertices,pose,x+r,y+r,u+uvSize,v,light,overlay);
   }
   private static void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v,
                              int light, int overlay) {
      out.addVertex(pose,x,y,0).setColor(0xffffffff).setUv(u,v).setOverlay(overlay).setLight(light).setNormal(pose,0,0,1);
   }
}
