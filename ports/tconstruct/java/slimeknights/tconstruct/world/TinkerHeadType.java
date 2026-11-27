package slimeknights.tconstruct.world;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.SkullBlock.Type;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.function.Supplier;

/** Enum representing all heads provided by Tinkers */
public enum TinkerHeadType implements Type, StringRepresentable {
  BLAZE(() -> net.minecraft.world.entity.EntityTypes.BLAZE),
  ENDERMAN(() -> net.minecraft.world.entity.EntityTypes.ENDERMAN),
  STRAY(() -> net.minecraft.world.entity.EntityTypes.STRAY),
  // zombies
  HUSK(() -> net.minecraft.world.entity.EntityTypes.HUSK),
  DROWNED(() -> net.minecraft.world.entity.EntityTypes.DROWNED),
  // spider
  SPIDER(() -> net.minecraft.world.entity.EntityTypes.SPIDER),
  CAVE_SPIDER(() -> net.minecraft.world.entity.EntityTypes.CAVE_SPIDER),
  // piglin
  PIGLIN_BRUTE(() -> net.minecraft.world.entity.EntityTypes.PIGLIN_BRUTE),
  ZOMBIFIED_PIGLIN(() -> net.minecraft.world.entity.EntityTypes.ZOMBIFIED_PIGLIN),
  // crafted
  VENOMBONE(() -> net.minecraft.world.entity.EntityTypes.SKELETON),
  BLAZING_BONE(() -> net.minecraft.world.entity.EntityTypes.WITHER_SKELETON),
  NECRONIUM(() -> net.minecraft.world.entity.EntityTypes.WITHER_SKELETON);

  private final Supplier<? extends EntityType<?>> type;

  TinkerHeadType(Supplier<? extends EntityType<?>> type) {
    this.type = type;
    Type.TYPES.put(getSerializedName(), this);
  }

  /** Gets the associated entity type */
  public EntityType<?> getType() {
    return type.get();
  }

  @Override
  public String getSerializedName() {
    return this.name().toLowerCase(Locale.ROOT);
  }

  /** If true, this is a piglin head, so it uses the ears model */
  public boolean isPiglin() {
    return this == PIGLIN_BRUTE || this == ZOMBIFIED_PIGLIN;
  }

  /** If true, this belongs to a natural mob */
  public boolean isNatural() {
    return this != VENOMBONE && this != BLAZING_BONE && this != NECRONIUM;
  }

  /**
   * Gets the head type for the given entity type
   * @param type  Entity type
   * @return  Head type
   */
  @Nullable
  public static TinkerHeadType fromEntityType(EntityType<?> type) {
    for (TinkerHeadType headType : values()) {
      if (headType.isNatural() && headType.getType() == type) {
        return headType;
      }
    }
    return null;
  }
}
