package com.wildminds.port.forge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

public final class TrueCondition implements ICondition {
    public static final TrueCondition INSTANCE = new TrueCondition();
    private static final Identifier NAME = Identifier.fromNamespaceAndPath("forge", "true");

    private TrueCondition() {}

    @Override public Identifier getID() { return NAME; }
    @Override public boolean test(IContext context) { return true; }

    public static class Serializer implements IConditionSerializer<TrueCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, TrueCondition value) {}
        @Override public TrueCondition read(JsonObject json) { return TrueCondition.INSTANCE; }
        @Override public Identifier getID() { return NAME; }
    }
}
