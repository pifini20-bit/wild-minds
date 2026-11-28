package com.wildminds.liveengine.platform.registry;

import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;

public interface RegEntry<T> extends Supplier<T> {
   @Override
   T get();

   Identifier id();

   Holder<T> holder();
}
