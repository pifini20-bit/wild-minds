package com.wildminds.liveengine.attack.data.delivery;

import com.mojang.serialization.Codec;

public sealed interface DeliveryConfig permits StreamDelivery, ChargedDelivery, InstantDelivery, BurstDelivery {
   Codec<DeliveryConfig> CODEC = Codec.STRING.<DeliveryConfig>dispatch("type", DeliveryConfig::type, key -> {
      return (com.mojang.serialization.MapCodec<? extends DeliveryConfig>) switch (key) {
         case "stream" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(StreamDelivery.CODEC);
         case "charged" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(ChargedDelivery.CODEC);
         case "instant" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(InstantDelivery.CODEC);
         case "burst" -> com.mojang.serialization.MapCodec.assumeMapUnsafe(BurstDelivery.CODEC);
         default -> throw new IllegalArgumentException("Unknown delivery type: " + key);
      };
   });

   String type();

   int cooldownTicks();
}
