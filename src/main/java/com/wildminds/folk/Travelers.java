package com.wildminds.folk;

import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Names;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Wild Folk come into the world as travellers: now and then one comes walking up to a player from somewhere out of
 * sight, a trade of its own on its back (or none), says hello, and stays a few days. Make friends with it (talk to it,
 * give it what it likes, trade with it) and let it find a free bed, and it settles: it takes up its trade at a
 * workstation near (or another), and lives there from then on, one of the place's own people. Left a stranger, or with
 * nowhere to sleep, it says goodbye when its days are up and walks on.
 */
public final class Travelers {
   /** Each how many ticks travellers are thought about. */
   static final int EVERY = 100;
   /** The trades travellers may have (and the jobless): the game's, Wild Minds' own, the champion. */
   static final List<String> TRADES = List.of("minecraft:none", "minecraft:none", "minecraft:armorer", "minecraft:butcher", "minecraft:cartographer",
      "minecraft:cleric", "minecraft:farmer", "minecraft:fisherman", "minecraft:fletcher", "minecraft:leatherworker", "minecraft:librarian",
      "minecraft:mason", "minecraft:shepherd", "minecraft:toolsmith", "minecraft:weaponsmith", "wildminds:baker", "wildminds:carpenter",
      "wildminds:beekeeper", "wildminds:miner", "wildminds:lumberjack", "wildminds:champion", "wildminds:champion", "wildminds:musician", "wildminds:musician");

   private Travelers() {
   }

   public static boolean on() {
      return Config.get.folk.travellers;
   }

   public static boolean travelling(Villager v) {
      return v instanceof WildFolk f && f.travelling();
   }

   public static void tick(MinecraftServer server) {
      if (server.getTickCount() % EVERY != 0) {
         return;
      }

      for (ServerLevel level : server.getAllLevels()) {
         for (WildFolk f : level.getEntities(Folk.WILD_FOLK, WildFolk::travelling)) {
            visit(level, f);
         }

         if (!on() || level.dimension() != Level.OVERWORLD) {
            continue;
         }

         for (ServerPlayer p : level.players()) {
            maybeCome(level, p);
         }
      }
   }

   /** Perhaps a traveller comes by {@code p}: by day, in fair weather, if not too many are about already. */
   static void maybeCome(ServerLevel level, ServerPlayer p) {
      if (p.isSpectator() || p.isCreative() && !p.entityTags().contains("wildminds_travellers") || !level.isBrightOutside() || level.isThundering()) {
         return;
      }

      double chance = EVERY / (Math.max(0.5, Config.get.folk.travellerMinutes) * 1200.0);
      if (level.getRandom().nextDouble() > chance) {
         return;
      }

      int near = level.getEntities(Folk.WILD_FOLK, f -> f.travelling() && f.distanceTo(p) < 96.0).size();
      if (near >= Config.get.folk.travellersNear) {
         return;
      }

      come(level, p);
   }

   /** A traveller comes walking up to {@code p}, from out of sight. Returns it, or null if there was nowhere it could come from. */
   public static @Nullable WildFolk come(ServerLevel level, ServerPlayer p) {
      BlockPos from = null;
      for (int i = 0; i < 16 && from == null; i++) {
         double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
         double r = 28.0 + level.getRandom().nextDouble() * 12.0;
         int x = (int)Math.floor(p.getX() + Math.cos(angle) * r);
         int z = (int)Math.floor(p.getZ() + Math.sin(angle) * r);
         if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
            continue;
         }

         BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
         if (level.getBlockState(top.below()).isFaceSturdy(level, top.below(), net.minecraft.core.Direction.UP) && level.getFluidState(top).isEmpty()
            && level.getBlockState(top).isAir() && level.getBlockState(top.above()).isAir() && Math.abs(top.getY() - p.getBlockY()) < 16) {
            from = top;
         }
      }

      if (from == null) {
         return null;
      }

      WildFolk f = Folk.WILD_FOLK.create(level, EntitySpawnReason.EVENT);
      if (f == null) {
         return null;
      }

      f.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
      f.finalizeSpawn(level, level.getCurrentDifficultyAt(from), EntitySpawnReason.EVENT, null);
      f.setVillagerData(f.getVillagerData().withType(level.registryAccess(), WildFolk.landOf(level, from)));
      Holder<VillagerProfession> trade = trade(level, TRADES.get(level.getRandom().nextInt(TRADES.size())));
      if (trade != null) {
         f.setVillagerData(f.getVillagerData().withProfession(trade));
         // (a trade it has followed a while: it keeps it, with no workstation yet)
         if (!trade.is(net.minecraft.world.entity.npc.villager.VillagerProfession.NONE)) {
            f.setVillagerXp(1);
         }
      }

