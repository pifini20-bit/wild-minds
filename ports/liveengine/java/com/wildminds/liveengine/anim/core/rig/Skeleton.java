package com.wildminds.liveengine.anim.core.rig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Skeleton {
   private final Rig rig;
   private final Pose pose;
   private final Bone[] bones;
   private final List<Bone> roots;
   private final Map<String, Bone> byName;
   private final boolean[] hidden;
   private final boolean[] childrenHidden;
   private final List<List<Bone>> chains;

   public Skeleton(Rig rig) {
      this.rig = rig;
      this.pose = new Pose(rig);
      this.bones = new Bone[rig.size()];
      List<Bone> tops = new ArrayList<>();
      Map<String, Bone> names = new LinkedHashMap<>();

      for (RigBone bone : rig.bones()) {
         Bone view = new Bone(this, bone);
         this.bones[bone.index()] = view;
         names.put(bone.name(), view);
         if (bone.parent() < 0) {
            tops.add(view);
         }
      }

      this.roots = List.copyOf(tops);
      this.byName = Collections.unmodifiableMap(names);
      this.chains = new ArrayList<>(Collections.nCopies(this.bones.length, null));
      this.hidden = new boolean[this.bones.length];
      this.childrenHidden = new boolean[this.bones.length];
   }

   boolean hidden(int bone) {
      return this.hidden[bone];
   }

   void hidden(int bone, boolean value) {
      this.hidden[bone] = value;
   }

   boolean childrenHidden(int bone) {
      return this.childrenHidden[bone];
   }

   void childrenHidden(int bone, boolean value) {
      this.childrenHidden[bone] = value;
   }

   public Rig rig() {
      return this.rig;
   }

   public Pose pose() {
      return this.pose;
   }

   public Bone bone(int index) {
      return this.bones[index];
   }

   public Bone getBoneOrNull(String name) {
      return this.byName.get(name);
   }

   public Map<String, Bone> getBonesByName() {
      return this.byName;
   }

   public List<Bone> getTopLevelBones() {
      return this.roots;
   }

   public List<Bone> topDown(Bone leaf) {
      int i = leaf.index();
      List<Bone> chain = this.chains.get(i);
      if (chain == null) {
         List<Bone> down = new ArrayList<>();

         for (Bone b = leaf; b != null; b = b.getParent()) {
            down.add(0, b);
         }

         chain = List.copyOf(down);
         this.chains.set(i, chain);
      }

      return chain;
   }
}
