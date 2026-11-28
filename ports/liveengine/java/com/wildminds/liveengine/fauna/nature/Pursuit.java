package com.wildminds.liveengine.fauna.nature;

import java.util.Set;
import com.wildminds.liveengine.fauna.behavior.Behavior;
import com.wildminds.liveengine.fauna.drive.Drive;

public record Pursuit(Drive drive, Behavior behavior, Handoff handoff, Set<Class<?>> endowments) {
   public String id() {
      return this.drive.id();
   }
}
