package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import org.joml.Matrix4fStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.BoneMatrices;
import com.wildminds.liveengine.body.BodyPlan;
import com.wildminds.liveengine.body.BodyPlans;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.compat.Verts;
import com.wildminds.liveengine.genetics.client.GeneticsTextureCache;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.CompiledBodies;
import com.wildminds.liveengine.render.ModelMesh;
import com.wildminds.liveengine.render.CompiledBodies.Body;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderType;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public final class DragonPortrait {
   private static final Logger LOGGER = Logs.get("DragonPortrait");
   private static final int SIZE = 128;
   private static final float YAW = 145.0F;
   private static final float PITCH = 12.0F;
   private static final float FILL = 0.72F;
   private static final Map<UUID, DragonPortrait.Picture> PICTURES = new HashMap<>();
   private static final Set<Integer> FAILED = new HashSet<>();
   private static final Map<Rig, Skeleton> RESTING = new WeakHashMap<>();
   private static final org.joml.Vector4f CLEAR = new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F);
   private static final ProjectionMatrixBuffer PROJECTION = new ProjectionMatrixBuffer("Dragon portrait");

   private DragonPortrait() {
   }

   public static void clear() {
      for (DragonPortrait.Picture picture : PICTURES.values()) {
         picture.close();
      }

      PICTURES.clear();
      FAILED.clear();
   }

   public static void draw(GuiGraphicsExtractor graphics, UUID uuid, DragonType type, CompoundTag genetics, int x, int y, int w, int h) {
      int size = Math.min(w, h);
      int px = x + (w - size) / 2;
      int py = y + (h - size) / 2;
      DragonPortrait.Picture picture = genetics == null ? null : picture(graphics, uuid, type, genetics);
      if (picture == null) {
         BookRenderHelper.renderScaledTexture(graphics, speciesPortrait(type), px, py, size, size, 128, 128);
      } else {
         // the picture as rendered: its first row is the bottom of the image
         graphics.blit(picture.view(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST), px, py, px + size, py + size, 0.0F, 1.0F, 1.0F, 0.0F);
      }
   }

   private static DragonPortrait.Picture picture(GuiGraphicsExtractor graphics, UUID uuid, DragonType type, CompoundTag genetics) {
      int key = Objects.hash(type, genetics);
      DragonPortrait.Picture known = PICTURES.get(uuid);
      if (known != null && known.key() == key) {
         return known;
      } else if (FAILED.contains(key)) {
         return null;
      } else {
         DragonPortrait.Picture painted = null;

         try {
            painted = paint(type, genetics, key);
         } catch (RuntimeException var10) {
            LOGGER.warn("[DragonPortrait] {} cannot be drawn, showing its species: {}", uuid, var10.toString());
         }

         if (painted == null) {
            FAILED.add(key);
            return null;
         } else {
            if (known != null) {
               known.close();
            }

            PICTURES.put(uuid, painted);
            return painted;
         }
      }
   }

   private static DragonPortrait.Picture paint(DragonType type, CompoundTag genetics, int key) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else if (type.getEntityType().create(mc.level, net.minecraft.world.entity.EntitySpawnReason.LOAD) instanceof DragonBase body) {
         if (!genetics.isEmpty()) {
            body.getEntityData().set(FaunaBase.getGenotypeData(), genetics.copy());
         }

         Body compiled = CompiledBodies.of(body.speciesId());
         if (compiled == null) {
            return null;
         } else {
            Rig rig = compiled.drawn();
            Skeleton model = RESTING.computeIfAbsent(rig, Skeleton::new);
            BoneMatrices layout = BoneMatrices.of(model);
            boolean[] head = headBones(layout, body.speciesId());
            Matrix4f[] palette = layout.newPalette();
            layout.compute(palette);
            ModelMesh mesh = ModelMesh.of(model);
            Matrix4f turn = new Matrix4f().rotateX((float)Math.toRadians(12.0)).rotateY((float)Math.toRadians(145.0));
            float[] bounds = bounds(mesh, palette, head, turn);
            if (bounds == null) {
               return null;
            } else {
               float span = Math.max(bounds[3] - bounds[0], bounds[4] - bounds[1]);
               if (span <= 1.0E-4F) {
                  return null;
               } else {
                  float scale = 92.16F / span;
                  Matrix4f view = new Matrix4f()
                     .translate(64.0F, 64.0F, 0.0F)
                     .scale(scale, -scale, scale)
                     .translate(-(bounds[0] + bounds[3]) / 2.0F, -(bounds[1] + bounds[4]) / 2.0F, -(bounds[2] + bounds[5]) / 2.0F)
                     .mul(turn);
                  Identifier skin = body.hasGenotype()
                     ? GeneticsTextureCache.INSTANCE.getOrCompose(body.getGenotype(), body.speciesId(), null, body.getPaletteDraws())
                     : SpeciesAssets.locate("textures/entity/" + body.speciesId() + "/" + body.speciesId() + "_default.png");
                  return capture(mesh, palette, head, view, skin, key);
               }
            }
         }
      } else {
         return null;
      }
   }

   private static boolean[] headBones(BoneMatrices layout, String species) {
      BodyPlan plan = BodyPlans.of(species);
      List<String> chain = plan.chain("head");
      String root = chain.isEmpty() ? "head0" : chain.get(0);
      boolean[] head = new boolean[layout.size()];

      for (String prefix : plan.prefixes()) {
         int at = layout.indexOf(prefix + root);
         if (at >= 0) {
            head[at] = true;
         }
      }

      for (int i = 0; i < head.length; i++) {
         int parent = layout.parentOf(i);
         if (parent >= 0 && head[parent]) {
            head[i] = true;
         }
      }

      return head;
   }

   private static float[] bounds(ModelMesh mesh, Matrix4f[] palette, boolean[] head, Matrix4f turn) {
      float[] pos = mesh.positions();
      int[] bones = mesh.bones();
      float[] box = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
      Matrix4f m = new Matrix4f();
      Vector3f v = new Vector3f();
      boolean any = false;

      for (int q = 0; q < mesh.quads(); q++) {
         if (head[bones[q]]) {
            turn.mul(palette[bones[q]], m);

            for (int i = 0; i < 4; i++) {
               int p = (q * 4 + i) * 3;
               m.transformPosition(pos[p], pos[p + 1], pos[p + 2], v);
               box[0] = Math.min(box[0], v.x);
               box[1] = Math.min(box[1], v.y);
               box[2] = Math.min(box[2], v.z);
               box[3] = Math.max(box[3], v.x);
               box[4] = Math.max(box[4], v.y);
               box[5] = Math.max(box[5], v.z);
               any = true;
            }
         }
      }

      return any ? box : null;
   }

   /**
    * The head drawn into a picture of its own, 128 pixels square: an orthographic view 128 units across, the model view
    * cleared, lit as an entity in an inventory, the skin's entity cutout type (1.20.1: an offscreen render target, then
    * read back into a texture; 26.2 keeps the rendered texture).
    */
   private static DragonPortrait.Picture capture(ModelMesh mesh, Matrix4f[] palette, boolean[] head, Matrix4f view, Identifier skin, int key) {
      Minecraft mc = Minecraft.getInstance();
      GpuDevice device = RenderSystem.getDevice();
      GpuTexture color = device.createTexture(
         () -> "Dragon portrait", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_SRC, GpuFormat.RGBA8_UNORM, 128, 128, 1, 1
      );
      GpuTexture depth = device.createTexture(() -> "Dragon portrait depth", GpuTexture.USAGE_RENDER_ATTACHMENT, GpuFormat.D32_FLOAT, 128, 128, 1, 1);
      GpuTextureView colorView = device.createTextureView(color);
      GpuTextureView depthView = device.createTextureView(depth);
      device.createCommandEncoder().clearColorAndDepthTextures(color, CLEAR, depth, 1.0);
      GpuTextureView colorBefore = RenderSystem.outputColorTextureOverride;
      GpuTextureView depthBefore = RenderSystem.outputDepthTextureOverride;
      RenderSystem.backupProjectionMatrix();
      RenderSystem.setProjectionMatrix(PROJECTION.getBuffer(new Matrix4f().setOrtho(0.0F, 128.0F, 128.0F, 0.0F, -1000.0F, 1000.0F)), ProjectionType.ORTHOGRAPHIC);
      RenderSystem.outputColorTextureOverride = colorView;
      RenderSystem.outputDepthTextureOverride = depthView;
      Matrix4fStack modelView = RenderSystem.getModelViewStack();
      modelView.pushMatrix();
      modelView.identity();
      mc.gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);

      try {
         SubmitNodeStorage storage = new SubmitNodeStorage();
         storage.submitCustomGeometry(new PoseStack(), net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(skin), (pose, out) -> emit(out, mesh, palette, head, view));
         mc.gameRenderer.featureRenderDispatcher().renderAllFeatures(storage);
      } finally {
         modelView.popMatrix();
         RenderSystem.outputColorTextureOverride = colorBefore;
         RenderSystem.outputDepthTextureOverride = depthBefore;
         RenderSystem.restoreProjectionMatrix();
         depthView.close();
         depth.close();
      }

      return new DragonPortrait.Picture(color, colorView, key);
   }

   private static void emit(VertexConsumer out, ModelMesh mesh, Matrix4f[] palette, boolean[] head, Matrix4f view) {
      float[] pos = mesh.positions();
      float[] nrm = mesh.normals();
      float[] uv = mesh.uv();
      int[] bones = mesh.bones();
      byte[] flips = mesh.flips();
      Matrix3f viewNormal = new Matrix3f(view).invert().transpose();
      Matrix3f identity = new Matrix3f();
      Matrix4f m = new Matrix4f();
      Vector3f n = new Vector3f();
      int light = 15728880;
      int overlay = OverlayTexture.NO_OVERLAY;

      for (int q = 0; q < mesh.quads(); q++) {
         int b = bones[q];
         if (head[b]) {
            view.mul(palette[b], m);
            n.set(nrm[q * 3], nrm[q * 3 + 1], nrm[q * 3 + 2]);
            palette[b].transformDirection(n);
            int f = flips[q];
            if (n.x < 0.0F && (f & 1) != 0) {
               n.x = -n.x;
            }

            if (n.y < 0.0F && (f & 2) != 0) {
               n.y = -n.y;
            }

            if (n.z < 0.0F && (f & 4) != 0) {
               n.z = -n.z;
            }

            viewNormal.transform(n).normalize();

            for (int i = 0; i < 4; i++) {
               int p = (q * 4 + i) * 3;
               int t = (q * 4 + i) * 2;
               Verts.entity(out, m, identity, pos[p], pos[p + 1], pos[p + 2], 1.0F, 1.0F, 1.0F, 1.0F, uv[t], uv[t + 1], overlay, light, n.x, n.y, n.z);
            }
         }
      }
   }

   private static Identifier speciesPortrait(DragonType type) {
      return Identifier.fromNamespaceAndPath(
         "dominanceambitionbookofdragons", "textures/gui/book/dragon_portrait_" + type.getSerializedName().replace("_", "") + ".png"
      );
   }

   private record Picture(GpuTexture texture, GpuTextureView view, int key) {
      void close() {
         this.view.close();
         this.texture.close();
      }
   }
}
