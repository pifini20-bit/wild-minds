package com.wildminds.port.forge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;

public record ModLoadedCondition(String modid) implements ICondition {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath("forge", "mod_loaded");

    @Override public Identifier getID() { return NAME; }
    @Override public boolean test(IContext context) { return com.wildminds.port.forge.fml.ModList.get().isLoaded(this.modid); }

    public static class Serializer implements IConditionSerializer<ModLoadedCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, ModLoadedCondition value) { json.addProperty("modid", value.modid()); }
        @Override public ModLoadedCondition read(JsonObject json) { return new ModLoadedCondition(GsonHelper.getAsString(json, "modid")); }
        @Override public Identifier getID() { return NAME; }
    }
}
