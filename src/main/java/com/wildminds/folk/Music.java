package com.wildminds.folk;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Place music: walk up to a landmark and a tune for that kind of place plays from it, fading as you walk away, and
 * stopping once you are well off (tools/music.py; "music" in the player's sound settings turns it down). Each tune is a
 * loop that is begun again while you stay.
 */
public final class Music {
   /** a track's length in ticks; the same as tools/music.py's SECONDS */
   static final int TRACK_TICKS = 24 * 20;
   private static final double NEAR = 20.0;
   private static final double FAR = 30.0;
   private static final float LOUD = 2.2F;

   enum Theme {
      COZY("cozy"), CALM("calm"), BREEZY("breezy"), BOLD("bold"), HOME("home"), MARKET("market");

      final Identifier id;
      final SoundEvent sound;

      Theme(String name) {
         this.id = Identifier.fromNamespaceAndPath("wildminds", "music." + name);
         this.sound = Registry.register(BuiltInRegistries.SOUND_EVENT, this.id, SoundEvent.createVariableRangeEvent(this.id));
      }
   }

   private record Playing(BlockPos at, Theme theme, long since) {
   }

   private static final Map<UUID, Playing> PLAYING = new HashMap<>();

   private Music() {
   }

   public static void init() {
      Theme.values();
   }

   static Theme themeOf(Landmarks.Kind kind) {
      return switch (kind) {
         case CAFE, TAVERN, BAKERY, HOTEL -> Theme.COZY;
         case LIBRARY, GALLERY, MONUMENT, HOSPITAL -> Theme.CALM;
         case PARK, GARDEN, BEACH, VIEWPOINT -> Theme.BREEZY;
         case ARMORY, WORKSHOP, JUNKYARD, MOB_GRINDER -> Theme.BOLD;
         case MARKET, FARM, BARN, BUTCHER -> Theme.MARKET;
         case HOME -> Theme.HOME;
      };
   }

   public static void tick(MinecraftServer server) {
      if (server.getTickCount() % 20 != 0 || !com.wildminds.Config.get.folk.placeMusic) {
         return;
      }

      long now = server.overworld().getGameTime();
      for (ServerLevel level : server.getAllLevels()) {
         for (ServerPlayer p : level.players()) {
            var near = Landmarks.near(level, p.blockPosition(), NEAR);
            Playing now_ = PLAYING.get(p.getUUID());
            if (near.isEmpty()) {
               if (now_ != null && now_.at.distSqr(p.blockPosition()) > FAR * FAR) {
                  stop(p, now_);
               }

               continue;
            }

            Landmarks.Landmark mark = near.getFirst();
            Theme theme = themeOf(mark.kind());
            if (now_ != null && now_.at.equals(mark.pos()) && now_.theme == theme && now - now_.since < TRACK_TICKS) {
               continue;
            }

            if (now_ != null && (!now_.at.equals(mark.pos()) || now_.theme != theme)) {
               stop(p, now_);
            }

            play(p, mark.pos(), theme, now);
         }
      }
   }

   private static void play(ServerPlayer p, BlockPos at, Theme theme, long now) {
      p.connection.send(new ClientboundSoundPacket(Holder.direct(theme.sound), SoundSource.MUSIC, at.getX() + 0.5, at.getY() + 0.5,
         at.getZ() + 0.5, LOUD, 1.0F, p.getRandom().nextLong()));
      PLAYING.put(p.getUUID(), new Playing(at, theme, now));
   }

   private static void stop(ServerPlayer p, Playing was) {
      p.connection.send(new ClientboundStopSoundPacket(was.theme.id, SoundSource.MUSIC));
      PLAYING.remove(p.getUUID());
   }

   public static void left(ServerPlayer p) {
      PLAYING.remove(p.getUUID());
   }
}
