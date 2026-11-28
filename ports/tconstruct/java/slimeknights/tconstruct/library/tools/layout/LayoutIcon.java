package slimeknights.tconstruct.library.tools.layout;

import com.google.common.annotations.VisibleForTesting;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.JsonSyntaxException;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.util.JsonHelper;
import slimeknights.tconstruct.library.recipe.partbuilder.Pattern;
import javax.annotation.Nullable;

/**
 * Data holder for a button icon, currently supports item stack icons and pattern icons
 */
public abstract class LayoutIcon {
  /**
   * JSON serializer for a layout button icon
   */
  public static final Serializer SERIALIZER = new Serializer();
  /**
   * Empty icon, used primarily as a fallback
   */
  public static final LayoutIcon EMPTY = new LayoutIcon() {
    @Nullable
    @Override
    public <T> T getValue(Class<T> clazz) {
      return null;
    }
    @Override
    public void write(RegistryFriendlyByteBuf buffer) {
      buffer.writeEnum(Type.EMPTY);
    }
    @Override
    public JsonObject toJson() {
      return new JsonObject();
    }
  };

  /**
   * Creates a stack icon
   */
  public static LayoutIcon ofItem(ItemStack stack) {
    return new ItemStackIcon(stack);
  }

  /**
   * Creates an item icon without constructing an ItemStack during datagen.
   */
  public static LayoutIcon ofItem(ItemLike item) {
    return new ItemIcon(item.asItem());
  }

  /**
   * Creates an icon from a pattern
   */
  public static LayoutIcon ofPattern(Pattern pattern) {
    return new PatternIcon(pattern);
  }

  /**
   * Gets the value of this icon, done this way to separate the drawing logic out
   */
  @Nullable
  public abstract <T> T getValue(Class<T> clazz);

  /**
   * Reads the button icon from the buffer
   */
  public static LayoutIcon read(RegistryFriendlyByteBuf buffer) {
    Type type = buffer.readEnum(Type.class);
    switch (type) {
    case EMPTY: 
      return EMPTY;
    case ITEM: 
      {
        ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buffer);
        return new ItemStackIcon(stack);
      }
    case PATTERN: 
      {
        Pattern pattern = new Pattern(buffer.readIdentifier());
        return new PatternIcon(pattern);
      }
    }
    throw new DecoderException("Invalid LayoutButtonIcon " + type);
  }

  /**
   * Writes this to the packet buffer
   */
  public abstract void write(RegistryFriendlyByteBuf buffer);

  /**
   * Writes this object to json
   */
  public abstract JsonObject toJson();


  /**
   * Icon drawing an item by ID.
   */
  @VisibleForTesting
  protected static class ItemIcon extends LayoutIcon {
    private final Item item;

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getValue(Class<T> clazz) {
      if (clazz == ItemStack.class) {
        return (T) new ItemStack(item);
      }
      return null;
    }

    @Override
    public void write(RegistryFriendlyByteBuf buffer) {
      buffer.writeEnum(Type.ITEM);
      ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, new ItemStack(item));
    }

    @Override
    public JsonObject toJson() {
      JsonObject json = new JsonObject();
      json.addProperty("item", BuiltInRegistries.ITEM.getKey(item).toString());
      return json;
    }

    public ItemIcon(final Item item) {
      this.item = item;
    }
  }


  /**
   * Icon drawing an item stack
   */
  @VisibleForTesting
  protected static class ItemStackIcon extends LayoutIcon {
    private final ItemStack stack;

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getValue(Class<T> clazz) {
      if (clazz == ItemStack.class) {
        return (T) stack;
      }
      return null;
    }

    @Override
    public void write(RegistryFriendlyByteBuf buffer) {
      buffer.writeEnum(Type.ITEM);
      ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, stack);
    }

    @Override
    public JsonObject toJson() {
      JsonObject json = new JsonObject();
      json.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
      // TODO: serialize data components for item icons once layout JSON is moved to codecs.
      return json;
    }

    public ItemStackIcon(final ItemStack stack) {
      this.stack = stack;
    }
  }


  /**
   * Icon drawing a static patttern sprite
   */
  @VisibleForTesting
  protected static class PatternIcon extends LayoutIcon {
    private final Pattern pattern;

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getValue(Class<T> clazz) {
      if (clazz == Pattern.class) {
        return (T) pattern;
      }
      return null;
    }

    @Override
    public void write(RegistryFriendlyByteBuf buffer) {
      buffer.writeEnum(Type.PATTERN);
      buffer.writeIdentifier(pattern.getId());
    }

    @Override
    public JsonObject toJson() {
      JsonObject json = new JsonObject();
      json.addProperty("pattern", pattern.toString());
      return json;
    }

    public PatternIcon(final Pattern pattern) {
      this.pattern = pattern;
    }
  }


  /**
   * enum of icon types for serialization
   */
  private enum Type {
    EMPTY, ITEM, PATTERN;
  }


  /**
   * Serializer class
   */
  protected static class Serializer implements JsonSerializer<LayoutIcon>, JsonDeserializer<LayoutIcon> {
    @Override
    public LayoutIcon deserialize(JsonElement json, java.lang.reflect.Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
      if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
        return new PatternIcon(new Pattern(JsonHelper.parseIdentifier(json.getAsString(), "button_icon")));
      }
      JsonObject object = GsonHelper.convertToJsonObject(json, "button_icon");
      if (object.has("pattern")) {
        Pattern pattern = new Pattern(JsonHelper.getIdentifier(object, "pattern"));
        return new PatternIcon(pattern);
      }
      if (object.has("item")) {
        Identifier itemId = JsonHelper.getIdentifier(object, "item");
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        return item == null ? EMPTY : new ItemIcon(item);
      }
      // not sure why this would be needed, but might as well
      if (object.entrySet().isEmpty()) {
        return EMPTY;
      }
      throw new JsonSyntaxException("LayoutButtonIcon must have either pattern or item");
    }

    @Override
    public JsonElement serialize(LayoutIcon icon, java.lang.reflect.Type typeOfSrc, JsonSerializationContext context) {
      return icon.toJson();
    }
  }
}
