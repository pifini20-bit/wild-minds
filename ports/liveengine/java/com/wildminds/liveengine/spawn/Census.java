package com.wildminds.liveengine.spawn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.chassis.FaunaBase;

public final class Census {
   private final List<Census.Entry> entries;
   private final List<Census.Entry> absent;

   public Census(List<Census.Entry> entries) {
      this(entries, List.of());
   }

   public Census(List<Census.Entry> entries, List<Census.Entry> absent) {
      this.entries = new ArrayList<>(entries);
      this.absent = List.copyOf(absent);
   }

   public void add(Census.Entry entry) {
      this.entries.add(entry);
   }

   public static Census of(ServerLevel level) {
      Collection<String> hosts = SpawnRules.hosts();
      Population population = Population.of(level);
      long now = level.getGameTime();
      List<Census.Entry> entries = new ArrayList<>();
      Set<UUID> loaded = new HashSet<>();

      for (Entity entity : level.getAllEntities()) {
         if (entity instanceof Mob mob && mob.isAlive()) {
            String host = SpeciesAssets.hostOf(mob);
            if (mob instanceof FaunaBase || hosts.contains(host)) {
               loaded.add(mob.getUUID());
               if (tame(mob)) {
                  population.forget(mob.getUUID());
               } else {
                  Census.Entry entry = entryOf(mob, host);
                  entries.add(entry);
                  population.seen(mob.getUUID(), entry, lasting(mob), now);
               }
            }
         }
      }

      List<Census.Entry> absent = population.absent(loaded, level::areEntitiesLoaded, now, h -> SpawnSettings.of(h).despawn());
      return new Census(entries, absent);
   }

   public static void note(ServerLevel level, Mob mob) {
      Population population = Population.of(level);
      if (tame(mob)) {
         population.forget(mob.getUUID());
      } else {
         population.seen(mob.getUUID(), entryOf(mob, SpeciesAssets.hostOf(mob)), lasting(mob), level.getGameTime());
      }
   }

   private static boolean tame(Mob mob) {
      return mob instanceof TamableAnimal t && t.isTame();
   }

   private static boolean lasting(Mob mob) {
      return mob instanceof FaunaBase creature ? DespawnRule.lasting(creature.despawnFacts()) : mob.isPersistenceRequired() || mob.requiresCustomPersistence();
   }

   static Census.Entry entryOf(Mob mob, String host) {
      boolean roosted = mob instanceof FaunaBase creature && creature.holdsRoost();
      String variant = mob instanceof FaunaBase creaturex && creaturex.variantId() != null ? creaturex.variantId().toString() : null;
      return new Census.Entry(host, BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString(), !tame(mob), roosted, mob.position(), mob.tickCount, variant);
   }

   public int roostless(String host, Vec3 at, double radius) {
      double r2 = radius * radius;
      int n = 0;

      for (Census.Entry e : this.entries) {
         if (e.host().equals(host) && e.wild() && !e.roosted() && flat(e, at) <= r2) {
            n++;
         }
      }

      for (Census.Entry ex : this.absent) {
         if (ex.host().equals(host) && !ex.roosted() && flat(ex, at) <= r2) {
            n++;
         }
      }

      return n;
   }

   public int roostlessOfType(String type, Vec3 at, double radius) {
      double r2 = radius * radius;
      int n = 0;

      for (Census.Entry e : this.entries) {
         if (e.type().equals(type) && e.wild() && !e.roosted() && flat(e, at) <= r2) {
            n++;
         }
      }

      for (Census.Entry ex : this.absent) {
         if (ex.type().equals(type) && !ex.roosted() && flat(ex, at) <= r2) {
            n++;
         }
      }

      return n;
   }

   private static double flat(Census.Entry e, Vec3 at) {
      double dx = e.position().x - at.x();
      double dz = e.position().z - at.z();
      return dx * dx + dz * dz;
   }

   public int worldOf(SpawnRule rule) {
      int n = 0;

      for (Census.Entry e : this.entries) {
         if (e.countsFor(rule) && e.wild() && !e.roosted()) {
            n++;
         }
      }

      for (Census.Entry ex : this.absent) {
         if (ex.countsFor(rule) && !ex.roosted()) {
            n++;
         }
      }

      return n;
   }

   public int nearOf(SpawnRule rule, Vec3 at, double radius) {
      double r2 = radius * radius;
      int n = 0;

      for (Census.Entry e : this.entries) {
         if (e.countsFor(rule) && e.wild() && e.position().distanceToSqr(at) <= r2) {
            n++;
         }
      }

      for (Census.Entry ex : this.absent) {
         if (ex.countsFor(rule) && ex.position().distanceToSqr(at) <= r2) {
            n++;
         }
      }

      return n;
   }

   public int near(String host, Vec3 at, double radius) {
      double r2 = radius * radius;
      int n = 0;

      for (Census.Entry e : this.entries) {
         if (e.host().equals(host) && e.wild() && e.position().distanceToSqr(at) <= r2) {
            n++;
         }
      }

      return n;
   }

   public int nearOfType(String type, Vec3 at, double radius) {
      double r2 = radius * radius;
      int n = 0;

      for (Census.Entry e : this.entries) {
         if (e.type().equals(type) && e.wild() && e.position().distanceToSqr(at) <= r2) {
            n++;
         }
      }

      return n;
   }

   public List<Census.Entry> beacons(String type, long every, long period) {
      List<Census.Entry> out = new ArrayList<>();

      for (Census.Entry e : this.entries) {
         if (e.type().equals(type) && e.wild() && e.age() >= every && e.age() % every < period) {
            out.add(e);
         }
      }

      return out;
   }

   public Map<String, Census.Counts> byType(String host) {
      Map<String, int[]> counts = new TreeMap<>();

      for (Census.Entry e : this.entries) {
         if (e.host().equals(host) && e.wild()) {
            counts.computeIfAbsent(e.type(), t -> new int[3])[e.roosted() ? 1 : 0]++;
         }
      }

      for (Census.Entry ex : this.absent) {
         if (ex.host().equals(host)) {
            counts.computeIfAbsent(ex.type(), t -> new int[3])[2]++;
         }
      }

      Map<String, Census.Counts> out = new TreeMap<>();
      counts.forEach((type, c) -> out.put(type, new Census.Counts(c[0], c[1], c[2])));
      return out;
   }

   public List<String> hosts() {
      Set<String> out = new TreeSet<>();

      for (Census.Entry e : this.entries) {
         if (e.wild()) {
            out.add(e.host());
         }
      }

      for (Census.Entry ex : this.absent) {
         out.add(ex.host());
      }

      return List.copyOf(out);
   }

   public record Counts(int wildRoostless, int wildRoosted, int away) {
   }

   public record Entry(String host, String type, boolean wild, boolean roosted, Vec3 position, long age, @Nullable String variant) {
      public Entry(String host, String type, boolean wild, boolean roosted, Vec3 position, long age) {
         this(host, type, wild, roosted, position, age, null);
      }

      boolean countsFor(SpawnRule rule) {
         return !this.type.equals(rule.typeId()) ? false : rule.variant() == null || rule.variant().toString().equals(this.variant);
      }
   }
}
