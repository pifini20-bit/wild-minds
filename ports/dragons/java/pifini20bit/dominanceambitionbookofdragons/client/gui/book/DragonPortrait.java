package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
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

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import pifini20bit.dominanceambitionbookofdragons.compat.ModelView;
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

   private DragonPortrait() {
   }

   public static void clear() {
      for (DragonPortrait.Picture picture : PICTURES.values()) {
         Minecraft.getInstance().getTextureManager().release(picture.texture());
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
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, picture.texture(), px, py, (float) (0.0F), (float) (0.0F), size, size, 128, 128, 128, 128);
         RenderSystem.disableBlend();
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
         graphics.flush();
         NativeImage image = null;

         try {
            image = paint(type, genetics);
         } catch (RuntimeException var10) {
            LOGGER.warn("[DragonPortrait] {} cannot be drawn, showing its species: {}", uuid, var10.toString());
         }

         if (image == null) {
            FAILED.add(key);
            return null;
         } else {
            Minecraft mc = Minecraft.getInstance();
            Identifier texture = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "portrait/" + uuid);
            mc.getTextureManager().release(texture);
            mc.getTextureManager().register(texture, new DynamicTexture(() -> "liveengine", image));
            DragonPortrait.Picture picture = new DragonPortrait.Picture(texture, key);
            PICTURES.put(uuid, picture);
            return picture;
         }
      }
   }

   private static NativeImage paint(DragonType type, CompoundTag genetics) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else if (type.getEntityType().create(mc.level) instanceof DragonBase body) {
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
                  return capture(mesh, palette, head, view, skin);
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

   private static NativeImage capture(ModelMesh mesh, Matrix4f[] palette, boolean[] head, Matrix4f view, Identifier skin) {
      Minecraft mc = Minecraft.getInstance();
      boolean clipped = GL11.glIsEnabled(3089);
      int[] clip = new int[4];
      if (clipped) {
         GL11.glGetIntegerv(3088, clip);
      }

      RenderSystem.disableScissor();
      int drawing = GL11.glGetInteger(36006);
      int[] viewport = new int[4];
      GL11.glGetIntegerv(2978, viewport);

      NativeImage var10;
      try {
         var10 = captureUnclipped(mc, mesh, palette, head, view, skin);
      } finally {
         GlStateManager._glBindFramebuffer(36160, drawing);
         RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
         if (clipped) {
            RenderSystem.enableScissor(clip[0], clip[1], clip[2], clip[3]);
         }
      }

      return var10;
   }

   private static NativeImage captureUnclipped(Minecraft mc, ModelMesh mesh, Matrix4f[] palette, boolean[] head, Matrix4f view, Identifier skin) {
      TextureTarget target = new TextureTarget(128, 128, true, Minecraft.ON_OSX);
      target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      RenderSystem.backupProjectionMatrix();
      RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 128.0F, 128.0F, 0.0F, -1000.0F, 1000.0F), VertexSorting.ORTHOGRAPHIC_Z);
      ModelView.pushIdentity();
      Lighting.setupForEntityInInventory();

      NativeImage var10;
      try {
         BufferSource buffers = mc.renderBuffers().bufferSource();
         VertexConsumer out = buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(skin));
         emit(out, mesh, palette, head, view);
         buffers.endBatch();
         NativeImage image = new NativeImage(128, 128, false);
         RenderSystem.bindTexture(target.getColorTextureId());
         image.downloadTexture(0, false);
         image.flipY();
         var10 = image;
      } finally {
         Lighting.setupFor3DItems();
         ModelView.pop();
         RenderSystem.restoreProjectionMatrix();
         target.destroyBuffers();
         mc.getMainRenderTarget().bindWrite(true);
      }

      return var10;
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

   private record Picture(Identifier texture, int key) {
   }
}
