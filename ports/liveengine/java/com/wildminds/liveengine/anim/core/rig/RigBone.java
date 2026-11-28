package com.wildminds.liveengine.anim.core.rig;

import java.util.List;

public record RigBone(
   int index,
   String name,
   int parent,
   float pivotX,
   float pivotY,
   float pivotZ,
   float restX,
   float restY,
   float restZ,
   List<RigCube> cubes,
   int[] children,
   boolean helper
) {
}
