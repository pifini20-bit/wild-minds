package com.otectus.immersivesmithing.port;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.util.GsonHelper;

/**
 * Forge's load conditions on Fabric (Immersive Smithing port): forge:mod_loaded, forge:not, forge:and, forge:or,
 * forge:true, forge:false and immersive_smithing:mod_version (a Maven range), plus Fabric's fabric:load_conditions.
 */
public final class CraftingHelper {
    public static boolean processConditions(JsonObject json, String key, ICondition.IContext context) {
        if (json.has("fabric:load_conditions")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "fabric:load_conditions")) {
                if (!test(e.getAsJsonObject())) return false;
            }
        }
        if (!json.has(key)) return true;
        for (JsonElement e : GsonHelper.getAsJsonArray(json, key)) {
            if (!test(e.getAsJsonObject())) return false;
        }
        return true;
    }

    private static boolean test(JsonObject c) {
        String type = c.has("type") ? GsonHelper.getAsString(c, "type") : GsonHelper.getAsString(c, "condition");
        return switch (type) {
            case "forge:mod_loaded" -> FabricLoader.getInstance().isModLoaded(GsonHelper.getAsString(c, "modid"));
            case "fabric:all_mods_loaded" -> all(c, true);
            case "fabric:any_mods_loaded" -> !all(c, false);
            case "forge:not", "fabric:not" -> !test(GsonHelper.getAsJsonObject(c, "value"));
            case "forge:and", "fabric:and" -> {
                for (JsonElement e : GsonHelper.getAsJsonArray(c, c.has("values") ? "values" : "conditions")) if (!test(e.getAsJsonObject())) yield false;
                yield true;
            }
            case "forge:or", "fabric:or" -> {
                for (JsonElement e : GsonHelper.getAsJsonArray(c, c.has("values") ? "values" : "conditions")) if (test(e.getAsJsonObject())) yield true;
                yield false;
            }
            // Tags are bound after the data loaders run; the rebuild drops families whose tags turn out empty
            case "forge:tag_empty" -> false;
            case "forge:true", "fabric:true" -> true;
            case "forge:false" -> false;
            case "immersive_smithing:mod_version" -> modVersion(GsonHelper.getAsString(c, "modid"), GsonHelper.getAsString(c, "versions"));
            default -> throw new JsonParseException("Unknown condition " + type);
        };
    }

    private static boolean all(JsonObject c, boolean all) {
        for (JsonElement e : GsonHelper.getAsJsonArray(c, "values")) {
            boolean loaded = FabricLoader.getInstance().isModLoaded(e.getAsString());
            if (all && !loaded) return false;
            if (!all && loaded) return false;
        }
        return true;
    }

    /** A Maven range like {@code [1.2,)} against the loaded mod's version. */
    private static boolean modVersion(String modid, String range) {
        return FabricLoader.getInstance().getModContainer(modid).map(mod -> {
            Version version = mod.getMetadata().getVersion();
            String r = range.trim();
            if (r.length() < 2) return false;
            String[] bounds = r.substring(1, r.length() - 1).split(",", -1);
            try {
                StringBuilder predicate = new StringBuilder();
                if (bounds.length == 1) predicate.append("=").append(bounds[0].trim());
                else {
                    if (!bounds[0].isBlank()) predicate.append(r.charAt(0) == '[' ? ">=" : ">").append(bounds[0].trim()).append(' ');
                    if (!bounds[1].isBlank()) predicate.append(r.charAt(r.length() - 1) == ']' ? "<=" : "<").append(bounds[1].trim());
                }
                return predicate.isEmpty() || VersionPredicate.parse(predicate.toString().trim()).test(version);
            } catch (VersionParsingException e) {
                return false;
            }
        }).orElse(false);
    }

    private CraftingHelper() {}
}
