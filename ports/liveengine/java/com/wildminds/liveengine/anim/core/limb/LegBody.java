package com.wildminds.liveengine.anim.core.limb;

import java.util.Map;
import java.util.Set;

public interface LegBody {
   int tick();

   int id();

   String transport();

   Stand stand();

   boolean stepsAllowed();

   boolean stepsMoving();

   boolean clipSteps();

   default Map<String, Double> gaitWeights() {
      return Map.of();
   }

   Set<String> limbsOff();

   Attitude.Applied attitude();

   Map<String, float[]> bodyWrites();

   double terrainPitch();

   double terrainRoll();

   LegProbe probe();
}
