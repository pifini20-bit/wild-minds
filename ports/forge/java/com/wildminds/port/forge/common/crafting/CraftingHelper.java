package com.wildminds.port.forge.common.crafting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import com.wildminds.port.forge.common.crafting.conditions.AndCondition;
import com.wildminds.port.forge.common.crafting.conditions.FalseCondition;
import com.wildminds.port.forge.common.crafting.conditions.ICondition;
import com.wildminds.port.forge.common.crafting.conditions.IConditionSerializer;
import com.wildminds.port.forge.common.crafting.conditions.ModLoadedCondition;
import com.wildminds.port.forge.common.crafting.conditions.NotCondition;
import com.wildminds.port.forge.common.crafting.conditions.OrCondition;
import com.wildminds.port.forge.common.crafting.conditions.TagEmptyCondition;
import com.wildminds.port.forge.common.crafting.conditions.TrueCondition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Forge's CraftingHelper: load conditions, and the 1.20.1 JSON forms of items and ingredients. */
public final class CraftingHelper {
    private static final Map<Identifier, IConditionSerializer<?>> CONDITIONS = new ConcurrentHashMap<>();
    private static final Map<Identifier, IIngredientSerializer<?>> INGREDIENTS = new ConcurrentHashMap<>();

    static {
        register(TrueCondition.Serializer.INSTANCE);
        register(FalseCondition.Serializer.INSTANCE);
        register(ModLoadedCondition.Serializer.INSTANCE);
        register(NotCondition.Serializer.INSTANCE);
        register(AndCondition.Serializer.INSTANCE);
        register(OrCondition.Serializer.INSTANCE);
        register(TagEmptyCondition.Serializer.INSTANCE);
    }

    public static IConditionSerializer<?> register(IConditionSerializer<?> serializer) {
        CONDITIONS.put(serializer.getID(), serializer);
        return serializer;
    }

    public static <T extends Ingredient> IIngredientSerializer<T> register(Identifier key, IIngredientSerializer<T> serializer) {
        INGREDIENTS.put(key, serializer);
        return serializer;
    }

    @Nullable
    public static Identifier getID(IIngredientSerializer<?> serializer) {
        for (Map.Entry<Identifier, IIngredientSerializer<?>> e : INGREDIENTS.entrySet()) if (e.getValue() == serializer) return e.getKey();
        return null;
    }

    @Nullable
    public static IIngredientSerializer<?> getIngredientSerializer(Identifier id) {
        return INGREDIENTS.get(id);
    }

    @SuppressWarnings("unchecked")
    public static <T extends ICondition> JsonObject serialize(T condition) {
        IConditionSerializer<T> serializer = (IConditionSerializer<T>) CONDITIONS.get(condition.getID());
        if (serializer == null) throw new JsonParseException("Unknown condition type " + condition.getID());
        return serializer.getJson(condition);
    }

    public static ICondition getCondition(JsonObject json) {
        Identifier type = Identifier.parse(json.has("type") ? GsonHelper.getAsString(json, "type") : GsonHelper.getAsString(json, "condition"));
        if (type.getNamespace().equals("fabric") && type.getPath().equals("all_mods_loaded")) {
            return new AndCondition(java.util.stream.StreamSupport.stream(GsonHelper.getAsJsonArray(json, "values").spliterator(), false)
                    .map(e -> (ICondition) new ModLoadedCondition(e.getAsString())).toArray(ICondition[]::new));
        }
        IConditionSerializer<?> serializer = CONDITIONS.get(type);
        if (serializer == null) throw new JsonParseException("Unknown condition type " + type);
        return serializer.read(json);
    }

    public static boolean processConditions(JsonObject json, String memberName, ICondition.IContext context) {
        if (!json.has(memberName)) return true;
        for (JsonElement e : GsonHelper.getAsJsonArray(json, memberName)) {
            if (!getCondition(GsonHelper.convertToJsonObject(e, memberName)).test(context)) return false;
        }
        return true;
    }

    // ---- items and ingredients in 1.20.1's JSON ----

    public static ItemStack getItemStack(JsonObject json, boolean readNBT) {
        return getItemStack(json, readNBT, false);
    }

    public static ItemStack getItemStack(JsonObject json, boolean readNBT, boolean disallowsAirInRecipe) {
        String name = json.has("item") ? GsonHelper.getAsString(json, "item") : GsonHelper.getAsString(json, "id");
        Identifier id = Identifier.parse(name);
        if (!BuiltInRegistries.ITEM.containsKey(id)) throw new JsonParseException("Unknown item '" + name + "'");
        return new ItemStack(BuiltInRegistries.ITEM.getValue(id), GsonHelper.getAsInt(json, "count", 1));
    }

    public static Ingredient getIngredient(@Nullable JsonElement json, boolean allowEmpty) {
        if (json == null || json.isJsonNull()) throw new JsonParseException("Json cannot be null");
        if (json.isJsonObject() && json.getAsJsonObject().has("type")) {
            Identifier type = Identifier.parse(GsonHelper.getAsString(json.getAsJsonObject(), "type"));
            IIngredientSerializer<?> serializer = INGREDIENTS.get(type);
            if (serializer != null) return serializer.parse(json.getAsJsonObject());
        }
        return Ingredient.CODEC.parse(JsonOps.INSTANCE, LegacyIngredients.toModern(json)).getOrThrow(JsonParseException::new);
    }

    private CraftingHelper() {}
}
