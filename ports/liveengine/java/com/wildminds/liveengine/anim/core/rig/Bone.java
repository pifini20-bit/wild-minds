package com.wildminds.liveengine.anim.core.rig;

import java.util.List;

public final class Bone {
   private final Skeleton skeleton;
   private final RigBone rig;
   private List<Bone> children;

   Bone(Skeleton skeleton, RigBone rig) {
      this.skeleton = skeleton;
      this.rig = rig;
   }

   public RigBone rig() {
      return this.rig;
   }

   public Skeleton skeleton() {
      return this.skeleton;
   }

   public int index() {
      return this.rig.index();
   }

   public String getName() {
      return this.rig.name();
   }

   public Bone getParent() {
      return this.rig.parent() < 0 ? null : this.skeleton.bone(this.rig.parent());
   }

   public List<Bone> getChildBones() {
      if (this.children == null) {
         Bone[] out = new Bone[this.rig.children().length];

         for (int i = 0; i < out.length; i++) {
            out[i] = this.skeleton.bone(this.rig.children()[i]);
         }

         this.children = List.of(out);
      }

      return this.children;
   }

   public List<RigCube> getCubes() {
      return this.rig.cubes();
   }

   public float getPivotX() {
      return this.rig.pivotX();
   }

   public float getPivotY() {
      return this.rig.pivotY();
   }

   public float getPivotZ() {
      return this.rig.pivotZ();
   }

   public float restX() {
      return this.rig.restX();
   }

   public float restY() {
      return this.rig.restY();
   }

   public float restZ() {
      return this.rig.restZ();
   }

   Pose pose() {
      return this.skeleton.pose();
   }

   public boolean isHidden() {
      return this.skeleton.hidden(this.rig.index());
   }

   public void setHidden(boolean hidden) {
      this.skeleton.hidden(this.rig.index(), hidden);
      this.setChildrenHidden(hidden);
   }

   public boolean isHidingChildren() {
      return this.skeleton.childrenHidden(this.rig.index());
   }

   public void setChildrenHidden(boolean hidden) {
      this.skeleton.childrenHidden(this.rig.index(), hidden);
   }

   public int changed() {
      return this.skeleton.pose().changed(this.rig.index());
   }

   public void changed(int bits) {
      this.skeleton.pose().changed(this.rig.index(), bits);
   }

   public float getRotX() {
      return this.channel(0);
   }

   public float getRotY() {
      return this.channel(1);
   }

   public float getRotZ() {
      return this.channel(2);
   }

   public float getPosX() {
      return this.channel(3);
   }

   public float getPosY() {
      return this.channel(4);
   }

   public float getPosZ() {
      return this.channel(5);
   }

   public float getScaleX() {
      return this.channel(6);
   }

   public float getScaleY() {
      return this.channel(7);
   }

   public float getScaleZ() {
      return this.channel(8);
   }

   public void setRotX(float value) {
      this.set(0, value);
   }

   public void setRotY(float value) {
      this.set(1, value);
   }

   public void setRotZ(float value) {
      this.set(2, value);
   }

   public void setPosX(float value) {
      this.set(3, value);
   }

   public void setPosY(float value) {
      this.set(4, value);
   }

   public void setPosZ(float value) {
      this.set(5, value);
   }

   public void setScaleX(float value) {
      this.set(6, value);
   }

   public void setScaleY(float value) {
      this.set(7, value);
   }

   public void setScaleZ(float value) {
      this.set(8, value);
   }

   private float channel(int channel) {
      return this.skeleton.pose().get(this.rig.index(), channel);
   }

   private void set(int channel, float value) {
      this.skeleton.pose().set(this.rig.index(), channel, value);
   }

   @Override
   public String toString() {
      return this.rig.name();
   }
}
