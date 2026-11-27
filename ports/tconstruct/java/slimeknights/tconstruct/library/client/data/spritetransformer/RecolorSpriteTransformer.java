package slimeknights.tconstruct.library.client.data.spritetransformer;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.util.JsonHelper;
import slimeknights.tconstruct.TConstruct;
import java.lang.reflect.Type;

/**
 * Sprite transformer that applies the given color mapping to recolor each pixel
 */
public class RecolorSpriteTransformer implements IRecolorSpriteTransformer {
  public static final Identifier NAME = TConstruct.getResource("recolor_sprite");
  public static final Deserializer DESERIALIZER = new Deserializer();
  /**
   * Color mapping to apply
   */
  private final IColorMapping colorMapping;

  @Override
  public int getNewColor(int color, int x, int y, int frame) {
    return colorMapping.mapColor(color);
  }

  @Override
  public int getFallbackColor() {
    return colorMapping.mapColor(-2565928); // 216 on the greyscale, second color in most of our palettes
  }

  @Override
  public JsonObject serialize(JsonSerializationContext context) {
    JsonObject object = new JsonObject();
    object.addProperty("type", NAME.toString());
    object.add("color_mapping", context.serialize(colorMapping));
    return object;
  }


  /**
   * Serializer for a recolor sprite transformer
   */
  protected static class Deserializer implements JsonDeserializer<RecolorSpriteTransformer> {
    @Override
    public RecolorSpriteTransformer deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
      JsonObject object = json.getAsJsonObject();
      IColorMapping colorMapping = context.deserialize(JsonHelper.getElement(object, "color_mapping"), IColorMapping.class);
      return new RecolorSpriteTransformer(colorMapping);
    }
  }

  /**
   * Creates a new {@code RecolorSpriteTransformer} instance.
   *
   * @param colorMapping Color mapping to apply
   */
  public RecolorSpriteTransformer(final IColorMapping colorMapping) {
    this.colorMapping = colorMapping;
  }

  /**
   * Color mapping to apply
   */
  public IColorMapping getColorMapping() {
    return this.colorMapping;
  }
}
