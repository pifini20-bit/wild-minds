package slimeknights.tconstruct.library.materials.definition;

import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Rarity;

public class Material implements IMaterial {
  /**
   * Default white color
   */
  protected static final TextColor WHITE = TextColor.fromRgb(16777215);
  /**
   * This resource location uniquely identifies a material.
   */
  private final MaterialId identifier;
  /**
   * Materials tier, mostly for sorting right now
   */
  private final int tier;
  /**
   * Materials order within the tier, for sorting
   */
  private final int sortOrder;
  /**
   * Material can be crafted into parts in the PartBuilder
   */
  private final boolean craftable;
  /**
   * if true, this material is hidden
   */
  private final boolean hidden;
  /**
   * Rarity for this material's name
   */
  private final Rarity rarity;

  /**
   * Materials should only be created by the MaterialManager, except when used for data gen
   * They're synced over the network and other classes might lead to unexpected behaviour.
   */
  public Material(Identifier identifier, int tier, int order, Rarity rarity, boolean craftable, boolean hidden) {
    this.identifier = new MaterialId(identifier);
    this.tier = tier;
    this.sortOrder = order;
    this.rarity = rarity;
    this.craftable = craftable;
    this.hidden = hidden;
  }

  /**
   * @deprecated use {@link #Material(Identifier, int, int, Rarity, boolean, boolean)}
   */
  @Deprecated(forRemoval = true)
  public Material(Identifier identifier, int tier, int order, boolean craftable, boolean hidden) {
    this(identifier, tier, order, IMaterial.computeRarity(tier), craftable, hidden);
  }

  protected Material(Identifier identifier, boolean craftable, boolean hidden) {
    this(identifier, 0, -1, Rarity.COMMON, craftable, hidden);
  }

  @Override
  public String toString() {
    return "Material{" + identifier + '}';
  }

  /**
   * This resource location uniquely identifies a material.
   */
  public MaterialId getIdentifier() {
    return this.identifier;
  }

  /**
   * Materials tier, mostly for sorting right now
   */
  public int getTier() {
    return this.tier;
  }

  /**
   * Materials order within the tier, for sorting
   */
  public int getSortOrder() {
    return this.sortOrder;
  }

  /**
   * Material can be crafted into parts in the PartBuilder
   */
  public boolean isCraftable() {
    return this.craftable;
  }

  /**
   * if true, this material is hidden
   */
  public boolean isHidden() {
    return this.hidden;
  }

  /**
   * Rarity for this material's name
   */
  public Rarity getRarity() {
    return this.rarity;
  }
}
