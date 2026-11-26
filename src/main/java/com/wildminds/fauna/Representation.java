package com.wildminds.fauna;

import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What a creature knows of one other (Dragons Library's fauna.know.Representation): where it last saw it and how it was
 * moving, whether it sees it now, and how it feels about it. Alarm (fear of it) and anger (at it) rise with what it does
 * and fade with half-lives set by temper (nervous creatures stay alarmed longer, aggressive ones angry); heat is anger
 * of the moment, fading in seconds. Familiarity grows while it is near and does no harm, and calms alarm at its
 * approach. Crowding is how far inside the creature's personal space it is.
 */
public final class Representation {
   final UUID id;
   /** Its entity's id in this world (-1 until seen again, when remembered from before). */
   int entityId;
   /** What it is called (a player's name, a villager's), for what is said about it. */
   String name = "";
   /** How much it fears this one as a hunter of its kind (0: not one). */
   float predator;
   /** One of the young. */
   boolean young;
   final boolean player;
   final boolean kin;
   final boolean hostile;
   Vec3 pos;
   Vec3 vel = Vec3.ZERO;
   long seenAt;
   boolean visible;
   /** Its size against the creature's own (1 the same; a calf before a colossus is small). */
   float fearShare;
   float alarm;
   float anger;
   float heat;
   float familiarity;
   float crowding;
   long hurtUsAt = Long.MIN_VALUE;

   Representation(UUID id, int entityId, boolean player, boolean kin, boolean hostile, Vec3 pos, long now) {
      this.id = id;
      this.entityId = entityId;
      this.player = player;
      this.kin = kin;
      this.hostile = hostile;
      this.pos = pos;
      this.seenAt = now;
   }

   /** How sure it is of where this one is: 1 while seen, fading over two seconds once out of sight. */
   public float find(long now) {
      return this.visible ? 1.0F : (float)Math.exp(-(now - this.seenAt) / 40.0);
   }

   /** Where it reckons this one is now: where it was, carried on as it was moving (for two seconds at most). */
   public Vec3 estimate(long now) {
      return this.pos.add(this.vel.scale(Math.min(40L, Math.max(0L, now - this.seenAt))));
   }

   /** Fear felt for it: its alarm, by its size against ours, a cornered creature less afraid of what is its own size. */
   public float fright() {
      return this.alarm * this.fearShare;
   }

   /** Anger that will act: what is big frightens more than it angers. */
   public float angerShare() {
      return Mth.clamp(1.15F - this.fearShare * 0.5F, 0.3F, 1.0F);
   }

   /** A blow struck at it: anger and heat ease by {@code factor}. */
   public void cool(float factor) {
      this.anger *= factor;
      this.heat *= factor * 0.6F;
   }

   /** It stays where it is not wanted: anger and heat build. */
   public void provoke(float anger, float heat) {
      this.anger = Math.min(1.5F, this.anger + anger);
      this.heat = Math.min(1.0F, this.heat + heat);
   }

   void decay(float alarmHalfLife, float angerHalfLife) {
      this.alarm *= (float)Math.pow(0.5, 1.0 / alarmHalfLife);
      this.anger *= (float)Math.pow(0.5, 1.0 / angerHalfLife);
      this.heat *= 0.97F;
      this.alarm = Math.min(this.alarm, 1.5F);
      this.anger = Math.min(this.anger, 1.5F);
   }

   public UUID id() {
      return this.id;
   }

   public String name() {
      return this.name;
   }

   /** It meets {@code by} as friends do (talking together): familiarity grows. */
   public void befriend(float by) {
      this.familiarity = Math.max(0.0F, Math.min(1.0F, this.familiarity + by));
   }

   public int entityId() {
      return this.entityId;
   }

   public boolean isPlayer() {
      return this.player;
   }

   public boolean kin() {
      return this.kin;
   }

   public boolean young() {
      return this.young;
   }

   public boolean visible() {
      return this.visible;
   }

   public float alarm() {
      return this.alarm;
   }

   public float anger() {
      return this.anger;
   }

   public float familiarity() {
      return this.familiarity;
   }

   public float crowding() {
      return this.crowding;
   }

   @Override
   public String toString() {
      return String.format(java.util.Locale.ROOT, "%s%s%s alarm=%.2f anger=%.2f heat=%.2f fam=%.2f crowd=%.2f", this.player ? "player " : "",
         this.name.isEmpty() ? "" : this.name + " ", this.id.toString().substring(0, 8), this.alarm, this.anger, this.heat, this.familiarity, this.crowding);
   }
}
