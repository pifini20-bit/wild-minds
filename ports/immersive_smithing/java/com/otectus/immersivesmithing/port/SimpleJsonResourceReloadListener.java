package com.otectus.immersivesmithing.port;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.otectus.immersivesmithing.ImmersiveSmithing;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** 1.20.1's Gson-based SimpleJsonResourceReloadListener (26.2's takes a codec) for the Immersive Smithing port. */
public abstract class SimpleJsonResourceReloadListener extends SimplePreparableReloadListener<Map<Identifier, JsonElement>> {
    private final Gson gson;
    private final FileToIdConverter files;

    protected SimpleJsonResourceReloadListener(Gson gson, String directory) {
        this.gson = gson;
        this.files = FileToIdConverter.json(directory);
    }

    @Override
    protected Map<Identifier, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<Identifier, JsonElement> out = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : this.files.listMatchingResources(manager).entrySet()) {
            Identifier id = this.files.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement json = GsonHelper.fromJson(this.gson, reader, JsonElement.class);
                if (out.putIfAbsent(id, json) != null) throw new IllegalStateException("Duplicate data file ignored with ID " + id);
            } catch (Exception e) {
                ImmersiveSmithing.LOGGER.error("Couldn't parse data file {} from {}", id, entry.getKey(), e);
            }
        }
        return out;
    }
}
