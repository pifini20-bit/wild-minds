package com.wildminds.worldengine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * What a world knows of one player in it (the Live Engine's Representation, for a world): where they were last and
 * whether they are in the world now; how they have been faring (hardship: rising when they are hurt, much more when
 * they die, fading over minutes); how long it has watched them (a newcomer is given a grace before any danger is sent
 * their way); when anything last happened about them (it favours those to whom nothing has, lately); and where they
 * are: in which settlement, on the surface or under it, under the open sky, by day or night, and the places near them
 * that its events may be about (the sites: a settlement's bell, a bandit camp, a road), as Wild Minds sees them.
 */
public final class Representation {
   final UUID id;
   String name = "";
   BlockPos pos = BlockPos.ZERO;
   boolean present;
   long seenAt;
   /** 0 to 1.5: how hard a time they have had lately. */
   float hardship;
   /** Ticks it has watched them, in all. */
   long watched;
   /** When anything last happened about them (game time; never: very long ago). */
   long lastHappened = Long.MIN_VALUE / 2;
   float health = 1.0F;
   /** The settlement they are in (its id and name), if any. */
   @Nullable UUID settlement;
   String settlementName = "";
   /** On the surface (not deep under it), and under the open sky. */
   boolean surface = true;
   boolean openSky = true;
   /** Which biome they are in (its id), for what passes through it. */
   String biome = "";
   /** The places near them its events may be about, by what they are ("camp", "road", "bell"). */
   final Map<String, BlockPos> sites = new HashMap<>();

   Representation(UUID id) {
      this.id = id;
   }

   /** How long since anything happened about them: 0 just now, 1 twenty minutes or more since. */
   public float quiet(long now) {
      return (float)Mth.clamp((now - this.lastHappened) / 24000.0, 0.0, 1.0);
   }

   /** Whether it has watched them long enough to send danger their way (ten minutes, less in a wrathful world). */
   public boolean graced(float wrath) {
      return this.watched < (long)(12000L * (1.0F - 0.7F * wrath));
   }

   void decay(float seconds) {
      this.hardship *= (float)Math.pow(0.5, seconds / 600.0);
   }

   public UUID id() {
      return this.id;
   }

   public String name() {
      return this.name;
   }

   public BlockPos pos() {
      return this.pos;
   }

   public boolean present() {
      return this.present;
   }

   public float hardship() {
      return this.hardship;
   }

   public long watched() {
      return this.watched;
   }

   public long lastHappened() {
      return this.lastHappened;
   }

   public float health() {
      return this.health;
   }

   public @Nullable UUID settlement() {
      return this.settlement;
   }

   public String settlementName() {
      return this.settlementName;
   }

   public boolean surface() {
      return this.surface;
   }

   public boolean openSky() {
      return this.openSky;
   }

   public String biome() {
      return this.biome;
   }

   public @Nullable BlockPos site(String what) {
      return this.sites.get(what);
   }

   // ---- what Wild Minds' lookout tells it of them

   public void where(@Nullable UUID settlement, String settlementName, boolean surface, boolean openSky, String biome) {
      this.settlement = settlement;
      this.settlementName = settlementName;
      this.surface = surface;
      this.openSky = openSky;
      this.biome = biome;
   }

   public void site(String what, @Nullable BlockPos at) {
      if (at == null) {
         this.sites.remove(what);
      } else {
         this.sites.put(what, at.immutable());
      }
   }

   @Override
   public String toString() {
      return String.format(java.util.Locale.ROOT, "%s%s hardship=%.2f health=%.2f watched=%ds %s%s%s sites=%s", this.name.isEmpty() ? this.id.toString().substring(0, 8)
         : this.name, this.present ? "" : " (away)", this.hardship, this.health, this.watched / 20L, this.settlement == null ? "in the wild"
         : "in " + this.settlementName, this.surface ? "" : ", underground", this.openSky ? ", under the sky" : "", this.sites.keySet());
   }
}
