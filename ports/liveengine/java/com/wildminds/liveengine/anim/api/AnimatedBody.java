package com.wildminds.liveengine.anim.api;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.event.EventTable;

public interface AnimatedBody {
   String animSpeciesId();

   String animClipPrefix();

   boolean hasClip(String var1);

   void playClip(String var1, String var2);

   void playVoice(String var1);

   Vec3 animPosition();

   default void animWash(int count) {
   }

   default Vec3 animBoneSpot(String bone) {
      return null;
   }

   Level animLevel();

   EventTable animEvents();
}
