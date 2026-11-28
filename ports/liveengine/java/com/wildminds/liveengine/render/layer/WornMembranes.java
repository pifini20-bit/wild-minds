package com.wildminds.liveengine.render.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.ModelMath;
import com.wildminds.liveengine.anim.core.model.membrane.MembranePanel;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.BoneMatrices;
import com.wildminds.liveengine.chassis.FaunaAnimator;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.render.BonePalettes;
import com.wildminds.liveengine.render.ModelAssets;
import com.wildminds.liveengine.render.RenderContext;
import com.wildminds.liveengine.render.membrane.MembraneFlex;
import com.wildminds.liveengine.render.membrane.MembraneMesher;
import com.wildminds.liveengine.render.membrane.MembraneProfiles;

public final class WornMembranes {
   private static final MembraneMesher MESHER = new MembraneMesher();
   private static final Map<Model, MembranePanel[]> PANELS = Collections.synchronizedMap(new WeakHashMap<>());

   private WornMembranes() {
   }

   public static <T extends FaunaBase> void draw(
      RenderContext<T> context, Predicate<MembranePanel> worn, float lift, VertexConsumer out, int light, int overlay
   ) {
      T body = (T)context.animatable();
      Skeleton skeleton = context.skeleton();
      Model model = skeleton == null ? null : ModelAssets.modelOf(skeleton.rig());
      BonePalettes.Frame frame = BonePalettes.frame(body.getId());
      if (model != null && model.profiles().length != 0 && frame != null) {
         Rig rig = skeleton.rig();
         Matrix4fc[] rows = rows(frame, context.renderer().modelRenderTranslations());
         MembranePanel[] panels = panels(model, rig);
         MembraneFlex.FrameParams fp = MembraneFlex.beginFrame(body, context.partialTick());
         Vector3f[] corners = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
         Map<String, Matrix4f> anchors = new HashMap<>();

         for (int p = 0; p < panels.length; p++) {
            if (worn.test(panels[p])) {
               Model.Profile profile = model.profiles()[p];
               float height = height(model, rig, rows, profile, fp);
               ModelMath.membraneCorners(model, profile.cube(), rows, corners);
               anchors.clear();
               if (profile.anchor() >= 0) {
                  anchors.put(panels[p].dorsalAnchor(), new Matrix4f(rows[profile.anchor()]));
               }

               MESHER.drawOver(
                  panels[p],
                  anchors,
                  corners[0],
                  corners[1],
                  corners[2],
                  corners[3],
                  height,
                  false,
                  false,
                  upSide(frame.layout(), panels[p]),
                  lift,
                  out,
                  light,
                  overlay
               );
            }
         }
      }
   }

   public static void upwardPoints(
      FaunaBase entity,
      float partialTick,
      Predicate<MembranePanel> worn,
      float lift,
      float minUp,
      float perPanel,
      Vec3 body,
      RandomSource random,
      Consumer<Vec3> out
   ) {
      FaunaAnimator<?> animator = entity.getAnimatorOrNull();
      Skeleton skeleton = animator == null ? null : animator.skeleton();
      Model model = skeleton == null ? null : ModelAssets.modelOf(skeleton.rig());
      BonePalettes.Frame frame = BonePalettes.frame(entity.getId());
      Matrix4f toWorld = BonePalettes.modelToWorld(entity.getId());
      if (model != null && model.profiles().length != 0 && frame != null && toWorld != null) {
         Rig rig = skeleton.rig();
         Matrix4fc[] rows = rows(frame, toWorld);
         MembranePanel[] panels = panels(model, rig);
         MembraneFlex.FrameParams fp = MembraneFlex.beginFrame(entity, partialTick);
         Vector3f[] corners = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
         Vector3f dorsal = new Vector3f();
         Vector3f point = new Vector3f();

         for (int p = 0; p < panels.length; p++) {
            Model.Profile profile = model.profiles()[p];
            int count = (int)perPanel + (random.nextFloat() < perPanel - (int)perPanel ? 1 : 0);
            if (count != 0 && worn.test(panels[p])) {
               float height = height(model, rig, rows, profile, fp);
               ModelMath.membraneCorners(model, profile.cube(), rows, corners);
               ModelMath.dorsal(profile, rows, corners[0], corners[1], corners[3], dorsal);
               float side = upSide(frame.layout(), panels[p]);
               if (!(dorsal.y() * side < minUp)) {
                  for (int k = 0; k < count; k++) {
                     ModelMath.membranePoint(profile, corners, dorsal, height, side * lift, random.nextFloat(), random.nextFloat(), point);
                     out.accept(new Vec3(body.x + point.x(), body.y + point.y(), body.z + point.z()));
                  }
               }
            }
         }
      }
   }

