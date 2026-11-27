package com.wildminds.port.forge.common.crafting.conditions;

import com.google.gson.JsonObject;
import com.wildminds.port.forge.common.crafting.CraftingHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;

public record NotCondition(ICondition child) implements ICondition {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath("forge", "not");

    @Override public Identifier getID() { return NAME; }
    @Override public boolean test(IContext context) { return !this.child.test(context); }

    public static class Serializer implements IConditionSerializer<NotCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, NotCondition value) { json.add("value", CraftingHelper.serialize(value.child())); }
        @Override public NotCondition read(JsonObject json) { return new NotCondition(CraftingHelper.getCondition(GsonHelper.getAsJsonObject(json, "value"))); }
        @Override public Identifier getID() { return NAME; }
    }
}
