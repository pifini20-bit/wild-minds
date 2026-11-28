package com.wildminds.liveengine.anim.clip;

import java.util.Collection;
import java.util.Set;
import com.wildminds.liveengine.anim.core.rig.Bone;

public final class BoneMask {
   public static final BoneMask ALL = new BoneMask(Set.of(), false);
   private final Set<String> names;
   private final boolean only;

   private BoneMask(Set<String> names, boolean only) {
      this.names = names;
      this.only = only;
   }

   public static BoneMask only(Collection<String> names) {
      return new BoneMask(Set.copyOf(names), true);
   }

   public static BoneMask except(Collection<String> names) {
      return new BoneMask(Set.copyOf(names), false);
   }

   public boolean includes(Bone bone) {
      if (this.names.isEmpty()) {
         return !this.only;
      } else {
         boolean under = false;

         for (Bone b = bone; b != null; b = b.getParent()) {
            if (this.names.contains(b.getName())) {
               under = true;
               break;
            }
         }

         return under == this.only;
      }
   }
}
