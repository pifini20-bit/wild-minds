package com.otectus.immersivesmithing.recipe;

import com.otectus.immersivesmithing.port.CraftingHelper;
import com.otectus.immersivesmithing.port.Port;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.otectus.immersivesmithing.minigame.ForgePattern;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON format:
 * <pre>
 * {
 *   "type": "immersive_smithing:smithing",
 *   "material": "minecraft:iron",
 *   "metal_units": 27,
 *   "auxiliary": [{"ingredient": {"item": "minecraft:stick"}, "count": 2}],
 *   "result": {"item": "minecraft:iron_pickaxe"},
 *   "forge_pattern": "immersive_smithing:standard",
 *   "anvil_pattern": "immersive_smithing:pickaxe",
 *   "keep_base_data": true,
 *   "process_profile": "immersive_smithing:straight_blade"
 * }
 * </pre>
 * {@code forge_pattern} is still read for compatibility but no longer used; {@code process_profile} is optional (the anvil
 * pattern, then the equipment classifier, choose one otherwise).
 * <pre>
 * </pre>
 */
public class SmithingRecipeSerializer {

    public SmithingRecipe fromJson(Identifier id, JsonObject json) {
        Identifier family = Identifier.parse(GsonHelper.getAsString(json, "material"));
        int units = epicPolicy(json) ? 1 : GsonHelper.getAsInt(json, "metal_units");
        if (units <= 0) throw new JsonParseException("metal_units must be positive");
        List<AuxiliaryIngredient> aux = new ArrayList<>();
        if (json.has("auxiliary")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "auxiliary")) {
                aux.add(AuxiliaryIngredient.fromJson(GsonHelper.convertToJsonObject(e, "auxiliary")));
            }
        }
        ItemStack result = Port.itemFromJson(GsonHelper.getAsJsonObject(json, "result"));
        if (result.isEmpty()) throw new JsonParseException("Smithing recipe result is empty");
        Identifier forgePattern = json.has("forge_pattern")
                ? Identifier.parse(GsonHelper.getAsString(json, "forge_pattern")) : ForgePattern.STANDARD;
        Identifier anvilPattern = json.has("anvil_pattern")
                ? Identifier.parse(GsonHelper.getAsString(json, "anvil_pattern")) : null;
        return new SmithingRecipe(id, family, units, aux, result, forgePattern, anvilPattern, false, null)
                .keepBaseData(GsonHelper.getAsBoolean(json, "keep_base_data", true))
                .resolveEpicSource(epicPolicy(json))
                .sources(ids(json, "replaces"), ids(json, "derived_from"))
                .processProfile(json.has("process_profile") ? Identifier.parse(GsonHelper.getAsString(json, "process_profile")) : null);
    }

    private static boolean epicPolicy(JsonObject json) {
        if (!json.has("source_policy")) return false;
        if (!GsonHelper.getAsString(json, "source_policy").equals("epic_knights")) {
            throw new JsonParseException("Unknown source_policy (expected epic_knights)");
        }
        return true;
    }

    private static List<Identifier> ids(JsonObject json, String key) {
        if (!json.has(key)) return List.of();
        List<Identifier> out = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, key)) out.add(Identifier.parse(GsonHelper.convertToString(e, key)));
        return out;
    }

    public @Nullable SmithingRecipe fromNetwork(Identifier id, FriendlyByteBuf buf) {
        Identifier family = buf.readIdentifier();
        int units = buf.readVarInt();
        int auxCount = buf.readVarInt();
        List<AuxiliaryIngredient> aux = new ArrayList<>(auxCount);
        for (int i = 0; i < auxCount; i++) aux.add(AuxiliaryIngredient.read(buf));
        ItemStack result = Port.readItem(buf);
        Identifier forgePattern = buf.readIdentifier();
        Identifier anvilPattern = buf.readBoolean() ? buf.readIdentifier() : null;
        boolean auto = buf.readBoolean();
        Identifier source = buf.readBoolean() ? buf.readIdentifier() : null;
        SmithingRecipe recipe = new SmithingRecipe(id, family, units, aux, result, forgePattern, anvilPattern, auto, source);
        recipe.keepBaseData(buf.readBoolean()).recoverableUnits(buf.readVarInt()).addedContentUnits(buf.readVarInt());
        recipe.processProfile(buf.readBoolean() ? buf.readIdentifier() : null);

        Component familyName = Port.readComponent(buf);
        int slots = buf.readVarInt();
        List<List<ItemStack>> display = new ArrayList<>(slots);
        for (int i = 0; i < slots; i++) {
            int n = buf.readVarInt();
            List<ItemStack> alternatives = new ArrayList<>(n);
            for (int j = 0; j < n; j++) alternatives.add(Port.readItem(buf));
            display.add(List.copyOf(alternatives));
        }
        Identifier resolved = buf.readIdentifier();
        recipe.setDisplay(familyName, List.copyOf(display), resolved);
        return recipe;
    }

    public void toNetwork(FriendlyByteBuf buf, SmithingRecipe recipe) {
        buf.writeIdentifier(recipe.family());
        buf.writeVarInt(recipe.metalUnits());
        buf.writeVarInt(recipe.auxiliary().size());
        recipe.auxiliary().forEach(a -> a.write(buf));
        Port.writeItem(buf, recipe.result());
        buf.writeIdentifier(recipe.forgePattern());
        buf.writeBoolean(recipe.explicitAnvilPattern() != null);
        if (recipe.explicitAnvilPattern() != null) buf.writeIdentifier(recipe.explicitAnvilPattern());
        buf.writeBoolean(recipe.isAuto());
        buf.writeBoolean(recipe.sourceRecipe() != null);
        if (recipe.sourceRecipe() != null) buf.writeIdentifier(recipe.sourceRecipe());
        buf.writeBoolean(recipe.keepsBaseData());
        buf.writeVarInt(recipe.recoverableUnits());
        buf.writeVarInt(recipe.addedContentUnits());
        buf.writeBoolean(recipe.processProfile() != null);
        if (recipe.processProfile() != null) buf.writeIdentifier(recipe.processProfile());

        Port.writeComponent(buf, recipe.familyName());
        buf.writeVarInt(recipe.metalDisplay().size());
        for (List<ItemStack> alternatives : recipe.metalDisplay()) {
            buf.writeVarInt(alternatives.size());
            alternatives.forEach(s -> Port.writeItem(buf, s));
        }
        buf.writeIdentifier(recipe.anvilPattern());
    }
}
