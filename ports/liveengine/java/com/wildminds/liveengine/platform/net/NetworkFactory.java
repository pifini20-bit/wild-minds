package com.wildminds.liveengine.platform.net;

import net.minecraft.resources.Identifier;

public interface NetworkFactory {
   Channel channel(Identifier var1, String var2, boolean var3);
}
