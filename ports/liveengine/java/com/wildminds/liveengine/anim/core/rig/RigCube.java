package com.wildminds.liveengine.anim.core.rig;

import com.google.gson.JsonElement;

public record RigCube(
   float originX,
   float originY,
   float originZ,
   float sizeX,
   float sizeY,
   float sizeZ,
   float pivotX,
   float pivotY,
   float pivotZ,
   float rotX,
   float rotY,
   float rotZ,
   float inflate,
   boolean mirror,
   JsonElement uv,
   float[] corners,
   RigQuad[] quads
) {
}
