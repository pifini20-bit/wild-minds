package com.wildminds.liveengine.attack.data.impact;

import com.mojang.serialization.Codec;
import com.wildminds.liveengine.attack.data.ImpactConfig;

public record ExtinguishImpact() implements ImpactConfig {
   public static final Codec<ExtinguishImpact> CODEC = Codec.unit(new ExtinguishImpact());

   @Override
   public String type() {
      return "extinguish";
   }
}
