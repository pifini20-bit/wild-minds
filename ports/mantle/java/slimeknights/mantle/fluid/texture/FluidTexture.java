package slimeknights.mantle.fluid.texture;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import com.wildminds.port.neoforged.neoforge.fluids.FluidType;
import com.wildminds.port.neoforged.neoforge.registries.NeoForgeRegistries;
import slimeknights.mantle.data.loadable.common.ColorLoadable;
import slimeknights.mantle.util.JsonHelper;
import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Record representing a fluid texture
 */
public final class FluidTexture {
  private final Identifier still;
  private final Identifier flowing;
  @Nullable
  private final Identifier overlay;
  @Nullable
  private final Identifier camera;
  private final float cameraOpacity;
  private final int color;
  // fog
  private int fogColor;
  private final boolean calculateFogColor;
  private final float fogStart;
  private final float fogEnd;

  /**
   * @deprecated use {@link #FluidTexture(Identifier, Identifier, Identifier, Identifier, float, int, int, boolean, FogShape, float, float)}
   */
  @Deprecated(forRemoval = true)
  public FluidTexture(Identifier still, Identifier flowing, @Nullable Identifier overlay, @Nullable Identifier camera, int color) {
    this(still, flowing, overlay, camera, 0.1F, color, -1, false, 0.25F, 1);
  }

  /**
   * Gets the fog color for this fluid
   */
  public int fogColor() {
    if (calculateFogColor && fogColor == -1) {
      fogColor = color == -1 ? -1 : (color | -16777216);
    }
    return fogColor;
  }

  /**
   * Serializes this to JSON
   */
  public JsonObject serialize() {
    JsonObject json = new JsonObject();
    json.addProperty("still", still.toString());
    json.addProperty("flowing", flowing.toString());
    if (overlay != null) {
      json.addProperty("overlay", overlay.toString());
    }
    // during datagen, we just write the texture directly, we will include the needed prefix/suffix on read
    if (camera != null) {
      if (cameraOpacity <= 0 || cameraOpacity > 1) {
        throw new IllegalStateException("Camera opacity must be between 0 (exclusive) and 1 (inclusive)");
      }
      json.addProperty("camera", camera.toString());
      json.addProperty("camera_opacity", cameraOpacity);
    }
    json.add("color", ColorLoadable.ALPHA.serialize(color));
    JsonObject fog = new JsonObject();
    if (fogColor != -1) {
      fog.add("color", ColorLoadable.NO_ALPHA.serialize(fogColor));
    } else if (calculateFogColor) {
      fog.addProperty("calculate_color", true);
    }
    fog.addProperty("start", fogStart);
    fog.addProperty("end", fogEnd);
    if (!fog.keySet().isEmpty()) {
      json.add("fog", fog);
    }
    return json;
  }

  /**
   * Deserializes this from JSON
   */
  public static FluidTexture deserialize(JsonObject json) {
    Identifier still = JsonHelper.getIdentifier(json, "still");
    Identifier flowing = JsonHelper.getIdentifier(json, "flowing");
    Identifier overlay = JsonHelper.getIdentifier(json, "overlay", null);
    Identifier camera = null;
    float cameraOpacity = 0;
    if (json.has("camera")) {
      camera = JsonHelper.wrap(JsonHelper.getIdentifier(json, "camera"), "textures/", ".png");
      cameraOpacity = GsonHelper.getAsFloat(json, "camera_opacity");
      if (cameraOpacity <= 0 || cameraOpacity > 1) {
        throw new JsonSyntaxException("Camera opacity must be between 0 (exclusive) and 1 (inclusive)");
      }
    }
    int color = ColorLoadable.ALPHA.getOrWhite(json, "color");
    int fogColor = color | -16777216; // default fog color to opaque variant of fluid color. If no tint this will end up as -1
    boolean calculateFogColor = false;
    float fogStart = 0.25F;
    float fogEnd = 1;
    if (json.has("fog")) {
      JsonObject fog = GsonHelper.getAsJsonObject(json, "fog");
      if (fog.has("color")) {
        fogColor = ColorLoadable.NO_ALPHA.getIfPresent(fog, "color");
      } else if (color == -1) {
        calculateFogColor = GsonHelper.getAsBoolean(fog, "calculate_color", false);
      }
      fogStart = GsonHelper.getAsFloat(fog, "start", 0.25F);
      fogEnd = GsonHelper.getAsFloat(fog, "end", 1);
    }
    return new FluidTexture(still, flowing, overlay, camera, cameraOpacity, color, fogColor, calculateFogColor, fogStart, fogEnd);
  }

