package com.wildminds.port.forge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

public final class FalseCondition implements ICondition {
    public static final FalseCondition INSTANCE = new FalseCondition();
    private static final Identifier NAME = Identifier.fromNamespaceAndPath("forge", "false");

    private FalseCondition() {}

    @Override public Identifier getID() { return NAME; }
    @Override public boolean test(IContext context) { return false; }

    public static class Serializer implements IConditionSerializer<FalseCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, FalseCondition value) {}
        @Override public FalseCondition read(JsonObject json) { return FalseCondition.INSTANCE; }
        @Override public Identifier getID() { return NAME; }
    }
}
