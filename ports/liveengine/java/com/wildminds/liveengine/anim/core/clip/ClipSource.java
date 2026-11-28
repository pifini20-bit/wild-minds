package com.wildminds.liveengine.anim.core.clip;

import java.util.List;
import com.wildminds.liveengine.anim.core.molang.Node;

public record ClipSource(String name, double length, Clip.Loop loop, List<ClipSource.TrackSource> tracks, List<Clip.Sound> sounds) {
   public record Key(double time, Node x, Node y, Node z, String easing, double[] args) {
   }

   public record TrackSource(String bone, List<ClipSource.Key> rotation, List<ClipSource.Key> position, List<ClipSource.Key> scale) {
   }
}
