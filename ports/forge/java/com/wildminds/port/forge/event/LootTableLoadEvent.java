package com.wildminds.port.forge.event;

import com.wildminds.port.forge.eventbus.api.Cancelable;
import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootTable;

@Cancelable
public class LootTableLoadEvent extends Event {
    private final Identifier name;
    private LootTable table;

    public LootTableLoadEvent(Identifier name, LootTable table) {
        this.name = name;
        this.table = table;
    }

    public Identifier getName() { return this.name; }
    public LootTable getTable() { return this.table; }
    public void setTable(LootTable table) { this.table = table; }
}
