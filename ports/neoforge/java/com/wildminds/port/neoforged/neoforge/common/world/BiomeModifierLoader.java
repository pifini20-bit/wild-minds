package com.wildminds.port.neoforged.neoforge.common.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.GenerationStep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NeoForge's biome modifiers ({@code data/<ns>/neoforge/biome_modifier/*.json} in the ported mods) applied through
 * Fabric's biome modification API: {@code neoforge:add_features} and {@code neoforge:add_spawns}, with biomes given as a
 * tag, an id, a list, or NeoForge's {@code and}, {@code or}, {@code not} and {@code any} holder sets. They are read from
 * the jar once, at start-up (a data pack cannot change them, as it can on NeoForge).
 */
public final class BiomeModifierLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoForgePort");

    public static void load() {
        int count = 0;
        for (Path root : FabricLoader.getInstance().getModContainer("wildminds").orElseThrow().getRootPaths()) {
            Path data = root.resolve("data");
            if (!Files.isDirectory(data)) continue;
            try (Stream<Path> namespaces = Files.list(data)) {
                for (Path ns : namespaces.toList()) {
                    Path dir = ns.resolve("neoforge/biome_modifier");
                    if (!Files.isDirectory(dir)) continue;
                    try (Stream<Path> files = Files.walk(dir)) {
                        for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                            try (Reader reader = Files.newBufferedReader(file)) {
                                if (apply(JsonParser.parseReader(reader).getAsJsonObject())) count++;
                            } catch (RuntimeException e) {
                                LOGGER.error("Could not apply biome modifier {}", file, e);
                            }
                        }
                    }
                }
            } catch (IOException e) {
                LOGGER.error("Could not read biome modifiers in {}", root, e);
            }
        }
        LOGGER.info("Applied {} NeoForge biome modifiers", count);
    }

    private static boolean apply(JsonObject json) {
        String type = json.get("type").getAsString();
        switch (type) {
            case "neoforge:add_features" -> {
                Predicate<BiomeSelectionContext> biomes = biomes(json.get("biomes"));
                GenerationStep.Decoration step = GenerationStep.Decoration.valueOf(json.get("step").getAsString().toUpperCase(java.util.Locale.ROOT));
                for (String feature : strings(json.get("features"))) {
                    BiomeModifications.addFeature(biomes, step, ResourceKey.create(Registries.PLACED_FEATURE, Identifier.parse(feature)));
                }
                return true;
            }
            case "neoforge:add_spawns" -> {
                Predicate<BiomeSelectionContext> biomes = biomes(json.get("biomes"));
                JsonElement spawners = json.get("spawners");
                List<JsonObject> list = new ArrayList<>();
                if (spawners.isJsonArray()) spawners.getAsJsonArray().forEach(e -> list.add(e.getAsJsonObject()));
                else list.add(spawners.getAsJsonObject());
                for (JsonObject spawner : list) {
                    EntityType<?> entity = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(spawner.get("type").getAsString()));
                    BiomeModifications.addSpawn(biomes, entity.getCategory(), entity, spawner.get("weight").getAsInt(),
                            spawner.get("minCount").getAsInt(), spawner.get("maxCount").getAsInt());
                }
                return true;
            }
            case "neoforge:none" -> {
                return false;
            }
            default -> {
                LOGGER.warn("Biome modifier type {} is not supported", type);
                return false;
            }
        }
    }

    private static List<String> strings(JsonElement json) {
        List<String> out = new ArrayList<>();
        if (json.isJsonArray()) json.getAsJsonArray().forEach(e -> out.add(e.getAsString()));
        else out.add(json.getAsString());
        return out;
    }

    /** A NeoForge biome holder set as a selector. */
    private static Predicate<BiomeSelectionContext> biomes(JsonElement json) {
        if (json.isJsonPrimitive()) {
            String s = json.getAsString();
            if (s.startsWith("#")) {
                TagKey<net.minecraft.world.level.biome.Biome> tag = TagKey.create(Registries.BIOME, Identifier.parse(s.substring(1)));
                return context -> context.hasTag(tag);
            }
            Identifier id = Identifier.parse(s);
            return context -> context.getBiomeKey().identifier().equals(id);
        }
        if (json.isJsonArray()) {
            List<Predicate<BiomeSelectionContext>> any = new ArrayList<>();
            json.getAsJsonArray().forEach(e -> any.add(biomes(e)));
            return context -> any.stream().anyMatch(p -> p.test(context));
        }
        JsonObject object = json.getAsJsonObject();
        String type = object.get("type").getAsString();
        return switch (type) {
            case "neoforge:and" -> {
                List<Predicate<BiomeSelectionContext>> all = list(object.getAsJsonArray("values"));
                yield context -> all.stream().allMatch(p -> p.test(context));
            }
            case "neoforge:or" -> {
                List<Predicate<BiomeSelectionContext>> any = list(object.getAsJsonArray("values"));
                yield context -> any.stream().anyMatch(p -> p.test(context));
            }
            case "neoforge:not" -> biomes(object.get("value")).negate();
            case "neoforge:any" -> context -> true;
            default -> throw new IllegalArgumentException("Unknown biome holder set type " + type);
        };
    }

    private static List<Predicate<BiomeSelectionContext>> list(JsonArray array) {
        List<Predicate<BiomeSelectionContext>> out = new ArrayList<>();
        array.forEach(e -> out.add(biomes(e)));
        return out;
    }

    private BiomeModifierLoader() {}
}
