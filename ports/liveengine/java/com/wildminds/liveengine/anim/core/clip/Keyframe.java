package com.wildminds.liveengine.anim.core.clip;

import com.wildminds.liveengine.anim.core.molang.Molang;

public record Keyframe(double length, Molang.Value start, Molang.Value end, Easing easing, double[] args) {
}
