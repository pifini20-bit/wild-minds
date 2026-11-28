package com.wildminds.liveengine.fauna.behavior;

import java.util.UUID;
import javax.annotation.Nullable;

public interface Fighting {
   Engage engagement();

   @Nullable
   UUID engagedWith();

   boolean armed();
}
