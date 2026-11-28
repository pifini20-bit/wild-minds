package com.wildminds.world;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * How one of the world's events goes, drawn before it happens (by the Storyteller, and, when it is ready, the language
 * model, the Bard): its shape (its parameters, each within its bounds: how long a storm lasts, how many bandits march,
 * how big a falling star is), its kind (what herd passes, what a caravan carries), its name, if it has one ("the Ember of
 * Haybury", "Wulfric the Red"), and its lines for each moment of it ("begin", "landed", "cry", "won"...). A line may hold
 * {name}, {place} and the like, filled as it is said.
 */
public final class Telling {
   public final String event;
   /** Whom it is about (a player's id), if anyone. */
   public final @Nullable UUID about;
   /** When it was drawn (game time). */
   public final long drawn;
   /** The place it is told of ("Oakhollow", "the wild"). */
   public final String place;
   String name = "";
   String kind = "";
   /** The look of the land it was drawn for (what herds it has), if that matters to it. */
   String land = "";
   final Map<String, Double> params = new LinkedHashMap<>();
   final Map<String, String> lines = new LinkedHashMap<>();
   /** The model has been asked for it; the model has told it; the event has begun (its name and shape are kept from then on). */
   boolean asked;
   boolean imagined;
   boolean begun;

   Telling(String event, @Nullable UUID about, long drawn, String place) {
      this.event = event;
      this.about = about;
      this.drawn = drawn;
      this.place = place;
   }

   public String name() {
      return this.name;
   }

   public String kind() {
      return this.kind;
   }

   /** Whether the language model told it. */
   public boolean imagined() {
      return this.imagined;
   }

   public Map<String, Double> params() {
      return java.util.Collections.unmodifiableMap(this.params);
   }

   public Map<String, String> lines() {
      return java.util.Collections.unmodifiableMap(this.lines);
   }

   public double num(String key) {
      return this.params.getOrDefault(key, Storyteller.low(this.event, key));
   }

   public int whole(String key) {
      return (int)Math.round(this.num(key));
   }

   public boolean flag(String key) {
      return this.num(key) >= 0.5;
   }

   /** Its line for {@code moment}, with {name} and {place} filled and each of {@code more} (key, value, key, value...). */
   public String line(String moment, String... more) {
      String s = this.lines.getOrDefault(moment, "");
      s = s.replace("{name}", this.name.isEmpty() ? "it" : this.name).replace("{place}", this.place).replace("{kind}", this.kind);
      for (int i = 0; i + 1 < more.length; i += 2) {
         s = s.replace("{" + more[i] + "}", more[i + 1]);
      }

      return Storyteller.sentences(s);
   }

   @Override
   public String toString() {
      return this.event + (this.name.isEmpty() ? "" : " \"" + this.name + "\"") + (this.kind.isEmpty() ? "" : " of " + this.kind) + " " + this.params
         + (this.imagined ? " (imagined)" : "") + " " + this.lines;
   }
}
