package com.wildminds.worldengine;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * What a world knows (the Live Engine's Knowledge, for a world): a Representation of each player who has been in it,
 * updated every five seconds (where they are, how they are; and from Wild Minds' lookout, the settlement they are in
 * and the places near them); the stimuli that move it: a player hurt (hardship, by how badly) or killed (much more).
 * Players are never forgotten: the world remembers how each has fared, across saving and loading.
 */
public final class Knowledge {
   /** How often it looks (ticks). */
   static final int SENSE_EVERY = 100;
   private final Map<UUID, Representation> known = new LinkedHashMap<>();

   Representation rep(UUID id) {
      return this.known.computeIfAbsent(id, Representation::new);
   }

   public Collection<Representation> all() {
      return this.known.values();
   }

   public @Nullable Representation get(UUID id) {
      return this.known.get(id);
   }

   /** Those in the world now. */
   public List<Representation> present() {
      return this.known.values().stream().filter(r -> r.present).toList();
   }

   void sense(WorldMind mind) {
      long now = mind.now();
      for (Representation r : this.known.values()) {
         r.present = false;
      }

      for (ServerPlayer p : mind.level().players()) {
         if (!p.isSpectator() && p.isAlive()) {
            this.look(mind, p, now);
         }
      }
   }

   /** {@code p} looked at now: where they are, how they are, what is near them. */
   Representation look(WorldMind mind, ServerPlayer p, long now) {
      Representation r = this.rep(p.getUUID());
      r.name = p.getName().getString();
      r.pos = p.blockPosition();
      r.present = true;
      if (r.seenAt > 0L && now - r.seenAt <= SENSE_EVERY * 3L) {
         r.watched += now - r.seenAt;
      }

      r.seenAt = now;
      r.health = Mth.clamp(p.getHealth() / Math.max(1.0F, p.getMaxHealth()), 0.0F, 1.0F);
      mind.lookout().look(mind, p, r);
      return r;
   }

   /** {@code p} hurt by {@code amount}: hardship, by how much of their health it was. */
   public void hurt(ServerPlayer p, float amount) {
      Representation r = this.rep(p.getUUID());
      r.hardship = Math.min(1.5F, r.hardship + Mth.clamp(amount / Math.max(1.0F, p.getMaxHealth()), 0.0F, 1.0F) * 0.4F);
   }

   /** {@code p} killed: a great deal of hardship. */
   public void died(ServerPlayer p) {
      Representation r = this.rep(p.getUUID());
      r.hardship = Math.min(1.5F, r.hardship + 0.8F);
   }

   void decay(float seconds) {
      for (Representation r : this.known.values()) {
         r.decay(seconds);
      }
   }

   /** One remembered from before (loaded with the world). */
   public void restore(UUID id, String name, float hardship, long watched, long lastHappened) {
      Representation r = this.rep(id);
      r.name = name;
      r.hardship = Math.max(r.hardship, hardship);
      r.watched = Math.max(r.watched, watched);
      r.lastHappened = Math.max(r.lastHappened, lastHappened);
   }

   /** The hardship of those in the world, together (at most 1.5). */
   public float hardship() {
      float sum = 0.0F;
      for (Representation r : this.known.values()) {
         if (r.present) {
            sum += r.hardship;
         }
      }

      return Math.min(1.5F, sum);
   }

   /** Whether any of those in the world has a site of {@code what} near them. */
   public boolean anySite(String what) {
      for (Representation r : this.known.values()) {
         if (r.present && r.sites.containsKey(what)) {
            return true;
         }
      }

      return false;
   }
}