  // API
  /**
   * Builder for this object
   */
  @SuppressWarnings("unused")
  public static class Builder {
    private final FluidType fluid;
    /**
     * Base path, make sure to include the trailing "_" or "/"
     */
    private Identifier root;
    private Identifier still;
    private Identifier flowing;
    @Nullable
    private Identifier overlay = null;
    @Nullable
    private Identifier camera = null;
    private float cameraOpacity = 0.1F;
    private int color = -1;
    private int fogColor = -1;
    private boolean calculateFogColor = false;
    private float fogStart = 0.25F;
    private float fogEnd = 1;

    /**
     * Adds textures using the fluid registry ID
     *
     * @param prefix  Prefix for where to place textures
     * @param suffix  Suffix for placing textures, included before "still" or "flowing". Typically will want "/" or "_".
     * @param overlay If true, include an overlay texture
     * @param camera  If true, include a camera texture
     * @return Builder instance
     */
    public Builder wrapId(String prefix, String suffix, boolean overlay, boolean camera) {
      return textures(JsonHelper.wrap(Objects.requireNonNull(NeoForgeRegistries.FLUID_TYPES.getKey(fluid)), prefix, suffix), overlay, camera);
    }

    /**
     * Sets the still texture from {@link #root}
     */
    public Builder still() {
      if (root == null) {
        throw new IllegalStateException("Automatic still texture requires root to be set");
      }
      return still(root.withSuffix("still"));
    }

    /**
     * Sets the flowing texture from {@link #root}
     */
    public Builder flowing() {
      if (root == null) {
        throw new IllegalStateException("Automatic flowing texture requires root to be set");
      }
      return flowing(root.withSuffix("flowing"));
    }

    /**
     * Sets the overlay texture from {@link #root}
     */
    public Builder overlay() {
      if (root == null) {
        throw new IllegalStateException("Automatic overlay texture requires root to be set");
      }
      return overlay(root.withSuffix("overlay"));
    }

    /**
     * Sets the camera texture from {@link #root}
     */
    public Builder camera() {
      if (root == null) {
        throw new IllegalStateException("Automatic camera texture requires root to be set");
      }
      return camera(root.withSuffix("camera"));
    }

    /**
     * Sets all textures by suffixing the given path
     *
     * @param path    Base path, make sure to include the trailing "_" or "/"
     * @param overlay If true, include an overlay texture
     * @param camera  If true, include a camera texture
     * @return Builder instance
     * @deprecated use {@link #root(Identifier)}, {@link #still()}, {@link #flowing()}, {@link #camera()}, and {@link #overlay()}
     */
    @Deprecated
    public Builder textures(Identifier path, boolean overlay, boolean camera) {
      root(path).still().flowing();
      if (overlay) {
        overlay();
      }
      if (camera) {
        camera();
      }
      return this;
    }

    /**
     * Sets fog distance properties.
     */
    public Builder fog(float start, float end) {
      return fogStart(start).fogEnd(end);
    }

    /**
     * Builds the fluid texture instance
     */
    public FluidTexture build() {
      if (still == null || flowing == null) {
        throw new IllegalStateException("Must set both still and flowing");
      }
      return new FluidTexture(still, flowing, overlay, camera, cameraOpacity, color, fogColor, fogColor == -1 && calculateFogColor, fogStart, fogEnd);
    }

    /* Getters for other datagen */
    /**
     * Gets the still texture for the builder
     */
    public Identifier getStill() {
      return Objects.requireNonNull(still, "Still must be set");
    }

    /**
     * Gets the flowing texture for the builder
     */
    public Identifier getFlowing() {
      return Objects.requireNonNull(flowing, "Flowing must be set");
    }

    /**
     * Gets the camera texture for the builder
     */
    @Nullable
    public Identifier getCamera() {
      return camera;
    }

    /**
     * Gets the overlay texture for the builder
     */
    @Nullable
    public Identifier getOverlay() {
      return overlay;
    }

