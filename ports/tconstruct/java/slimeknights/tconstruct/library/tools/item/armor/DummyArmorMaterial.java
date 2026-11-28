package slimeknights.tconstruct.library.tools.item.armor;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import slimeknights.mantle.registration.object.IdAwareObject;

/**
 * Armor material that returns 0 except for name, since we bypass all the usages
 */
public class DummyArmorMaterial implements IdAwareObject {
  private final Identifier id;
  private final SoundEvent equipSound;

  public String getName() {
    return id.toString();
  }

  public DummyArmorMaterial(final Identifier id, final SoundEvent equipSound) {
    this.id = id;
    this.equipSound = equipSound;
  }

  public Identifier getId() {
    return this.id;
  }

  public SoundEvent getEquipSound() {
    return this.equipSound;
  }
}
