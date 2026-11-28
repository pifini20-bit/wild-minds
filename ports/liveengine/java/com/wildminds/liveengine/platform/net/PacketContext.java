package com.wildminds.liveengine.platform.net;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;

public interface PacketContext {
   void enqueueWork(Runnable var1);

   @Nullable
   ServerPlayer sender();
}
