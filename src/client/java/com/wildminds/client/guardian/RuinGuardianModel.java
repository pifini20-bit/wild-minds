package com.wildminds.client.guardian;

import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;

/**
 * The ruin guardian's body, in boxes (its texture is painted from the same boxes: tools/art/guardian.py): a broad stone
 * torso with a rune in its chest and pauldrons, a heavy head sunk between them under a brow, long arms ending in heavy
 * fists, short thick legs, and a broken lintel across its right shoulder. About two and a half blocks tall.
 */
public class RuinGuardianModel extends EntityModel<RuinGuardianRenderState> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("wildminds", "ruin_guardian"), "main");
   private final ModelPart head;
   private final ModelPart body;
   private final ModelPart rightArm;
   private final ModelPart leftArm;
   private final KeyframeAnimation dormant;
   private final KeyframeAnimation wake;
   private final KeyframeAnimation walk;
   private final KeyframeAnimation slam;
   private final KeyframeAnimation fall;

   public RuinGuardianModel(ModelPart roots) {
      super(roots);
      ModelPart root = roots.getChild("root");
      this.body = root.getChild("body");
      this.head = this.body.getChild("head");
      this.rightArm = this.body.getChild("right_arm");
      this.leftArm = this.body.getChild("left_arm");
      this.dormant = RuinGuardianAnimation.DORMANT.bake(root);
      this.wake = RuinGuardianAnimation.WAKE.bake(root);
      this.walk = RuinGuardianAnimation.WALK.bake(root);
      this.slam = RuinGuardianAnimation.SLAM.bake(root);
      this.fall = RuinGuardianAnimation.FALL.bake(root);
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
      PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
         .texOffs(0, 0).addBox(-8.0F, -14.0F, -4.5F, 16.0F, 14.0F, 9.0F)
         .texOffs(0, 23).addBox(-6.0F, -2.0F, -3.5F, 12.0F, 4.0F, 7.0F)
         .texOffs(50, 0).addBox(-13.0F, -16.0F, -5.0F, 7.0F, 5.0F, 10.0F)
         .texOffs(50, 0).mirror().addBox(6.0F, -16.0F, -5.0F, 7.0F, 5.0F, 10.0F), PartPose.offset(0.0F, -16.0F, 0.0F));
      body.addOrReplaceChild("head", CubeListBuilder.create()
         .texOffs(84, 0).addBox(-4.5F, -9.0F, -5.0F, 9.0F, 9.0F, 8.0F)
         .texOffs(84, 17).addBox(-5.5F, -9.0F, -7.0F, 11.0F, 4.0F, 4.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
      // (the head sunk low between the pauldrons: a neckless mass, the brow level with their tops)
      // a broken lintel fused across its right shoulder: a slab of the ruin's doorway resting on the pauldron, running out
      // past it and rising behind the head, snapped off short beyond it: a broad, flat outline no golem has
      body.addOrReplaceChild("relic", CubeListBuilder.create()
         .texOffs(80, 46).addBox(-7.0F, -5.0F, -3.0F, 18.0F, 5.0F, 6.0F)
         .texOffs(84, 26).addBox(11.0F, -4.0F, -3.0F, 3.0F, 3.0F, 4.0F), PartPose.offsetAndRotation(-10.0F, -16.0F, 5.0F, 0.0F, -0.12F, -0.2F));
      body.addOrReplaceChild("right_arm", CubeListBuilder.create()
         .texOffs(0, 34).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 14.0F, 5.0F)
         .texOffs(24, 34).addBox(-3.5F, 12.0F, -3.5F, 7.0F, 7.0F, 7.0F), PartPose.offset(-11.0F, -12.0F, 0.0F));
      body.addOrReplaceChild("left_arm", CubeListBuilder.create()
         .texOffs(0, 34).mirror().addBox(-2.5F, -2.0F, -2.5F, 5.0F, 14.0F, 5.0F)
         .texOffs(24, 34).mirror().addBox(-3.5F, 12.0F, -3.5F, 7.0F, 7.0F, 7.0F), PartPose.offset(11.0F, -12.0F, 0.0F));
      root.addOrReplaceChild("right_leg", CubeListBuilder.create()
         .texOffs(56, 34).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 16.0F, 6.0F), PartPose.offset(-4.0F, -16.0F, 0.0F));
      root.addOrReplaceChild("left_leg", CubeListBuilder.create()
         .texOffs(56, 34).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 16.0F, 6.0F), PartPose.offset(4.0F, -16.0F, 0.0F));
      return LayerDefinition.create(mesh, 128, 64);
   }

   @Override
   public void setupAnim(RuinGuardianRenderState s) {
      super.setupAnim(s);
      if (s.dormant && !s.waking) {
         // a statue, kneeling
         this.dormant.applyStatic();
         return;
      }

      boolean busy = s.waking || s.attackState.isStarted() || s.deathState.isStarted();
      if (!busy) {
         this.head.yRot = s.yRot * ((float)Math.PI / 180.0F);
         this.head.xRot = s.xRot * ((float)Math.PI / 180.0F);
         this.walk.applyWalk(s.walkAnimationPos, s.walkAnimationSpeed, 1.6F, 2.5F);
         // (awake and standing, it breathes: the chest rising and the arms easing out a little, slowly)
         float breath = (float)Math.sin(s.ageInTicks * 0.09F) * (1.0F - Math.min(1.0F, s.walkAnimationSpeed * 2.0F));
         this.body.xRot -= breath * 0.025F;
         this.rightArm.zRot += breath * 0.03F;
         this.leftArm.zRot -= breath * 0.03F;
      }

      this.wake.apply(s.wakeState, s.ageInTicks);
      this.slam.apply(s.attackState, s.ageInTicks);
      this.fall.apply(s.deathState, s.ageInTicks);
   }
}
