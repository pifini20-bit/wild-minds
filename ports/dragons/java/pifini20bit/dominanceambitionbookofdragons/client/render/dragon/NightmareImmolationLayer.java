package pifini20bit.dominanceambitionbookofdragons.client.render.dragon;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.membrane.MembranePanel;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.render.CompiledBodies;
import com.wildminds.liveengine.render.FaunaLayer;
import com.wildminds.liveengine.render.ModelAssets;
import com.wildminds.liveengine.render.RenderContext;
import com.wildminds.liveengine.render.WornModels;
import com.wildminds.liveengine.render.CompiledBodies.Body;
import com.wildminds.liveengine.render.cpu.ModelCpuSkin;
import com.wildminds.liveengine.render.layer.BoneAudience;
import com.wildminds.liveengine.render.layer.WornMembranes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.MonstrousnightmareEntity;
import pifini20bit.dominanceambitionbookofdragons.particle.ModParticles;

public class NightmareImmolationLayer<T extends FaunaBase> implements FaunaLayer<T>, BoneAudience {
   private static final String COAT_MODEL = "monstrous_nightmare_coat";
   private static final Identifier COAT_TEXTURE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/entity/dragon/vfx/nightmare_coat.png"
   );
   private static final int FIRE_LIGHT = 15728880;
   private static final float UPWARD = 0.45F;
   private static final float MIN_FACE_PIXELS = 6.0F;
   private static final float FLAME_ODDS = 0.12F;
   private static final float MEMBRANE_LIFT = 0.0625F;
   private static final float FLAMES_PER_PANEL = 0.6F;
   private static final Predicate<MembranePanel> WINGS = panel -> panel.corner()[0].toLowerCase(Locale.ROOT).contains("wing");
   private static final Map<Integer, Integer> LAST_TICK = new HashMap<>();
   private final Map<Rig, Skeleton> coats = new WeakHashMap<>();

   @Nullable
   private static Model coatModel(FaunaBase entity) {
      Body body = CompiledBodies.of(entity.getId(), entity.speciesId());
      return body == null ? null : CompiledBodies.worn(body, "monstrous_nightmare_coat");
   }

   private Skeleton coat(T entity) {
      Body body = CompiledBodies.of(entity.getId(), entity.speciesId());
      return body == null ? null : this.coats.computeIfAbsent(body.rig(), rig -> {
         Model model = CompiledBodies.worn(body, "monstrous_nightmare_coat");
         return model == null ? null : new Skeleton(ModelAssets.drawn(model, rig));
      });
   }

   public void preRender(RenderContext<T> context) {
   }

   public void render(RenderContext<T> context) {
      T entity = (T)context.animatable();
      if (entity instanceof MonstrousnightmareEntity nightmare && nightmare.isSelfImmolating()) {
         Skeleton coat = this.coat(entity);
         if (coat != null) {
            RenderType type = net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(COAT_TEXTURE);
            float r = context.red();
            float g = context.green();
            float b = context.blue();
            float a = context.alpha();
            PoseStack root = new PoseStack();
            root.last().pose().set(context.renderer().modelRenderTranslations());
            root.last().normal().set(context.renderer().modelRenderNormal());
            Model model = coatModel(entity);
            if (model == null
               || !ModelCpuSkin.drawBody(
                  entity, context.partialTick(), model, List.of(), context.skeleton().rig(), type, root, 15728880, context.packedOverlay(), r, g, b, a,
                  context.multiBufferSource()
               )) {
               WornModels.drawCpu(
                  entity.getId(), coat, root.last(), context.multiBufferSource().getBuffer(type), 15728880, context.packedOverlay(), r, g, b, a
               );
            }

            WornMembranes.draw(context, WINGS, 0.0625F, context.multiBufferSource().getBuffer(type), 15728880, context.packedOverlay());
            letUpFlames(entity, context.skeleton(), coat, context.partialTick());
         }
      } else {
         LAST_TICK.remove(entity.getId());
      }
   }

   private static void letUpFlames(FaunaBase entity, Skeleton body, Skeleton coat, float partialTick) {
      Integer last = LAST_TICK.put(entity.getId(), entity.tickCount);
      int ticks = last == null ? 1 : Math.min(3, entity.tickCount - last);
      Vec3 drawn = entity.getPosition(partialTick);
      RandomSource random = entity.level().getRandom();
      Consumer<Vec3> flame = at -> entity.level()
         .addParticle((ParticleOptions)ModParticles.NIGHTMARE_JACKET_FLAME.get(), at.x(), at.y, at.z(), 0.0, 0.0, 0.0);

      for (int t = 0; t < ticks; t++) {
         WornModels.upwardPoints(entity.getId(), body, coat, 0.45F, 6.0F, 0.12F, drawn, random, flame);
         WornMembranes.upwardPoints(entity, partialTick, WINGS, 0.0625F, 0.45F, 0.6F, drawn, random, flame);
      }
   }

   public void renderForBone(RenderContext<T> context, Bone bone) {
   }

   public void wantedBones(RenderContext<?> context, Set<String> into) {
   }
}
