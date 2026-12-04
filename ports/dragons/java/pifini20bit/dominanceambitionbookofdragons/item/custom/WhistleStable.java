package pifini20bit.dominanceambitionbookofdragons.item.custom;

import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import com.wildminds.liveengine.body.locomotion.ModeChangeCause;
import com.wildminds.liveengine.body.locomotion.transition.LocomotionTransition;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.CommandComponent;
import com.wildminds.liveengine.chassis.component.GripComponent;
import com.wildminds.liveengine.chassis.component.GripComponent.Release;
import com.wildminds.liveengine.chassis.component.command.Modifier;
import com.wildminds.liveengine.chassis.component.command.Stance;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.util.TerrainUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryEntry;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;
import pifini20bit.dominanceambitionbookofdragons.network.Strip;

public final class WhistleStable {
   public static final int FAR_LEVEL = 2;
   private static final Map<UUID, WhistleStable.Reach> REACHING = new ConcurrentHashMap<>();
   private static final long REACH_TICKS = 200L;
   private static final double ARRIVAL_HEIGHT = 20.0;

   private WhistleStable() {
   }

   public static void init() {
      CommonEvents.SERVER_TICK_END.register(WhistleStable::tick);
   }

   public static WhistleStable.Call call(ServerPlayer player, ServerLevel level, UUID id) {
      DragonRegistryData registry = DragonRegistryData.get(level.getServer());
      DragonBase live = find(level.getServer(), id);
      if (live != null) {
         registry.take(id);
         return callLoaded(live, player, level);
      } else if (!registry.isStored(id)) {
         return reach(player, level, registry.getDragon(id), id);
      } else {
         DragonBase out = release(player, level, id);
         return new WhistleStable.Call(out == null ? WhistleStable.Outcome.FAILED : WhistleStable.Outcome.CALLED, out);
      }
   }

