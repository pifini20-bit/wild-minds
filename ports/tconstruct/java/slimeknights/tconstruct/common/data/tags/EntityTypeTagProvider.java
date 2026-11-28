package slimeknights.tconstruct.common.data.tags;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.world.TinkerWorld;

import java.util.concurrent.CompletableFuture;

import static slimeknights.mantle.Mantle.commonResource;
import static slimeknights.tconstruct.common.TinkerTags.EntityTypes.COLLECTABLES;
import static slimeknights.tconstruct.common.TinkerTags.EntityTypes.DISCARDABLE_COLLECTABLES;
import static slimeknights.tconstruct.common.TinkerTags.EntityTypes.NECROTIC_BLACKLIST;
import static slimeknights.tconstruct.common.TinkerTags.EntityTypes.REFLECTING_BLACKLIST;
import static slimeknights.tconstruct.common.TinkerTags.EntityTypes.REFLECTING_PRESERVE_OWNER;
import static slimeknights.tconstruct.common.TinkerTags.EntityTypes.TRIDENTS;

@SuppressWarnings("unchecked")
public class EntityTypeTagProvider extends EntityTypeTagsProvider {

  public EntityTypeTagProvider(PackOutput packOutput, CompletableFuture<Provider> lookupProvider) {
    super(packOutput, lookupProvider, TConstruct.MOD_ID);
  }

