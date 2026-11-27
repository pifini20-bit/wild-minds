package com.otectus.immersivesmithing.recipe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.port.CraftingHelper;
import com.otectus.immersivesmithing.port.ICondition;
import com.otectus.immersivesmithing.port.SimpleJsonResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Loads the explicit forge recipes from {@code data/<namespace>/immersive_smithing/smithing_recipes/*.json} (Fabric 26.2
 * port: on 1.20.1 they were {@code immersive_smithing:smithing} recipes in the recipe manager). The format is unchanged
 * (see {@link SmithingRecipeSerializer}); the "type" field is optional.
 */
public class SmithingRecipeLoader extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final SmithingRecipeSerializer SERIALIZER = new SmithingRecipeSerializer();
    private static volatile List<SmithingRecipe> recipes = List.of();
    /** The files of the last reload; parsed by {@link #recipes()} once components are bound (26.2 binds them after loaders run). */
    private static volatile Map<Identifier, JsonElement> pending = Map.of();

    public SmithingRecipeLoader() {
        super(GSON, "immersive_smithing/smithing_recipes");
    }

    public static synchronized List<SmithingRecipe> recipes() {
        if (pending.isEmpty()) return recipes;
        Map<Identifier, JsonElement> files = pending;
        pending = Map.of();
        List<SmithingRecipe> out = new ArrayList<>();
        for (Map.Entry<Identifier, JsonElement> entry : new TreeMap<>(files).entrySet()) {
            try {
                JsonObject json = GsonHelper.convertToJsonObject(entry.getValue(), "smithing recipe");
                if (!CraftingHelper.processConditions(json, "conditions", ICondition.IContext.EMPTY)) continue;
                out.add(SERIALIZER.fromJson(entry.getKey(), json));
            } catch (RuntimeException e) {
                ImmersiveSmithing.LOGGER.error("Skipping malformed smithing recipe {}: {}", entry.getKey(), e.getMessage());
            }
        }
        recipes = List.copyOf(out);
        return recipes;
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        synchronized (SmithingRecipeLoader.class) {
            pending = Map.copyOf(files);
            recipes = List.of();
        }
        SmithingData.markDirty();
    }
}
