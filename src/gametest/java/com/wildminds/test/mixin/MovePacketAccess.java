package com.wildminds.test.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Test-only access to the movement-check bookkeeping: a mock player starts out awaiting a teleport confirmation
 * (which makes the server ignore its moves), and vanilla scales its speed allowance by packets received per tick.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public interface MovePacketAccess {
   @Accessor("awaitingPositionFromClient")
   void wildmindstest$setAwaitingPositionFromClient(Vec3 position);

   @Accessor("receivedMovePacketCount")
   int wildmindstest$getReceivedMovePacketCount();

   @Accessor("knownMovePacketCount")
   void wildmindstest$setKnownMovePacketCount(int count);

   /** A real client sends "loaded" after the loading screen; until then the server ignores its moves and it can't be hurt. */
   @Invoker("markClientLoaded")
   void wildmindstest$markClientLoaded();
}