   private static Matrix4fc[] rows(BonePalettes.Frame frame, Matrix4fc root) {
      Matrix4fc[] local = MembraneProfiles.rows(frame);
      Matrix4fc[] rows = new Matrix4fc[local.length];

      for (int i = 0; i < local.length; i++) {
         rows[i] = local[i] == null ? null : new Matrix4f(root).mul(local[i]);
      }

      return rows;
   }

   private static float height(Model model, Rig rig, Matrix4fc[] rows, Model.Profile profile, MembraneFlex.FrameParams fp) {
      int cube = profile.cube();
      Vector3f p1 = ModelMath.corner(model, model.cubeCorner(cube, 0), rows, new Vector3f());
      Vector3f p2 = ModelMath.corner(model, model.cubeCorner(cube, 1), rows, new Vector3f());
      Vector3f p4 = ModelMath.corner(model, model.cubeCorner(cube, 3), rows, new Vector3f());
      Vector3f fa = null;
      Vector3f fb = null;
      Vector3f fd = null;
      if (profile.foldRef() != null) {
         fa = ModelMath.point(rig, rows, profile.foldRef()[0], new Vector3f());
         fb = ModelMath.point(rig, rows, profile.foldRef()[1], new Vector3f());
         fd = ModelMath.point(rig, rows, profile.foldRef()[2], new Vector3f());
      }

      return MembraneFlex.creaseHeight(profile.phase(), profile.restRatio(), p1, p2, p4, fa, fb, fd, fp) * profile.peakScale();
   }

   static float upSide(BoneMatrices layout, MembranePanel panel) {
      int anchor = layout.indexOf(panel.dorsalAnchor());
      float[] d = panel.localDorsal();
      if (anchor >= 0 && d != null) {
         Quaternionf turn = new Quaternionf();

         for (int b = anchor; b >= 0; b = layout.parentOf(b)) {
            Bone rest = layout.bone(b);
            turn.premul(new Quaternionf().rotateZ(rest.restZ()).rotateY(rest.restY()).rotateX(rest.restX()));
         }

         return turn.transform(new Vector3f(d[0], d[1], d[2])).y() < 0.0F ? -1.0F : 1.0F;
      } else {
         return 1.0F;
      }
   }

   static MembranePanel[] panels(Model model, Rig rig) {
      return PANELS.computeIfAbsent(
         model,
         m -> {
            Model.Profile[] profiles = m.profiles();
            MembranePanel[] out = new MembranePanel[profiles.length];

            for (int p = 0; p < profiles.length; p++) {
               Model.Profile profile = profiles[p];
               String[] corners = new String[4];
               float[][] top = new float[4][2];
               float[][] bottom = new float[4][2];

               for (int k = 0; k < 4; k++) {
                  int follow = m.follow(m.cubeCorner(profile.cube(), k));
                  corners[k] = follow < rig.size() ? rig.bone(follow).name() : "";
                  top[k][0] = m.u(profile.cube(), 4, k);
                  top[k][1] = m.v(profile.cube(), 4, k);
                  bottom[k][0] = m.u(profile.cube(), 5, k);
                  bottom[k][1] = m.v(profile.cube(), 5, k);
               }

               String[] fold = null;
               if (profile.foldRef() != null) {
                  fold = new String[3];

                  for (int k = 0; k < 3; k++) {
                     fold[k] = ModelMath.pointName(rig, profile.foldRef()[k]);
                  }
               }

               boolean tip = false;

               for (String c : corners) {
                  tip |= c.toLowerCase(Locale.ROOT).contains("fingertip");
               }

               out[p] = new MembranePanel(
                  corners,
                  top,
                  bottom,
                  new float[]{profile.dorsalX(), profile.dorsalY(), profile.dorsalZ()},
                  profile.restRatio(),
                  fold,
                  tip,
                  profile.anchor() < 0 ? corners[0] : rig.bone(profile.anchor()).name(),
                  profile.creasePeak(),
                  profile.uStart(),
                  profile.uEnd()
               );
            }

            return out;
         }
      );
   }
}
