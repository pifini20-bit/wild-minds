package pifini20bit.dominanceambitionbookofdragons.entity.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import com.wildminds.liveengine.platform.Logs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

public final class PaintKinds extends SimpleJsonResourceReloadListener<com.google.gson.JsonElement> {
   private static final Logger LOGGER = Logs.get();
   private static volatile List<PaintKinds.Kind> kinds = List.of();

   public PaintKinds() {
      super(net.minecraft.util.ExtraCodecs.JSON, net.minecraft.resources.FileToIdConverter.json("paint"));
   }

   @Nullable
   public static PaintKinds.Kind of(ItemStack stack) {
      for (PaintKinds.Kind kind : kinds) {
         if (kind.carries(stack)) {
            return kind;
         }
      }

      return null;
   }

   @Nullable
   public static PaintKinds.Kind get(Identifier id) {
      for (PaintKinds.Kind kind : kinds) {
         if (kind.id().equals(id)) {
            return kind;
         }
      }

      return null;
   }

   protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      List<PaintKinds.Kind> loaded = new ArrayList<>();

      for (Entry<Identifier, JsonElement> file : files.entrySet()) {
         try {
            loaded.add(read(file.getKey(), GsonHelper.convertToJsonObject(file.getValue(), "paint")));
         } catch (RuntimeException var8) {
            LOGGER.error("paint/{}.json is not read: {}", file.getKey().getPath(), var8.getMessage());
         }
      }

      loaded.sort(Comparator.comparing(kind -> kind.id().toString()));
      kinds = List.copyOf(loaded);
   }

   private static PaintKinds.Kind read(Identifier id, JsonObject json) {
      String items = GsonHelper.getAsString(json, "items");
      TagKey<Item> tag = null;
      Item item = null;
      if (items.startsWith("#")) {
         Identifier tagId = Identifier.tryParse(items.substring(1));
         if (tagId == null) {
            throw new IllegalArgumentException("items is not a tag: " + items);
         }

         tag = TagKey.create(Registries.ITEM, tagId);
      } else {
         Identifier itemId = Identifier.tryParse(items);
         if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
            throw new IllegalArgumentException("items names no item: " + items);
         }

         item = (Item)BuiltInRegistries.ITEM.getValue(itemId);
      }

      JsonObject washes = GsonHelper.getAsJsonObject(json, "washes", new JsonObject());
      PaintKinds.Kind kind = new PaintKinds.Kind(
         id,
         tag,
         item,
         GsonHelper.getAsInt(json, "lasts_ticks"),
         GsonHelper.getAsBoolean(json, "keeps_from_despawn", true),
         GsonHelper.getAsBoolean(json, "tracked", true),
         GsonHelper.getAsInt(json, "glow_ticks", 0),
         GsonHelper.getAsBoolean(washes, "water", false),
         GsonHelper.getAsBoolean(washes, "rain", false),
         GsonHelper.getAsInt(washes, "ticks", 1),
         GsonHelper.getAsInt(json, "faded_ticks", 0)
      );
      if (kind.lastsTicks() <= 0) {
         throw new IllegalArgumentException("lasts_ticks must be over zero");
      } else if (kind.glowTicks() >= 0 && kind.washTicks() >= 1 && kind.fadedTicks() >= 0) {
         return kind;
      } else {
         throw new IllegalArgumentException("glow_ticks and faded_ticks must not be under zero, washes.ticks not under one");
      }
   }

   public record Kind(
      Identifier id,
      @Nullable TagKey<Item> tag,
      @Nullable Item item,
      int lastsTicks,
      boolean keepsFromDespawn,
      boolean tracked,
      int glowTicks,
      boolean washesInWater,
      boolean washesInRain,
      int washTicks,
      int fadedTicks
   ) {
      boolean carries(ItemStack stack) {
         return this.tag != null ? stack.is(this.tag) : this.item != null && stack.is(this.item);
      }
   }
}
