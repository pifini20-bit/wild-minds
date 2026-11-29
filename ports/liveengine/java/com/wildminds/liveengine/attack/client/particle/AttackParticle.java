package com.wildminds.liveengine.attack.client.particle;

import com.mojang.blaze3d.opengl.GlStateManager.DestFactor;
import com.mojang.blaze3d.opengl.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.attack.AttackManager;
import com.wildminds.liveengine.attack.data.AttackDefinition;
import com.wildminds.liveengine.attack.data.EmitterConfig;
import com.wildminds.liveengine.attack.data.VisualEmitter;
import com.wildminds.liveengine.attack.data.impact.ExtinguishImpact;
import com.wildminds.liveengine.attack.data.render.BillboardRender;
import com.wildminds.liveengine.attack.data.render.PixelQuadRender;
import com.wildminds.liveengine.attack.movement.WindMod;
import com.wildminds.liveengine.attack.sim.BreathParticle;
import com.wildminds.liveengine.attack.sim.BreathStepper;
import com.wildminds.liveengine.config.WindSettings;
import com.wildminds.liveengine.interop.Winds;
import com.wildminds.liveengine.render.cpu.CpuParticle;

public class AttackParticle extends CpuParticle {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("liveengine", "textures/particle/white_pixel.png");
   private final BreathParticle state;
   private final boolean additive;
   @Nullable
   private final BillboardRender sprite;
   private final boolean collides;
   private final Identifier attackId;
   private final boolean emissive;
   private final float shaderAlpha;
   private static final Map<Identifier, Set<AttackParticle>> LIVE = new HashMap<>();
   private static int births;
   private static final int SWEEP_EVERY = 512;
   private final boolean sourceAnchored;
   private final boolean projectileAnchored;
   private final boolean hasExtinguish;

   public static void clearNear(Identifier attackId, double x, double y, double z, float radius) {
      Set<AttackParticle> live = LIVE.get(attackId);
      if (live != null) {
         double r2 = (double)radius * radius;

         for (AttackParticle p : new ArrayList<>(live)) {
            double dx = p.x - x;
            double dy = p.y - y;
            double dz = p.z - z;
            if (!p.isAlive() || dx * dx + dy * dy + dz * dz <= r2) {
               p.remove();
            }
         }
      }
   }

   public void remove() {
      super.remove();
      Set<AttackParticle> live = LIVE.get(this.attackId);
      if (live != null && live.remove(this) && live.isEmpty()) {
         LIVE.remove(this.attackId);
      }
   }

   protected AttackParticle(
      ClientLevel level,
      double x,
      double y,
      double z,
      double xSpeed,
      double ySpeed,
      double zSpeed,
      VisualEmitter emitter,
      int emitterIndex,
      boolean hasExtinguish,
      float scale,
      long seed,
      Identifier attackId
   ) {
      super(level, x, y, z);
      this.attackId = attackId;
      if (++births % 512 == 0) {
         LIVE.values().forEach(set -> set.removeIf(q -> !q.isAlive()));
      }

      LIVE.computeIfAbsent(attackId, k -> new HashSet<>()).add(this);
      this.state = BreathStepper.begin(emitter, x, y, z, xSpeed, ySpeed, zSpeed, scale, emitterIndex, seed);
      this.xd = this.state.vx;
      this.yd = this.state.vy;
      this.zd = this.state.vz;
      this.sourceAnchored = emitter.isSourceAnchored();
      this.projectileAnchored = emitter.isProjectileAnchored();
      this.hasExtinguish = hasExtinguish;
      this.lifetime = this.state.life;
      this.collides = emitter.sim().collide();
      this.hasPhysics = this.collides;
      this.gravity = 0.0F;
      this.sprite = emitter.render() instanceof BillboardRender b ? b : null;
      this.additive = this.sprite != null
         ? "additive".equals(this.sprite.blend())
         : !(emitter.render() instanceof PixelQuadRender quad && !"additive".equals(quad.blend()));
      this.emissive = !(emitter.render() instanceof PixelQuadRender quadx && !quadx.emissive());
      this.shaderAlpha = emitter.render() instanceof PixelQuadRender quadxx ? quadxx.shaderAlpha() : (this.sprite != null ? this.sprite.shaderAlpha() : 1.0F);
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      this.state.px = this.xo;
      this.state.py = this.yo;
      this.state.pz = this.zo;
      this.state.x = this.x;
      this.state.y = this.y;
      this.state.z = this.z;
      if (!BreathStepper.tick(this.state)) {
         this.remove();
      } else {
         this.age = this.state.age;
         this.xd = this.state.vx * this.state.activeFraction;
         this.yd = this.state.vy * this.state.activeFraction;
         this.zd = this.state.vz * this.state.activeFraction;
         float carry = WindMod.carryOf(this.state.sim.movement()) * (float)WindSettings.now().attacks();
         Vec3 air = carry > 0.0F
            ? Winds.air(this.level, this.x, this.y, this.z).scale(carry * this.state.activeFraction)
            : Vec3.ZERO;
         this.move(this.xd + air.x, this.yd, this.zd + air.z);
         this.state.x = this.x;
         this.state.y = this.y;
         this.state.z = this.z;
         if (!this.checkImpact()) {
            BreathStepper.settle(this.state);
         }
      }
   }

