package com.wildminds.liveengine.fauna.behavior;

public record Bout(boolean hurtRecently, float observed, float girth, long hurtAt) {
   public static final Bout NONE = new Bout(false, 0.0F, 0.0F, Long.MIN_VALUE);
}