  @SuppressWarnings("removal")
  @Override
  protected void addTags(Provider provider) {
    // mob classes
    this.tag(TinkerTags.EntityTypes.SLIMES)
        .add(net.minecraft.world.entity.EntityTypes.SLIME, TinkerWorld.skySlimeEntity.get(), TinkerWorld.enderSlimeEntity.get(), TinkerWorld.terracubeEntity.get());
    this.tag(TinkerTags.EntityTypes.CREEPERS).add(net.minecraft.world.entity.EntityTypes.CREEPER);
    this.tag(TinkerTags.EntityTypes.VILLAGERS).add(net.minecraft.world.entity.EntityTypes.VILLAGER, net.minecraft.world.entity.EntityTypes.WANDERING_TRADER, net.minecraft.world.entity.EntityTypes.ZOMBIE_VILLAGER);
    this.tag(TinkerTags.EntityTypes.ILLAGERS).add(net.minecraft.world.entity.EntityTypes.EVOKER, net.minecraft.world.entity.EntityTypes.ILLUSIONER, net.minecraft.world.entity.EntityTypes.PILLAGER, net.minecraft.world.entity.EntityTypes.VINDICATOR, net.minecraft.world.entity.EntityTypes.WITCH);
    this.tag(TinkerTags.EntityTypes.PIGLINS).add(net.minecraft.world.entity.EntityTypes.PIGLIN, net.minecraft.world.entity.EntityTypes.PIGLIN_BRUTE, net.minecraft.world.entity.EntityTypes.ZOMBIFIED_PIGLIN);
    this.tag(TinkerTags.EntityTypes.SHULKERS).add(net.minecraft.world.entity.EntityTypes.SHULKER);
    this.tag(TinkerTags.EntityTypes.FROGS).add(net.minecraft.world.entity.EntityTypes.FROG);

    // behavior
    this.tag(EntityTypeTags.FROG_FOOD).add(TinkerWorld.skySlimeEntity.get(), TinkerWorld.enderSlimeEntity.get(), TinkerWorld.terracubeEntity.get());
    // parity (oracle): official lists the Tinkers arrow in minecraft:arrows (and through it minecraft:impact_projectiles),
    // both of which still exist in 26.1; Continuum dropped the entry
    this.tag(EntityTypeTags.ARROWS).add(TinkerTools.materialArrow.get());

    // compatability
    this.tag(TinkerTags.EntityTypes.BOBBERS).add(TinkerTools.fishingHook.get());


    // tool logic
    // players use tool daamge util
    this.tag(TinkerTags.EntityTypes.DAMAGE_MODIFIER_BLACKLIST).add(net.minecraft.world.entity.EntityTypes.PLAYER);
    this.tag(TinkerTags.EntityTypes.PIGGYBACKPACK_BLACKLIST);
    this.tag(TinkerTags.EntityTypes.SMALL_ARMOR).addTag(TinkerTags.EntityTypes.SLIMES);

    // projectile logic
    this.tag(TRIDENTS).add(net.minecraft.world.entity.EntityTypes.TRIDENT, TinkerTools.thrownTool.get());
    this.tag(TinkerTags.EntityTypes.REUSABLE_AMMO).addTag(TRIDENTS);


    // modifiers
    this.tag(TinkerTags.EntityTypes.KILLAGERS).addTags(TinkerTags.EntityTypes.VILLAGERS, TinkerTags.EntityTypes.ILLAGERS).add(net.minecraft.world.entity.EntityTypes.IRON_GOLEM, net.minecraft.world.entity.EntityTypes.RAVAGER);
    this.tag(TinkerTags.EntityTypes.BACON_PRODUCER).add(net.minecraft.world.entity.EntityTypes.PIG, net.minecraft.world.entity.EntityTypes.PIGLIN, net.minecraft.world.entity.EntityTypes.HOGLIN);
    // in theory this could just be reusable ammo, but it seems better to keep separate
    this.tag(TinkerTags.EntityTypes.ENDERFERENCE_ARROW_BLACKLIST).addTag(TRIDENTS);
    // prevent dummy from healing you with necrotic
    this.tag(NECROTIC_BLACKLIST)
      .add(TagEntry.optionalElement(Identifier.fromNamespaceAndPath("dummmmmmy", "target_dummy")))
      .addOptionalTag(TagKey.create(Registries.ENTITY_TYPE, commonResource(NECROTIC_BLACKLIST.location().getPath())));

    // melting
    this.tag(TinkerTags.EntityTypes.MELTING_SHOW).add(net.minecraft.world.entity.EntityTypes.IRON_GOLEM, net.minecraft.world.entity.EntityTypes.SNOW_GOLEM, net.minecraft.world.entity.EntityTypes.VILLAGER, net.minecraft.world.entity.EntityTypes.PLAYER);
    this.tag(TinkerTags.EntityTypes.MELTING_HIDE).add(net.minecraft.world.entity.EntityTypes.GIANT)
      // official 3.12.1: hidden entities include the melting blacklist and the common hidden tag
      .addTag(TinkerTags.EntityTypes.MELTING_BLACKLIST)
      .addOptionalTag(TagKey.create(Registries.ENTITY_TYPE, TinkerTags.HIDDEN_FROM_RECIPE_VIEWERS));
    this.tag(TinkerTags.EntityTypes.MELTING_BLACKLIST);

    // meltable, restored from official 3.12.1 so packs can extend the entity melting recipes
    this.tag(TinkerTags.EntityTypes.MELTABLE_FARM_ANIMALS).add(
      net.minecraft.world.entity.EntityTypes.CHICKEN, net.minecraft.world.entity.EntityTypes.RABBIT,
      net.minecraft.world.entity.EntityTypes.COW, net.minecraft.world.entity.EntityTypes.MOOSHROOM,
      net.minecraft.world.entity.EntityTypes.PIG, net.minecraft.world.entity.EntityTypes.HOGLIN,
      net.minecraft.world.entity.EntityTypes.SHEEP, net.minecraft.world.entity.EntityTypes.GOAT,
      net.minecraft.world.entity.EntityTypes.COD, net.minecraft.world.entity.EntityTypes.SALMON, net.minecraft.world.entity.EntityTypes.TROPICAL_FISH);
    this.tag(TinkerTags.EntityTypes.MELTABLE_ZOMBIE).add(net.minecraft.world.entity.EntityTypes.ZOMBIE, net.minecraft.world.entity.EntityTypes.HUSK, net.minecraft.world.entity.EntityTypes.ZOMBIE_HORSE);
    this.tag(TinkerTags.EntityTypes.MELTABLE_DROWNED).add(net.minecraft.world.entity.EntityTypes.DROWNED);
    this.tag(TinkerTags.EntityTypes.MELTABLE_SKELETON).addTag(EntityTypeTags.SKELETONS).add(net.minecraft.world.entity.EntityTypes.SKELETON_HORSE);
    this.tag(TinkerTags.EntityTypes.MELTABLE_ENDER).add(net.minecraft.world.entity.EntityTypes.ENDERMAN, net.minecraft.world.entity.EntityTypes.ENDERMITE, net.minecraft.world.entity.EntityTypes.ENDER_DRAGON);
    this.tag(TinkerTags.EntityTypes.MELTABLE_SLIME).add(net.minecraft.world.entity.EntityTypes.SLIME);
    this.tag(TinkerTags.EntityTypes.MELTABLE_MAGMA).add(net.minecraft.world.entity.EntityTypes.MAGMA_CUBE);

    // collecting - TODO 1.21: remove legacy tags
    this.tag(COLLECTABLES).add(
        net.minecraft.world.entity.EntityTypes.ITEM, TinkerTools.indestructibleItem.get(),
        net.minecraft.world.entity.EntityTypes.EXPERIENCE_ORB
      ).addTags(TRIDENTS, DISCARDABLE_COLLECTABLES)
      .addOptionalTag(TagKey.create(Registries.ENTITY_TYPE, commonResource(COLLECTABLES.location().getPath())));
    this.tag(DISCARDABLE_COLLECTABLES).add(net.minecraft.world.entity.EntityTypes.ARROW, net.minecraft.world.entity.EntityTypes.SPECTRAL_ARROW, TinkerTools.materialArrow.get())
      .addOptionalTag(TagKey.create(Registries.ENTITY_TYPE, commonResource(DISCARDABLE_COLLECTABLES.location().getPath())));

    // reflecting - TODO 1.21: remove legacy tags
    this.tag(REFLECTING_BLACKLIST).addOptionalTag(TagKey.create(Registries.ENTITY_TYPE, commonResource(REFLECTING_BLACKLIST.location().getPath())));
    this.tag(REFLECTING_PRESERVE_OWNER).add(net.minecraft.world.entity.EntityTypes.FISHING_BOBBER, TinkerTools.fishingHook.get())
      .addOptionalTag(TagKey.create(Registries.ENTITY_TYPE, commonResource(REFLECTING_PRESERVE_OWNER.location().getPath())));
  }

  @Override
  public String getName() {
    return "Continuum Construct Entity Type TinkerTags";
  }
}
