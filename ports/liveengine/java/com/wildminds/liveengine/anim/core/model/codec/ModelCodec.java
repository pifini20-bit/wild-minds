package com.wildminds.liveengine.anim.core.model.codec;

import java.util.List;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.anim.core.rig.Rig;

public interface ModelCodec {
   int VERSION = 2;

   byte[] writeRig(Rig var1, List<ClipSource> var2, long var3);

   RigFile.Compiled readRig(byte[] var1);

   byte[] writeModel(ModelTables var1, long var2);

   Model readModel(byte[] var1, Rig var2);

   static ModelCodec current() {
      return JavaCodec.INSTANCE;
   }
}
