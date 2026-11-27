package com.wildminds.port.forge.common.crafting.conditions;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

public interface IConditionSerializer<T extends ICondition> {
    void write(JsonObject json, T value);

    T read(JsonObject json);

    Identifier getID();

    default JsonObject getJson(T value) {
        JsonObject json = new JsonObject();
        write(json, value);
        json.addProperty("type", value.getID().toString());
        return json;
    }
}
