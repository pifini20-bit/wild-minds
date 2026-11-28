package com.wildminds.liveengine.fauna.move;

public final class RibbonTuning {
   public static final double L1_TURN_DEGREES = 90.0;
   public static final int ARC_SAMPLES = 3;
   public static final int AIM_BISECTIONS = 3;
   public static final double FLYOVER_LEG_SHARE = 0.5;
   public static final int PROJECT_WINDOW = 2;
   public static final double[] APPROACH_BEARINGS = new double[]{0.0, Math.PI / 2, -Math.PI / 2, Math.PI};

   private RibbonTuning() {
   }
}