   private static WhistleStable.Call reach(ServerPlayer player, ServerLevel level, @Nullable DragonRegistryEntry entry, UUID id) {
      if (entry != null && entry.getLastKnownPos() != null) {
         if (!level.dimension().equals(entry.getDimension())) {
            return new WhistleStable.Call(WhistleStable.Outcome.OTHER_WORLD, null);
         } else {
            if (!REACHING.containsKey(id)) {
               BlockPos at = entry.getLastKnownPos();
               level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(at), 2);
               REACHING.put(id, new WhistleStable.Reach(player.getUUID(), level.dimension(), entry.getCustomName(), level.getGameTime() + 200L));
            }

            return new WhistleStable.Call(WhistleStable.Outcome.REACHING, null);
         }
      } else {
         return new WhistleStable.Call(WhistleStable.Outcome.NOT_FOUND, null);
      }
   }

   private static void tick(MinecraftServer server) {
      if (!REACHING.isEmpty()) {
         for (Entry<UUID, WhistleStable.Reach> waiting : REACHING.entrySet()) {
            UUID id = waiting.getKey();
            WhistleStable.Reach reach = waiting.getValue();
            ServerLevel level = server.getLevel(reach.level());
            ServerPlayer player = server.getPlayerList().getPlayer(reach.player());
            if (level != null && player != null) {
               if (level.getEntity(id) instanceof DragonBase dragon) {
                  REACHING.remove(id);
                  DragonRegistryData.get(server).take(id);
                  WhistleStable.Call call = player.level() == level
                     ? callLoaded(dragon, player, level)
                     : new WhistleStable.Call(WhistleStable.Outcome.OTHER_WORLD, dragon);
                  tell(player, call, reach.name());
               } else if (level.getGameTime() > reach.until()) {
                  REACHING.remove(id);
                  tell(player, new WhistleStable.Call(WhistleStable.Outcome.LOST_TRAIL, null), reach.name());
               }
            } else {
               REACHING.remove(id);
            }
         }
      }
   }

   private static WhistleStable.Call callLoaded(DragonBase dragon, ServerPlayer player, ServerLevel level) {
      if (dragon.level() != level) {
         return new WhistleStable.Call(WhistleStable.Outcome.OTHER_WORLD, dragon);
      } else if (dragon.isVehicle() || dragon.isPassenger()) {
         return new WhistleStable.Call(WhistleStable.Outcome.CARRYING, dragon);
      } else if (dragon.getSyncedIsIncapacitated()) {
         return new WhistleStable.Call(WhistleStable.Outcome.DOWN, dragon);
      } else {
         double follow = reach(dragon, player);
         if (dragon.distanceToSqr(player) > follow * follow) {
            return relocate(dragon, player, level);
         } else {
            ((CommandComponent)dragon.componentRegistry.get(CommandComponent.class)).setCommandForced(Stance.FOLLOW, Modifier.TRAIL);
            return new WhistleStable.Call(WhistleStable.Outcome.CALLED, dragon);
         }
      }
   }

   private static WhistleStable.Call relocate(DragonBase dragon, ServerPlayer player, ServerLevel level) {
      GripComponent grip = dragon.grip();
      if (grip != null) {
         grip.release(Release.DROP);
      }

      net.minecraft.world.level.storage.TagValueOutput saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
         net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
      CompoundTag body = null;
      if (dragon.getOwnerUUID() != null && dragon.save(saved) && (body = saved.buildResult()) != null) {
         DragonRegistryData.get(level.getServer()).store(new DragonRegistryData.Stored(dragon.getUUID(), dragon.getOwnerUUID(), DragonNames.of(dragon), body));
         dragon.remove(RemovalReason.CHANGED_DIMENSION);
         DragonBase out = release(player, level, dragon.getUUID());
         return new WhistleStable.Call(out == null ? WhistleStable.Outcome.FAILED : WhistleStable.Outcome.CALLED, out);
      } else {
         return new WhistleStable.Call(WhistleStable.Outcome.FAILED, dragon);
      }
   }

   @Nullable
   private static DragonBase release(ServerPlayer player, ServerLevel level, UUID id) {
      DragonRegistryData registry = DragonRegistryData.get(level.getServer());
      DragonRegistryData.Stored kept = registry.take(id);
      if (kept == null) {
         return null;
      } else if (EntityType.loadEntityRecursive(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), kept.body()), level, net.minecraft.world.entity.EntitySpawnReason.LOAD, entity -> entity) instanceof DragonBase dragon) {
         Vec3 at = behind(dragon, player, level);
         dragon.snapTo(at.x(), at.y, at.z(), player.getYRot(), 0.0F);
         dragon.setDeltaMovement(Vec3.ZERO);
         if (!level.tryAddFreshEntityWithPassengers(dragon)) {
            registry.store(kept);
            return null;
         } else {
            if (dragon.canFly()) {
               dragon.getLocomotionOrchestrator().requestTransition(LocomotionTransition.TAKEOFF, ModeChangeCause.WHISTLE);
            }

            ((CommandComponent)dragon.componentRegistry.get(CommandComponent.class)).setCommandForced(Stance.FOLLOW, Modifier.TRAIL);
            return dragon;
         }
      } else {
         registry.store(kept);
         return null;
      }
   }

   private static Vec3 behind(DragonBase dragon, ServerPlayer player, ServerLevel level) {
      double follow = reach(dragon, player);
      double back = Math.max(follow - 2.0, 10.0);
      Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
      if (look.lengthSqr() < 1.0E-4) {
         look = new Vec3(0.0, 0.0, 1.0);
      }

      look = look.normalize();
      Vec3 target = new Vec3(player.getX() - look.x * back, player.getY(), player.getZ() - look.z * back);
      Vec3 ground = TerrainUtils.snapAndClear(level, target, dragon, 1.0);
      return dragon.canFly() ? new Vec3(ground.x, ground.y + 20.0, ground.z) : ground;
   }

   public static void tell(ServerPlayer player, WhistleStable.Call call, @Nullable String name) {
      String line = switch (call.outcome()) {
         case CALLED -> "summoning";
         case REACHING -> "reaching";
         case NOT_FOUND -> "out_of_reach";
         case LOST_TRAIL -> "lost_trail";
         case OTHER_WORLD -> "other_world";
         case CARRYING -> "carrying";
         case DOWN -> "down";
         case FAILED -> "dragon_not_found";
      };
      Component who = call.dragon() != null ? call.dragon().getName() : DragonNames.shown(name);
      boolean good = call.outcome() == WhistleStable.Outcome.CALLED || call.outcome() == WhistleStable.Outcome.REACHING;
      Strip.say(
         player,
         Component.translatable("item.dominanceambitionbookofdragons.dragon_whistle." + line, new Object[]{who})
            .withStyle(good ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
      );
   }

   @Nullable
   static DragonBase find(MinecraftServer server, UUID id) {
      for (ServerLevel level : server.getAllLevels()) {
         if (level.getEntity(id) instanceof DragonBase dragon) {
            return dragon;
         }
      }

      return null;
   }

   private static double reach(FaunaBase dragon, Player player) {
      return dragon.getAttributeValue(Attributes.FOLLOW_RANGE) * (dragon.bondLevel(player.getUUID()) >= 2 ? 2.0 : 1.0);
   }

   public record Call(WhistleStable.Outcome outcome, @Nullable DragonBase dragon) {
   }

   public static enum Outcome {
      CALLED,
      REACHING,
      NOT_FOUND,
      LOST_TRAIL,
      OTHER_WORLD,
      CARRYING,
      DOWN,
      FAILED;
   }

   private record Reach(UUID player, ResourceKey<Level> level, String name, long until) {
   }
}
