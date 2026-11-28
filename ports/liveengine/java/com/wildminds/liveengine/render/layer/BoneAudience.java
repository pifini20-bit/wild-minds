package com.wildminds.liveengine.render.layer;

import java.util.Set;
import com.wildminds.liveengine.render.RenderContext;

public interface BoneAudience {
   void wantedBones(RenderContext<?> var1, Set<String> var2);
}
