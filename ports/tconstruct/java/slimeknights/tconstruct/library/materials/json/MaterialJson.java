package slimeknights.tconstruct.library.materials.json;

import net.minecraft.world.item.Rarity;
import com.wildminds.port.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.tconstruct.library.json.JsonRedirect;
import javax.annotation.Nullable;
// GSON does not support records
@SuppressWarnings("ClassCanBeRecord")
@Internal
public class MaterialJson {
  @Nullable
  private final ICondition condition;
  @Nullable
  private final Boolean craftable;
  @Nullable
  private final Integer tier;
  @Nullable
  private final Integer sortOrder;
  @Nullable
  private final Rarity rarity;
  @Nullable
  private final Boolean hidden;
  @Nullable
  private final JsonRedirect[] redirect;

  public MaterialJson(@Nullable final ICondition condition, @Nullable final Boolean craftable, @Nullable final Integer tier, @Nullable final Integer sortOrder, @Nullable final Rarity rarity, @Nullable final Boolean hidden, @Nullable final JsonRedirect[] redirect) {
    this.condition = condition;
    this.craftable = craftable;
    this.tier = tier;
    this.sortOrder = sortOrder;
    this.rarity = rarity;
    this.hidden = hidden;
    this.redirect = redirect;
  }

  @Nullable
  public ICondition getCondition() {
    return this.condition;
  }

  @Nullable
  public Boolean getCraftable() {
    return this.craftable;
  }

  @Nullable
  public Integer getTier() {
    return this.tier;
  }

  @Nullable
  public Integer getSortOrder() {
    return this.sortOrder;
  }

  @Nullable
  public Rarity getRarity() {
    return this.rarity;
  }

  @Nullable
  public Boolean getHidden() {
    return this.hidden;
  }

  @Nullable
  public JsonRedirect[] getRedirect() {
    return this.redirect;
  }

  @Override
  public boolean equals(final Object o) {
    if (o == this) return true;
    if (!(o instanceof MaterialJson)) return false;
    final MaterialJson other = (MaterialJson) o;
    if (!other.canEqual((Object) this)) return false;
    final Object this$craftable = this.getCraftable();
    final Object other$craftable = other.getCraftable();
    if (this$craftable == null ? other$craftable != null : !this$craftable.equals(other$craftable)) return false;
    final Object this$tier = this.getTier();
    final Object other$tier = other.getTier();
    if (this$tier == null ? other$tier != null : !this$tier.equals(other$tier)) return false;
    final Object this$sortOrder = this.getSortOrder();
    final Object other$sortOrder = other.getSortOrder();
    if (this$sortOrder == null ? other$sortOrder != null : !this$sortOrder.equals(other$sortOrder)) return false;
    final Object this$hidden = this.getHidden();
    final Object other$hidden = other.getHidden();
    if (this$hidden == null ? other$hidden != null : !this$hidden.equals(other$hidden)) return false;
    final Object this$condition = this.getCondition();
    final Object other$condition = other.getCondition();
    if (this$condition == null ? other$condition != null : !this$condition.equals(other$condition)) return false;
    final Object this$rarity = this.getRarity();
    final Object other$rarity = other.getRarity();
    if (this$rarity == null ? other$rarity != null : !this$rarity.equals(other$rarity)) return false;
    if (!java.util.Arrays.deepEquals(this.getRedirect(), other.getRedirect())) return false;
    return true;
  }

  protected boolean canEqual(final Object other) {
    return other instanceof MaterialJson;
  }

  @Override
  public int hashCode() {
    final int PRIME = 59;
    int result = 1;
    final Object $craftable = this.getCraftable();
    result = result * PRIME + ($craftable == null ? 43 : $craftable.hashCode());
    final Object $tier = this.getTier();
    result = result * PRIME + ($tier == null ? 43 : $tier.hashCode());
    final Object $sortOrder = this.getSortOrder();
    result = result * PRIME + ($sortOrder == null ? 43 : $sortOrder.hashCode());
    final Object $hidden = this.getHidden();
    result = result * PRIME + ($hidden == null ? 43 : $hidden.hashCode());
    final Object $condition = this.getCondition();
    result = result * PRIME + ($condition == null ? 43 : $condition.hashCode());
    final Object $rarity = this.getRarity();
    result = result * PRIME + ($rarity == null ? 43 : $rarity.hashCode());
    result = result * PRIME + java.util.Arrays.deepHashCode(this.getRedirect());
    return result;
  }

  @Override
  public String toString() {
    return "MaterialJson(condition=" + this.getCondition() + ", craftable=" + this.getCraftable() + ", tier=" + this.getTier() + ", sortOrder=" + this.getSortOrder() + ", rarity=" + this.getRarity() + ", hidden=" + this.getHidden() + ", redirect=" + java.util.Arrays.deepToString(this.getRedirect()) + ")";
  }
}
