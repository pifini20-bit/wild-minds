package com.wildminds.liveengine.render.nametag;

import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import com.wildminds.liveengine.genetics.GeneticsPreset;

public record NametagSkinConfig(@Nullable ResourceLocation texture, boolean applySaddle, GeneticsPreset genetics) {
   public boolean composed() {
      return this.texture == null;
   }
}
