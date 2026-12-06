package com.wildminds.folk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * The musicians play. A musician (the Wild Folk's trade, at a music stand) with someone near stops now and then and plays
 * a short tune on a harp, guitar, flute or bell, notes drifting up from its head; it stands still while it does, and
 * looks to whoever it plays for. Which tune is chosen from a scale, so whatever it plays sounds well.
 */
public final class Performances {
   /** how far a listener may be, in blocks */
   private static final double HEARD = 40.0;
   private static final int LOOK = 20;
   /** semitones above the bottom of the note block's range, a pentatonic run over two octaves */
   private static final int[] SCALE = {0, 2, 4, 7, 9, 12, 14, 16, 19, 21};
   private static final List<Holder<SoundEvent>> INSTRUMENTS = List.of(SoundEvents.NOTE_BLOCK_HARP, SoundEvents.NOTE_BLOCK_GUITAR,
      SoundEvents.NOTE_BLOCK_FLUTE, SoundEvents.NOTE_BLOCK_BELL, SoundEvents.NOTE_BLOCK_CHIME);

   private record Tune(Holder<SoundEvent> by, int[] notes, int[] gaps) {
   }

   private static final class Playing {
      final Tune tune;
      int next;
      long at;

      Playing(Tune tune, long at) {
         this.tune = tune;
         this.at = at;
      }
   }

   private static final Map<UUID, Playing> ACTIVE = new HashMap<>();
   /** after a tune, a rest: the game time the musician may begin another */
   private static final Map<UUID, Long> RESTS = new HashMap<>();

   private Performances() {
   }

   static boolean musician(Villager v) {
      return v instanceof WildFolk && !v.isBaby() && v.getVillagerData().profession().is(com.wildminds.job.Workstations.MUSICIAN);
   }

   public static void tick(MinecraftServer server) {
      if (!com.wildminds.Config.get.folk.performances) {
         return;
      }

      long now = server.overworld().getGameTime();
      if (server.getTickCount() % 20 == 0) {
         for (ServerLevel level : server.getAllLevels()) {
            for (WildFolk f : level.getEntities(Folk.WILD_FOLK, Performances::musician)) {
               start(level, f, now);
            }
         }
      }

      if (ACTIVE.isEmpty()) {
         return;
      }

      for (Iterator<Map.Entry<UUID, Playing>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<UUID, Playing> e = it.next();
         Playing p = e.getValue();
         if (now < p.at) {
            continue;
         }

         Entity who = null;
         for (ServerLevel level : server.getAllLevels()) {
            who = level.getEntity(e.getKey());
            if (who != null) {
               break;
            }
         }

         if (!(who instanceof Villager v) || !v.isAlive() || v.isSleeping() || p.next >= p.tune.notes.length || v.hurtTime > 0) {
            RESTS.put(e.getKey(), now + 600L + (who == null ? 0 : who.getRandom().nextInt(900)));
            it.remove();
            continue;
         }

         note((ServerLevel)v.level(), v, p.tune.by, p.tune.notes[p.next]);
         p.at = now + p.tune.gaps[p.next];
         p.next++;
      }
   }

   private static void start(ServerLevel level, WildFolk f, long now) {
      if (ACTIVE.containsKey(f.getUUID()) || f.isSleeping() || !level.isBrightOutside() && f.getRandom().nextInt(3) != 0) {
         return;
      }

      Long rest = RESTS.get(f.getUUID());
      if (rest != null && now < rest) {
         return;
      }

      ServerPlayer listener = (ServerPlayer)level.getNearestPlayer(f, HEARD);
      if (listener == null || f.getRandom().nextInt(5) != 0) {
         return;
      }

      begin(f, now, listener);
   }

   /** The musician takes up a tune at once, for {@code listener}. */
   static void begin(WildFolk f, long now, ServerPlayer listener) {
      var rnd = f.getRandom();
      int n = 6 + rnd.nextInt(5);
      int[] notes = new int[n];
      int[] gaps = new int[n];
      int at = rnd.nextInt(SCALE.length);
      for (int i = 0; i < n; i++) {
         at = Math.max(0, Math.min(SCALE.length - 1, at + rnd.nextInt(5) - 2));
         notes[i] = SCALE[at] + 6;
         gaps[i] = i % 4 == 3 ? 9 : 5 + rnd.nextInt(3) * 2;
      }

      notes[n - 1] = SCALE[0] + 6;
      gaps[n - 1] = 20;
      ACTIVE.put(f.getUUID(), new Playing(new Tune(INSTRUMENTS.get(rnd.nextInt(INSTRUMENTS.size())), notes, gaps), now));
      f.getLookControl().setLookAt(listener);
   }

   /** How far a musician reaches, to learn the tune of a place about it. */
   static final double TEACH = 24.0;

   /**
    * A musician is asked to set the music of the place it is by: each time, the next tune (what its kind gets, each of the
    * six, none at all). It plays it to whoever asked, and says which it will play there now.
    */
   public static void teach(ServerPlayer p, Villager v) {
      if (!musician(v) || !(v instanceof WildFolk f)) {
         return;
      }

      ServerLevel level = (ServerLevel)v.level();
      var near = Landmarks.near(level, v.blockPosition(), TEACH);
      if (near.isEmpty()) {
         Pastime.say(v, "I'd have to be by one of your landmarks to learn its tune.", "Show me a place first, and I'll learn its music.");
         return;
      }

      Landmarks.Landmark mark = near.getFirst().withMusic(Music.nextTaught(near.getFirst().music()));
      Landmarks.put(level, mark);
      Music.Theme theme = Music.themeFor(mark);
      String what = mark.music().isEmpty() ? "the usual tune for " + mark.kind().a : theme == null ? "no music" : "the " + theme.name + " tune";
      Pastime.say(v, "Right. " + mark.name() + " gets " + what + ".", "I'll play " + what + " at " + mark.name() + ".");
      p.sendOverlayMessage(Component.translatable("gui.wildminds.folk.music.taught", mark.name(), what));
      long now = level.getGameTime();
      Music.preview(p, mark, now);
      if (!ACTIVE.containsKey(f.getUUID())) {
         begin(f, now + 10L, p);
      }
   }

   private static void note(ServerLevel level, Villager v, Holder<SoundEvent> by, int semitones) {
      v.getNavigation().stop();
      float pitch = (float)Math.pow(2.0, (semitones - 12) / 12.0);
      level.playSound(null, v.getX(), v.getY() + 1.4, v.getZ(), by.value(), SoundSource.RECORDS, 1.6F, Math.min(2.0F, pitch));
      level.sendParticles(ParticleTypes.NOTE, v.getX(), v.getY() + v.getBbHeight() + 0.5, v.getZ(), 0, semitones / 24.0, 0.0, 0.0, 1.0);
      if (level.getGameTime() % LOOK == 0) {
         ServerPlayer p = (ServerPlayer)level.getNearestPlayer(v, HEARD);
         if (p != null) {
            v.getLookControl().setLookAt(p);
         }
      }
   }
}
