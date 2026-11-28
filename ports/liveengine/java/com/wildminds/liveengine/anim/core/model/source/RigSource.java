package com.wildminds.liveengine.anim.core.model.source;

import java.util.List;
import com.wildminds.liveengine.anim.core.clip.ClipSource;

public record RigSource(
   String id,
   String base,
   List<RigSource.BoneSource> bones,
   List<RigSource.Removal> removed,
   List<RigSource.HelperSource> helpers,
   List<RigSource.SocketSource> sockets,
   List<ClipSource> clips
) {
   public record BoneSource(String name, String parent, double[] pivot, double[] rotation, boolean handle) {
   }

   public record HelperSource(String bone, int kind, float factor) {
   }

   public record Removal(String bone, boolean collapse) {
   }

   public record SocketSource(String name, String bone, double[] position, double[] rotation) {
   }
}
