package com.wildminds.liveengine.anim.core.rig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Rig {
   private final String identifier;
   private final int textureWidth;
   private final int textureHeight;
   private final List<RigBone> bones;
   private final Map<String, Integer> byName;
   private final List<String> problems;
   private final List<RigHelper> helpers;
   private final List<RigSocket> sockets;
   private final Map<String, Integer> socketByName;
   private final long hash;

   public static Rig of(String identifier, int textureWidth, int textureHeight, List<RigBone> bones, List<String> problems) {
      return of(identifier, textureWidth, textureHeight, bones, problems, List.of(), List.of(), 0L);
   }

   public static Rig of(
      String identifier,
      int textureWidth,
      int textureHeight,
      List<RigBone> bones,
      List<String> problems,
      List<RigHelper> helpers,
      List<RigSocket> sockets,
      long hash
   ) {
      for (int i = 0; i < bones.size(); i++) {
         RigBone bone = bones.get(i);
         if (bone.index() != i || bone.parent() >= i) {
            throw new IllegalArgumentException("bone " + bone.name() + " is out of order");
         }
      }

      for (RigHelper helper : helpers) {
         if (helper.bone() < 0 || helper.bone() >= bones.size()) {
            throw new IllegalArgumentException("a helper on bone " + helper.bone() + " of " + bones.size());
         }
      }

      return new Rig(identifier, textureWidth, textureHeight, bones, problems, helpers, sockets, hash);
   }

   private Rig(
      String identifier,
      int textureWidth,
      int textureHeight,
      List<RigBone> bones,
      List<String> problems,
      List<RigHelper> helpers,
      List<RigSocket> sockets,
      long hash
   ) {
      this.identifier = identifier;
      this.textureWidth = textureWidth;
      this.textureHeight = textureHeight;
      this.bones = List.copyOf(bones);
      this.problems = List.copyOf(problems);
      this.helpers = List.copyOf(helpers);
      this.sockets = List.copyOf(sockets);
      this.hash = hash;
      Map<String, Integer> names = new HashMap<>();

      for (RigBone bone : bones) {
         names.put(bone.name(), bone.index());
      }

      this.byName = Map.copyOf(names);
      Map<String, Integer> socketNames = new HashMap<>();

      for (int s = 0; s < this.sockets.size(); s++) {
         socketNames.putIfAbsent(this.sockets.get(s).name(), s);
      }

      this.socketByName = Map.copyOf(socketNames);
   }

   public String identifier() {
      return this.identifier;
   }

   public int textureWidth() {
      return this.textureWidth;
   }

   public int textureHeight() {
      return this.textureHeight;
   }

   public int size() {
      return this.bones.size();
   }

   public RigBone bone(int index) {
      return this.bones.get(index);
   }

   public RigBone bone(String name) {
      Integer index = this.byName.get(name);
      return index == null ? null : this.bones.get(index);
   }

   public int indexOf(String name) {
      Integer index = this.byName.get(name);
      return index == null ? -1 : index;
   }

   public List<RigBone> bones() {
      return this.bones;
   }

   public List<String> problems() {
      return this.problems;
   }

   public List<RigHelper> helpers() {
      return this.helpers;
   }

   public List<RigSocket> sockets() {
      return this.sockets;
   }

   public int socketIndex(String name) {
      Integer index = this.socketByName.get(name);
      return index == null ? -1 : index;
   }

   public int socketRef(int socket) {
      return this.bones.size() + this.helpers.size() + socket;
   }

   public RigSocket socketOf(int ref) {
      int socket = ref - this.bones.size() - this.helpers.size();
      return socket >= 0 && socket < this.sockets.size() ? this.sockets.get(socket) : null;
   }

   public long hash() {
      return this.hash;
   }
}
