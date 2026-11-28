package com.wildminds.liveengine.anim.core.limb;

public record LegGait(
   double lift,
   double sway,
   double stride,
   double frontLift,
   double frontSway,
   double frontStride,
   double rearLift,
   double rearSway,
   double rearStride,
   double supportRight,
   double supportForward,
   double frontLeftImpact,
   double frontRightImpact,
   double rearLeftImpact,
   double rearRightImpact,
   double frontLeftLiftoff,
   double frontRightLiftoff,
   double rearLeftLiftoff,
   double rearRightLiftoff
) {
   public static final LegGait NONE = new LegGait(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
}