      f.leaves = level.getGameTime() + Math.max(1, Config.get.folk.stayDays) * 24000L;
      level.addFreshEntity(f);
      f.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(p.blockPosition(), 0.5F, 4));
      return f;
   }

   static @Nullable Holder<VillagerProfession> trade(ServerLevel level, String id) {
      var key = ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.parse(id));
      return BuiltInRegistries.VILLAGER_PROFESSION.get(key).orElse(null);
   }

   /** A traveller's day: it says hello to whoever it came to; it settles, if made welcome; or, its days up, it moves on. */
   static void visit(ServerLevel level, WildFolk f) {
      long now = level.getGameTime();
      ServerPlayer near = (ServerPlayer)level.getNearestPlayer(f, 12.0);
      if (!f.greeted && near != null && f.hasLineOfSight(near)) {
         f.greeted = true;
         f.playSound(Voices.HELLO, 1.0F, f.getVoicePitch());
         String trade = FolkMenu.trade(f);
         String what = trade.equals("none") ? "a traveller" : "a travelling " + f.getVillagerData().profession().value().name().getString().toLowerCase();
         say(f, Personality.of(f) == Personality.ENERGETIC ? "Hi hi! I'm " + Names.of(f) + ", " + what + "! Can I stay a bit? Please?"
            : Personality.of(f) == Personality.ELEGANT ? "Good day. " + Names.of(f) + ", " + what + ". I might grace this place with a short stay."
            : Personality.of(f) == Personality.TOUGH ? Names.of(f) + ". " + what.substring(0, 1).toUpperCase() + what.substring(1) + ". Passing through."
            : "Hello! I'm " + Names.of(f) + ", " + what + ". Mind if I rest here a few days?");
         f.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new net.minecraft.world.entity.ai.behavior.EntityTracker(near, true));
      }

      // made welcome: a friend, and a bed of its own
      ServerPlayer friend = null;
      for (ServerPlayer p : level.players()) {
         if (p.distanceTo(f) < 32.0 && FolkMenu.halfHearts(f, p) >= Config.get.folk.heartsToSettle * 2) {
            friend = p;
            break;
         }
      }

      if (friend != null && f.leaves - now > 0L) {
         if (f.getBrain().getMemory(MemoryModuleType.HOME).isPresent()) {
            settle(level, f, friend);
            return;
         }

         if (now % 6000L < EVERY) {
            say(f, "I'd love to stay... if only there were a bed for me here.");
         }
      }

      if (now >= f.leaves) {
         ServerPlayer seen = (ServerPlayer)level.getNearestPlayer(f, 32.0);
         if (seen == null) {
            f.discard();
            return;
         }

         if (!f.saidGoodbye) {
            f.saidGoodbye = true;
            say(f, "Well, it's time I moved on. Goodbye, and thank you!");
         }

         // walking away
         Vec3 away = f.position().subtract(seen.position()).normalize().scale(24.0).add(f.position());
         f.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(BlockPos.containing(away), 0.55F, 2));
      }
   }

   /** {@code f} stays for good. */
   public static void settle(ServerLevel level, WildFolk f, @Nullable ServerPlayer friend) {
      f.leaves = 0L;
      f.saidGoodbye = false;
      say(f, Personality.of(f) == Personality.TOUGH ? "Fine. I'm staying. Don't make a fuss." : "I think I'll stay! This place feels like home.");
      level.sendParticles(ParticleTypes.HEART, f.getX(), f.getY() + 2.0, f.getZ(), 8, 0.5, 0.4, 0.5, 0.0);
      for (ServerPlayer p : level.players()) {
         if (p.distanceTo(f) < 48.0) {
            p.sendSystemMessage(Component.translatable("chat.wildminds.folk.settled", Names.of(f)));
         }
      }
   }

   /** What its menu's notes say of its stay. */
   static String note(ServerLevel level, Villager v) {
      if (!(v instanceof WildFolk f)) {
         return "";
      }

      long days = Math.max(0L, (f.leaves - level.getGameTime() + 23999L) / 24000L);
      return "Just passing through: moves on in " + days + (days == 1 ? " day" : " days") + ". Become friends (" + Config.get.folk.heartsToSettle
         + " hearts) and let it find a free bed, and it will stay.";
   }

   /** What the language model is told of it, while it travels. */
   public static String persona(Villager v) {
      return travelling(v) ? "You are a traveller, only passing through this place; you might settle here, if someone befriends you and you find a free bed.\n" : "";
   }

   static void say(Villager v, String line) {
      Speech.force(v, Net.SPEECH, Component.literal(line), 80 + line.length() * 2, 0);
   }
}
