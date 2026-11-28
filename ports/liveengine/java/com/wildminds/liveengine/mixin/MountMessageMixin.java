package com.wildminds.liveengine.mixin;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.ride.client.RideKeys;

@Mixin({ClientPacketListener.class})
public abstract class MountMessageMixin {
   @Redirect(
      method = {"handleSetEntityPassengersPacket"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"
      )
   )
   private MutableComponent liberanimalium$mountLine(String key, Object[] args) {
      LocalPlayer player = Minecraft.getInstance().player;
      KeyMapping dismount = player != null && player.getVehicle() instanceof FaunaBase body ? RideKeys.of(body).dismount() : null;
      return dismount == null ? Component.translatable(key, args) : Component.translatable(key, new Object[]{dismount.getTranslatedKeyMessage()});
   }
}