    /**
     * Base path, make sure to include the trailing "_" or "/"
     * @return {@code this}.
     */
    public FluidTexture.Builder root(final Identifier root) {
      this.root = root;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder still(final Identifier still) {
      this.still = still;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder flowing(final Identifier flowing) {
      this.flowing = flowing;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder overlay(@Nullable final Identifier overlay) {
      this.overlay = overlay;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder camera(@Nullable final Identifier camera) {
      this.camera = camera;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder cameraOpacity(final float cameraOpacity) {
      this.cameraOpacity = cameraOpacity;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder color(final int color) {
      this.color = color;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder fogColor(final int fogColor) {
      this.fogColor = fogColor;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder calculateFogColor(final boolean calculateFogColor) {
      this.calculateFogColor = calculateFogColor;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder fogStart(final float fogStart) {
      this.fogStart = fogStart;
      return this;
    }

    /**
     * @return {@code this}.
     */
    public FluidTexture.Builder fogEnd(final float fogEnd) {
      this.fogEnd = fogEnd;
      return this;
    }

    public Builder(final FluidType fluid) {
      this.fluid = fluid;
    }
  }

  public Identifier still() {
    return this.still;
  }

  public Identifier flowing() {
    return this.flowing;
  }

  @Nullable
  public Identifier overlay() {
    return this.overlay;
  }

  @Nullable
  public Identifier camera() {
    return this.camera;
  }

  public float cameraOpacity() {
    return this.cameraOpacity;
  }

  public int color() {
    return this.color;
  }

  public boolean calculateFogColor() {
    return this.calculateFogColor;
  }

  public float fogStart() {
    return this.fogStart;
  }

  public float fogEnd() {
    return this.fogEnd;
  }

  /**
   * @return {@code this}.
   */
  public FluidTexture fogColor(final int fogColor) {
    this.fogColor = fogColor;
    return this;
  }

  @Override
  public boolean equals(final Object o) {
    if (o == this) return true;
    if (!(o instanceof FluidTexture)) return false;
    final FluidTexture other = (FluidTexture) o;
    if (Float.compare(this.cameraOpacity(), other.cameraOpacity()) != 0) return false;
    if (this.color() != other.color()) return false;
    if (this.fogColor() != other.fogColor()) return false;
    if (this.calculateFogColor() != other.calculateFogColor()) return false;
    if (Float.compare(this.fogStart(), other.fogStart()) != 0) return false;
    if (Float.compare(this.fogEnd(), other.fogEnd()) != 0) return false;
    final Object this$still = this.still();
    final Object other$still = other.still();
    if (this$still == null ? other$still != null : !this$still.equals(other$still)) return false;
    final Object this$flowing = this.flowing();
    final Object other$flowing = other.flowing();
    if (this$flowing == null ? other$flowing != null : !this$flowing.equals(other$flowing)) return false;
    final Object this$overlay = this.overlay();
    final Object other$overlay = other.overlay();
    if (this$overlay == null ? other$overlay != null : !this$overlay.equals(other$overlay)) return false;
    final Object this$camera = this.camera();
    final Object other$camera = other.camera();
    if (this$camera == null ? other$camera != null : !this$camera.equals(other$camera)) return false;
    return true;
  }

  @Override
  public int hashCode() {
    final int PRIME = 59;
    int result = 1;
    result = result * PRIME + Float.floatToIntBits(this.cameraOpacity());
    result = result * PRIME + this.color();
    result = result * PRIME + this.fogColor();
    result = result * PRIME + (this.calculateFogColor() ? 79 : 97);
    result = result * PRIME + Float.floatToIntBits(this.fogStart());
    result = result * PRIME + Float.floatToIntBits(this.fogEnd());
    final Object $still = this.still();
    result = result * PRIME + ($still == null ? 43 : $still.hashCode());
    final Object $flowing = this.flowing();
    result = result * PRIME + ($flowing == null ? 43 : $flowing.hashCode());
    final Object $overlay = this.overlay();
    result = result * PRIME + ($overlay == null ? 43 : $overlay.hashCode());
    final Object $camera = this.camera();
    result = result * PRIME + ($camera == null ? 43 : $camera.hashCode());
    return result;
  }

  @Override
  public String toString() {
    return "FluidTexture(still=" + this.still() + ", flowing=" + this.flowing() + ", overlay=" + this.overlay() + ", camera=" + this.camera() + ", cameraOpacity=" + this.cameraOpacity() + ", color=" + this.color() + ", fogColor=" + this.fogColor() + ", calculateFogColor=" + this.calculateFogColor() + ", fogStart=" + this.fogStart() + ", fogEnd=" + this.fogEnd() + ")";
  }

  public FluidTexture(final Identifier still, final Identifier flowing, @Nullable final Identifier overlay, @Nullable final Identifier camera, final float cameraOpacity, final int color, final int fogColor, final boolean calculateFogColor, final float fogStart, final float fogEnd) {
    this.still = still;
    this.flowing = flowing;
    this.overlay = overlay;
    this.camera = camera;
    this.cameraOpacity = cameraOpacity;
    this.color = color;
    this.fogColor = fogColor;
    this.calculateFogColor = calculateFogColor;
    this.fogStart = fogStart;
    this.fogEnd = fogEnd;
  }
}
