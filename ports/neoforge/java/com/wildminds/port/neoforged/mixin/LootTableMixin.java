package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.common.extensions.LootTableExtension;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** NeoForge's LootTable patch: pools by name (by index here, see {@link LootTableExtension}) and the table's id. */
@Mixin(LootTable.class)
public abstract class LootTableMixin implements LootTableExtension {
    @Shadow @Final @Mutable private List<LootPool> pools;
    @Unique @Nullable private Identifier neoport$id;

    @Unique
    private int neoport$index(String name) {
        if ("main".equals(name)) return pools.isEmpty() ? -1 : 0;
        if (name.startsWith("pool")) {
            try {
                int i = Integer.parseInt(name.substring(4));
                return i >= 0 && i < pools.size() ? i : -1;
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        return -1;
    }

    @Override
    @Nullable
    public LootPool getPool(String name) {
        int i = neoport$index(name);
        return i < 0 ? null : pools.get(i);
    }

    @Override
    @Nullable
    public LootPool removePool(String name) {
        int i = neoport$index(name);
        if (i < 0) return null;
        List<LootPool> copy = new ArrayList<>(pools);
        LootPool removed = copy.remove(i);
        pools = copy;
        return removed;
    }

    @Override
    public void addPool(LootPool pool) {
        List<LootPool> copy = new ArrayList<>(pools);
        copy.add(pool);
        pools = copy;
    }

    @Override
    @Nullable
    public Identifier getLootTableId() {
        return neoport$id;
    }

    @Override
    public void setLootTableId(Identifier id) {
        this.neoport$id = id;
    }
}
