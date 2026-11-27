package com.wildminds.port.forge.common.loot;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.wildminds.port.forge.registries.ForgeRegistries;
import com.wildminds.port.forge.registries.IForgeRegistry;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Forge's global loot modifiers on Fabric: {@code data/forge/loot_modifiers/global_loot_modifiers.json} lists the
 * modifier files to load (as on Forge); Fabric's MODIFY_DROPS event runs them over every loot table's drops.
 */
public class LootModifierManager extends SimplePreparableReloadListener<Map<Identifier, JsonElement>> {
    private static final Logger LOG = LoggerFactory.getLogger("ForgePort");
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final IForgeRegistry<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            (IForgeRegistry) ForgeRegistries.byKey(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS);
    @SuppressWarnings("unchecked")
    public static final Codec<IGlobalLootModifier> DISPATCH = Identifier.CODEC.dispatch("type",
            m -> SERIALIZERS.getKey(m.codec()), id -> {
                Codec<? extends IGlobalLootModifier> c = SERIALIZERS.getValue(id);
                if (c == null) throw new IllegalArgumentException("Unknown loot modifier " + id);
                return com.mojang.serialization.MapCodec.assumeMapUnsafe((Codec<IGlobalLootModifier>) c);
            });
    private static volatile List<IGlobalLootModifier> modifiers = List.of();

    @Override
    protected Map<Identifier, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<Identifier, JsonElement> out = new LinkedHashMap<>();
        FileToIdConverter lister = FileToIdConverter.json("loot_modifiers");
        for (Map.Entry<Identifier, Resource> e : lister.listMatchingResources(manager).entrySet()) {
            try (Reader reader = e.getValue().openAsReader()) {
                out.put(lister.fileToId(e.getKey()), GsonHelper.parse(reader));
            } catch (Exception ex) {
                LOG.error("Could not read loot modifier {}", e.getKey(), ex);
            }
        }
        return out;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Identifier> order = new ArrayList<>();
        files.forEach((id, json) -> {
            if (id.getPath().equals("global_loot_modifiers") && json instanceof JsonObject o && o.has("entries")) {
                for (JsonElement e : o.getAsJsonArray("entries")) order.add(Identifier.parse(e.getAsString()));
            }
        });
        List<IGlobalLootModifier> out = new ArrayList<>();
        for (Identifier id : order) {
            JsonElement json = files.get(id);
            if (!(json instanceof JsonObject o) || !o.has("type")) continue;
            Codec<? extends IGlobalLootModifier> codec = SERIALIZERS.getValue(Identifier.parse(o.get("type").getAsString()));
            if (codec == null) {
                LOG.warn("Unknown loot modifier type in {}", id);
                continue;
            }
            ((Codec<IGlobalLootModifier>) codec).parse(JsonOps.INSTANCE, o).resultOrPartial(err -> LOG.error("Loot modifier {}: {}", id, err))
                    .ifPresent(out::add);
        }
        modifiers = List.copyOf(out);
    }

    public static void register() {
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.SERVER_DATA)
                .registerReloadListener(Identifier.fromNamespaceAndPath("forge", "loot_modifiers"), new LootModifierManager());
        net.fabricmc.fabric.api.loot.v3.LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
            if (modifiers.isEmpty()) return;
            ObjectArrayList<ItemStack> loot = new ObjectArrayList<>(drops);
            for (IGlobalLootModifier m : modifiers) loot = m.apply(loot, context);
            drops.clear();
            drops.addAll(loot);
        });
    }
}
