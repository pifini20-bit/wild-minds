package slimeknights.tconstruct.library.recipe.material;

import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;

/**
 * Constant material value used for tool parts
 */
public class MaterialValue implements IMaterialValue {
  private final MaterialVariant material;
  private final int value;

  public MaterialValue(MaterialVariantId material, int value) {
    this(MaterialVariant.of(material), value);
  }

  public MaterialValue(final MaterialVariant material, final int value) {
    this.material = material;
    this.value = value;
  }

  public MaterialVariant getMaterial() {
    return this.material;
  }

  public int getValue() {
    return this.value;
  }
}
