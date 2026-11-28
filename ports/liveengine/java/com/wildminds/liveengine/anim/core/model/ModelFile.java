package com.wildminds.liveengine.anim.core.model;

import com.wildminds.liveengine.anim.core.model.codec.ModelCodec;
import com.wildminds.liveengine.anim.core.rig.Rig;

public final class ModelFile {
   public static final int MAGIC = 1279544646;

   private ModelFile() {
   }

   public static Model read(byte[] bytes, Rig rig) {
      return ModelCodec.current().readModel(bytes, rig);
   }
}
