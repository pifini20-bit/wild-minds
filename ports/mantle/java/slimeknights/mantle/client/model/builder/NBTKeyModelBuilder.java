package slimeknights.mantle.client.model.builder;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import com.wildminds.port.neoforged.neoforge.client.model.generators.template.CustomLoaderBuilder;
import slimeknights.mantle.Mantle;

/**
 * Loader for {@link slimeknights.mantle.client.model.NBTKeyModel}
 */
public class NBTKeyModelBuilder extends CustomLoaderBuilder {
  private String key = null;
  private Identifier extraTexturesKey = null;

  public NBTKeyModelBuilder() {
    this(Mantle.getResource("nbt_key"), false);
  }

  public NBTKeyModelBuilder(Identifier loaderId, boolean allowInlineElements) {
    super(loaderId, allowInlineElements);
  }

  @Override
  protected CustomLoaderBuilder copyInternal() {
    NBTKeyModelBuilder copy = new NBTKeyModelBuilder(loaderId, allowInlineElements);
    copy.key = this.key;
    copy.extraTexturesKey = this.extraTexturesKey;
    return copy;
  }

  @Override
  public JsonObject toJson(JsonObject json) {
    if (key == null) {
      throw new IllegalStateException("Must set key to use NBTKeyModel");
    }
    json = super.toJson(json);
    json.addProperty("nbt_key", key);
    if (extraTexturesKey != null) {
      json.addProperty("extra_textures_key", extraTexturesKey.toString());
    }
    return json;
  }

  /**
   * @return {@code this}.
   */
  public NBTKeyModelBuilder key(final String key) {
    this.key = key;
    return this;
  }

  /**
   * @return {@code this}.
   */
  public NBTKeyModelBuilder extraTexturesKey(final Identifier extraTexturesKey) {
    this.extraTexturesKey = extraTexturesKey;
    return this;
  }
}
