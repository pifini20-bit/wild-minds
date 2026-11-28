package com.wildminds.liveengine.platform.forge;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import com.wildminds.port.forge.common.ForgeSpawnEggItem;
import com.wildminds.liveengine.platform.registry.ItemFactory;

final class ForgeItems implements ItemFactory {
   @Override
   public SpawnEggItem spawnEgg(Supplier<? extends EntityType<? extends Mob>> type, int backgroundColor, int highlightColor, Properties properties) {
      return new ForgeSpawnEggItem(type, backgroundColor, highlightColor, properties);
   }
}
