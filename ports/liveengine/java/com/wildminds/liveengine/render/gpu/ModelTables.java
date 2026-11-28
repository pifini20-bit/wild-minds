package com.wildminds.liveengine.render.gpu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryUtil;
import com.wildminds.liveengine.anim.core.model.Model;

public final class ModelTables implements AutoCloseable {
   public static final int GRID = 2;
   public static final int CUBE_TEXELS = 7;
   public static final int FACE_TEXELS = 18;
   public static final int PROFILE_TEXELS = 2;
   public static final int CORNER_UNIT = 4;
   public static final int CUBE_UNIT = 5;
   public static final int FACE_UNIT = 6;
   public static final int PROFILE_UNIT = 7;
   private static final Map<Model, ModelTables> TABLES = Collections.synchronizedMap(new IdentityHashMap<>());
   private final Model model;
   private final int[] buffers = new int[4];
   private final int[] textures = new int[4];

   public static ModelTables of(Model model) {
      RenderSystem.assertOnRenderThread();
      return TABLES.computeIfAbsent(model, ModelTables::new);
   }

   public static void clear() {
      synchronized (TABLES) {
         for (ModelTables t : TABLES.values()) {
            t.close();
         }

         TABLES.clear();
      }
   }

   public static int cached() {
      return TABLES.size();
   }

   private ModelTables(Model model) {
      this.model = model;
      int corners = model.corners();
      ByteBuffer corner = MemoryUtil.memAlloc(Math.max(1, corners) * 16);

      for (int i = 0; i < corners; i++) {
         corner.putFloat(model.pointX(i)).putFloat(model.pointY(i)).putFloat(model.pointZ(i)).putFloat(model.follow(i));
      }

      int cubes = model.cubes();
      ByteBuffer cube = MemoryUtil.memAlloc(Math.max(1, cubes) * 7 * 16);
      ByteBuffer face = MemoryUtil.memAlloc(Math.max(1, cubes) * 18 * 16);

      for (int c = 0; c < cubes; c++) {
         for (int f = 0; f < 6; f++) {
            for (int k = 0; k < 4; k++) {
               cube.putInt(model.faceCorner(c, f, k));
            }
         }

         cube.putInt(model.faceMask(c)).putInt(model.flips(c)).putInt(model.profileOf(c)).putInt(model.boneOf(c));

         for (int f = 0; f < 6; f++) {
            for (int k = 0; k < 4; k++) {
               face.putFloat(model.u(c, f, k)).putFloat(model.v(c, f, k));
            }

            face.putFloat(model.normal(c, f, 0)).putFloat(model.normal(c, f, 1)).putFloat(model.normal(c, f, 2)).putFloat(0.0F);
         }
      }

      Model.Profile[] profiles = model.profiles();
      ByteBuffer profile = MemoryUtil.memAlloc(Math.max(1, profiles.length) * 2 * 16);

      for (Model.Profile p : profiles) {
         profile.putFloat(p.anchor()).putFloat(p.dorsalX()).putFloat(p.dorsalY()).putFloat(p.dorsalZ());
         int flags = (p.pinU0() ? 1 : 0) | (p.pinU1() ? 2 : 0) | (p.edgeExtension() ? 4 : 0);
         profile.putFloat(p.creasePeak()).putFloat(p.uStart()).putFloat(p.uEnd()).putFloat(flags);
      }

      try {
         this.upload(0, corner, 34836);
         this.upload(1, cube, 36226);
         this.upload(2, face, 34836);
         this.upload(3, profile, 34836);
      } finally {
         MemoryUtil.memFree(corner);
         MemoryUtil.memFree(cube);
         MemoryUtil.memFree(face);
         MemoryUtil.memFree(profile);
      }
   }

   private void upload(int slot, ByteBuffer data, int format) {
      data.position(0).limit(data.capacity());
      this.buffers[slot] = GL15.glGenBuffers();
      GL15.glBindBuffer(35882, this.buffers[slot]);
      GL15.glBufferData(35882, data, 35044);
      GL15.glBindBuffer(35882, 0);
      this.textures[slot] = GL11.glGenTextures();
      int previous = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33988 + slot);
      GL11.glBindTexture(35882, this.textures[slot]);
      GL31.glTexBuffer(35882, format, this.buffers[slot]);
      GL11.glBindTexture(35882, 0);
      GlStateManager._activeTexture(previous);
   }

   public void bind() {
      int previous = GlStateManager._getActiveTexture();

      for (int slot = 0; slot < 4; slot++) {
         GlStateManager._activeTexture(33988 + slot);
         GL11.glBindTexture(35882, this.textures[slot]);
      }

      GlStateManager._activeTexture(previous);
   }

   public static void release() {
      int previous = GlStateManager._getActiveTexture();

      for (int slot = 0; slot < 4; slot++) {
         GlStateManager._activeTexture(33988 + slot);
         GL11.glBindTexture(35882, 0);
      }

      GlStateManager._activeTexture(previous);
   }

   public Model model() {
      return this.model;
   }

   public static int triangleVertices(int range) {
      return switch (range) {
         case 2 -> 144;
         case 3 -> 72;
         default -> 36;
      };
   }

   public static int quadVertices(int range) {
      return switch (range) {
         case 2 -> 96;
         case 3 -> 48;
         default -> 24;
      };
   }

   public int quadVertexCount() {
      int n = 0;

      for (int r = 0; r < 4; r++) {
         n += this.model.rangeCount(r) * quadVertices(r);
      }

      return n;
   }

   @Override
   public void close() {
      for (int slot = 0; slot < 4; slot++) {
         if (this.textures[slot] != 0) {
            GL11.glDeleteTextures(this.textures[slot]);
         }

         if (this.buffers[slot] != 0) {
            GL15.glDeleteBuffers(this.buffers[slot]);
         }

         this.textures[slot] = 0;
         this.buffers[slot] = 0;
      }
   }
}
