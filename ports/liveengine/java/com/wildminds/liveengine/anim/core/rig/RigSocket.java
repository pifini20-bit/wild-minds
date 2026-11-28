package com.wildminds.liveengine.anim.core.rig;

public record RigSocket(
   String name, long hash, int bone, float positionX, float positionY, float positionZ, float rotationX, float rotationY, float rotationZ, float rotationW
) {
}
