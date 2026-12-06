package com.wildminds.client.folk;

import com.wildminds.folk.WildFolk;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/**
 * Draws the Wild Folk as players are drawn: a player's body (with its outer layer: hat, jacket, sleeves, trousers),
 * wearing one of Wild Minds' own skins (slim-armed), chosen by its trade and the same for it every time (Skins); what it holds in
 * its hand, and armour if it wears any. Its children are drawn as a player's would be, small with a big head.
 */
public class WildFolkRenderer extends HumanoidMobRenderer<WildFolk, AvatarRenderState, PlayerModel> {
   /** The child's body: a player's, made small as the game makes a child's (its head kept big). */
   public static final ModelLayerLocation BABY = new ModelLayerLocation(Identifier.fromNamespaceAndPath("wildminds", "wild_folk"), "baby");
   /** The same, wide-armed, for the skins of players who have wide arms. */
   public static final ModelLayerLocation BABY_WIDE = new ModelLayerLocation(Identifier.fromNamespaceAndPath("wildminds", "wild_folk"), "baby_wide");

   public WildFolkRenderer(EntityRendererProvider.Context context, boolean slim) {
      super(context, new PlayerModel(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim),
         new PlayerModel(context.bakeLayer(slim ? BABY : BABY_WIDE), slim), 0.5F);
      this.addLayer(new HumanoidArmorLayer<AvatarRenderState, PlayerModel, PlayerModel>(this, net.minecraft.client.renderer.entity.ArmorModelSet.bake(
         slim ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new PlayerModel(part, slim)), context.getEquipmentRenderer()));
   }

   public static LayerDefinition babyLayer() {
      return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64).apply(HumanoidModel.BABY_TRANSFORMER);
   }

   public static LayerDefinition babyWideLayer() {
      return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).apply(HumanoidModel.BABY_TRANSFORMER);
   }

   @Override
   public Identifier getTextureLocation(AvatarRenderState state) {
      return state.skin == null ? Skins.FALLBACK : state.skin.body().texturePath();
   }

   @Override
   public AvatarRenderState createRenderState() {
      return new AvatarRenderState();
   }

   @Override
   public void extractRenderState(WildFolk folk, AvatarRenderState state, float partialTicks) {
      super.extractRenderState(folk, state, partialTicks);
      state.skin = Skins.of(folk);
      state.showHat = true;
      state.showJacket = true;
      state.showLeftPants = true;
      state.showRightPants = true;
      state.showLeftSleeve = true;
      state.showRightSleeve = true;
      state.id = folk.getId();
   }
}
