package com.wildminds.port.forge.common.crafting.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wildminds.port.forge.common.crafting.CraftingHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;

import java.util.ArrayList;
import java.util.List;

public record AndCondition(ICondition... children) implements ICondition {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath("forge", "and");

    @Override public Identifier getID() { return NAME; }

    @Override
    public boolean test(IContext context) {
        for (ICondition c : this.children) if (!c.test(context)) return false;
        return true;
    }

    public static class Serializer implements IConditionSerializer<AndCondition> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public void write(JsonObject json, AndCondition value) {
            JsonArray values = new JsonArray();
            for (ICondition c : value.children()) values.add(CraftingHelper.serialize(c));
            json.add("values", values);
        }

        @Override
        public AndCondition read(JsonObject json) {
            List<ICondition> children = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "values")) children.add(CraftingHelper.getCondition(e.getAsJsonObject()));
            return new AndCondition(children.toArray(ICondition[]::new));
        }

        @Override public Identifier getID() { return NAME; }
    }
}