   private boolean checkImpact() {
      if (!this.sourceAnchored && !this.projectileAnchored) {
         return false;
      } else {
         BlockPos pos = BlockPos.containing(this.x, this.y, this.z);
         BlockState blockState = this.level.getBlockState(pos);
         if (!this.collides && !blockState.getCollisionShape(this.level, pos).isEmpty()) {
            this.remove();
            return true;
         } else if (this.sourceAnchored && this.hasExtinguish && this.level.getFluidState(pos).is(FluidTags.WATER)) {
            this.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.x, this.y + 0.05, this.z, 0.0, 0.03, 0.0);
            this.remove();
            return true;
         } else {
            return false;
         }
      }
   }

   @Override
   protected void write(CpuParticle.Quad quad) {
      if (!(this.state.delay >= 1.0F)) {
         BreathStepper.BreathQuad q = BreathStepper.quad(this.state, 1.0F);
         if (!(q.size() <= 0.0F) && !(q.a() <= 0.0F)) {
            BreathStepper.BreathSpan span = BreathStepper.span(this.state);
            int light = this.getLightCoords(1.0F);
            boolean lit = this.sprite != null ? this.sprite.litAt(this.state.lifeFraction()) : this.emissive;
            int uLight = lit ? 240 : light & 65535;
            int vLight = light >> 16 & 65535;
            float u0 = 0.0F;
            float u1 = 1.0F;
            float v0 = 0.0F;
            float v1 = 1.0F;
            if (this.sprite != null) {
               TextureAtlasSprite cell = AttackParticle.Sheet.sprite(this.sprite.frame(q.frame()));
               if (cell != null) {
                  u0 = cell.getU0();
                  u1 = cell.getU1();
                  v0 = cell.getV0();
                  v1 = cell.getV1();
               }
            }

            float a = q.a();
            boolean flat = this.sprite != null && this.sprite.flat();
            quad.move(span.px(), span.py(), span.pz(), span.x(), span.y(), span.z())
               .size(q.size() / 2.0F, q.size() / 2.0F)
               .spin(span.spin0(), span.spin1())
               .color(q.r(), q.g(), q.b(), a)
               .uv(u0, v0, u1, v1)
               .light(uLight, vLight)
               .level(flat)
               .showFrom(span.showFrom())
               .emit();
            if (flat) {
               quad.emitBack();
            }
         }
      }
   }

   private static final Layer OWN_TEXTURE = new Layer(true, AttackParticle.TEXTURE, net.minecraft.client.renderer.RenderPipelines.TRANSLUCENT_PARTICLE);

   // (1.20.1 also drew additive kinds; 26.2's particle layers here are all alpha-blended for now)
   @Override
   protected Layer getLayer() {
      return this.sprite != null ? Layer.TRANSLUCENT : OWN_TEXTURE;
   }

   public static class Provider implements ParticleProvider<AttackParticleOptions> {
      public Provider(SpriteSet spriteSet) {
      }

      public Particle createParticle(
         AttackParticleOptions options, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, net.minecraft.util.RandomSource random$) {
         AttackDefinition def = AttackManager.getInstance().getAttack(options.getAttackId());
         if (def == null) {
            return null;
         } else {
            List<EmitterConfig> emitters = def.emitters();
            int index = options.getEmitterIndex();
            if (index >= 0 && index < emitters.size()) {
               if (emitters.get(index) instanceof VisualEmitter visual) {
                  boolean var20 = def.impact().stream().anyMatch(i -> i instanceof ExtinguishImpact);
                  return (
                     new AttackParticle(
                        level, x, y, z, xSpeed, ySpeed, zSpeed, visual, index, var20, options.getScale(), options.getSeed(), options.getAttackId()
                     )
                  );
               } else {
                  return null;
               }
            } else {
               return null;
            }
         }
      }
   }

   static final class Sheet {
      private static Field atlasField;
      private static boolean lookupFailed;

      @Nullable
      static TextureAtlasSprite sprite(Identifier id) {
         TextureAtlas atlas = atlas();
         return atlas == null ? null : atlas.getSprite(id);
      }

      @Nullable
      private static TextureAtlas atlas() {
         if (lookupFailed) {
            return null;
         } else {
            try {
               if (atlasField == null) {
                  Field found = null;

                  for (Field f : ParticleEngine.class.getDeclaredFields()) {
                     if (f.getType() == TextureAtlas.class) {
                        found = f;
                        break;
                     }
                  }

                  if (found == null) {
                     throw new NoSuchFieldException("TextureAtlas");
                  }

                  found.setAccessible(true);
                  atlasField = found;
               }

               return (TextureAtlas)atlasField.get(Minecraft.getInstance().particleEngine);
            } catch (RuntimeException | ReflectiveOperationException var5) {
               lookupFailed = true;
               return null;
            }
         }
      }
   }
}
