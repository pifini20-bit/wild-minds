package com.wildminds.liveengine.anim.core.model;

import java.util.List;
import com.wildminds.liveengine.anim.core.clip.ClipReader;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.model.codec.ModelCodec;
import com.wildminds.liveengine.anim.core.rig.Rig;

public final class RigFile {
   public static final int MAGIC = 1195987526;

   private RigFile() {
   }

   public static RigFile.Compiled read(byte[] bytes) {
      return ModelCodec.current().readRig(bytes);
   }

   public record Compiled(Rig rig, List<ClipSource> clips) {
      public ClipReader.ClipFile clipFile() {
         return ClipReader.build(this.clips, List.of());
      }
   }
}
