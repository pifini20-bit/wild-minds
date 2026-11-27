package com.wildminds.port.forge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;

public record TagEmptyCondition(TagKey<Item> tag) implements ICondition {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath("forge", "tag_empty");

    public TagEmptyCondition(String location) {
        this(TagKey.create(Registries.ITEM, Identifier.parse(location)));
    }

    @Override public Identifier getID() { return NAME; }
    @Override public boolean test(IContext context) { return context.getTag(this.tag).isEmpty(); }

    public static class Serializer implements IConditionSerializer<TagEmptyCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, TagEmptyCondition value) { json.addProperty("tag", value.tag().location().toString()); }
        @Override public TagEmptyCondition read(JsonObject json) { return new TagEmptyCondition(GsonHelper.getAsString(json, "tag")); }
        @Override public Identifier getID() { return NAME; }
    }
}
