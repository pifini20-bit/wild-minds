package com.wildminds.liveengine.platform.fabric;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import com.wildminds.liveengine.platform.registry.ItemFactory;

/** 26.2's spawn eggs name their entity on their properties; their colours are their item model's (the egg colours go). */
final class FabricItems implements ItemFactory {
   @Override
   public SpawnEggItem spawnEgg(Supplier<? extends EntityType<? extends Mob>> type, int backgroundColor, int highlightColor, Properties properties) {
      return new SpawnEggItem(properties.spawnEgg(type.get()));
   }
}
