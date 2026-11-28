package pifini20bit.dominanceambitionbookofdragons.network.message;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.body.data.CrippledFeature;
import com.wildminds.liveengine.body.stats.FaunaStatSheet;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.IncapacitationComponent;
import com.wildminds.liveengine.fauna.api.Relation;
import com.wildminds.liveengine.fauna.core.FaunaMind;
import com.wildminds.liveengine.fauna.know.MemorySheet;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.SocialBook;
import com.wildminds.liveengine.fauna.know.SocialBook.Opinion;
import com.wildminds.liveengine.platform.net.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryEntry;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;

public class RequestDragonPageMessage {
   public static final int TEMPER_LEVEL = 3;
   private final UUID dragon;

   public RequestDragonPageMessage(UUID dragon) {
      this.dragon = dragon;
   }

   public static void encode(RequestDragonPageMessage message, FriendlyByteBuf buffer) {
      buffer.writeUUID(message.dragon);
   }

   public static RequestDragonPageMessage decode(FriendlyByteBuf buffer) {
      return new RequestDragonPageMessage(buffer.readUUID());
   }

   public static void handle(RequestDragonPageMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         ServerPlayer player = context.sender();
         if (player != null) {
            DragonPageMessage.Page page = page(player, message.dragon);
            if (page != null) {
               ControlNetwork.sendToPlayer(new DragonPageMessage(page), player);
            }
         }
      });
   }

   private static DragonPageMessage.Page page(ServerPlayer player, UUID uuid) {
      MinecraftServer server = player.getServer();
      if (server == null) {
         return null;
      } else {
         DragonRegistryData registry = DragonRegistryData.get(server);
         DragonRegistryEntry entry = registry.getDragon(uuid);
         DragonBase dragon = find(server, uuid);
         if (dragon != null && player.getUUID().equals(dragon.getOwnerUUID())) {
            DragonPageMessage.Page page = live(dragon, registry, player.getUUID(), keptNames(entry));
            registry.keepPage(uuid, DragonPageMessage.bytes(page), dragon.level().getGameTime());
            return page;
         } else if (entry != null && player.getUUID().equals(entry.getOwnerUUID())) {
            DragonPageMessage.Page kept = DragonPageMessage.read(entry.getPage());
            return kept != null
               ? new DragonPageMessage.Page(
                  kept.uuid(),
                  kept.name(),
                  kept.type(),
                  kept.genetics(),
                  false,
                  kept.health(),
                  kept.maxHealth(),
                  kept.bond(),
                  kept.food(),
                  kept.stamina(),
                  kept.sleepDebt(),
                  kept.stats(),
                  kept.temper(),
                  kept.met(),
                  kept.kin(),
                  kept.injury(),
                  lastSeen(entry, registry),
                  MemorySheet.awayTicks()
               )
               : new DragonPageMessage.Page(
                  uuid,
                  entry.getCustomName(),
                  entry.getType().name(),
                  entry.getGenetics(),
                  false,
                  entry.getHealth(),
                  entry.getMaxHealth(),
                  entry.getAffection(),
                  -1.0F,
                  -1.0F,
                  -1.0F,
                  new float[0],
                  new float[0],
                  List.of(),
                  List.of(),
                  DragonPageMessage.Injury.NONE,
                  lastSeen(entry, registry),
                  MemorySheet.awayTicks()
               );
         } else {
            return null;
         }
      }
   }

   private static DragonBase find(MinecraftServer server, UUID uuid) {
      for (ServerLevel level : server.getAllLevels()) {
         if (level.getEntity(uuid) instanceof DragonBase dragon) {
            return dragon;
         }
      }

      return null;
   }

   private static Map<UUID, String> keptNames(@Nullable DragonRegistryEntry entry) {
      Map<UUID, String> names = new HashMap<>();
      DragonPageMessage.Page kept = entry == null ? null : DragonPageMessage.read(entry.getPage());
      if (kept == null) {
         return names;
      } else {
         for (DragonPageMessage.Acquaintance a : kept.met()) {
            if (DragonNames.own(a.name())) {
               names.put(a.id(), a.name());
            }
         }

         return names;
      }
   }

   private static DragonPageMessage.Page live(DragonBase d, DragonRegistryData registry, UUID owner, Map<UUID, String> keptNames) {
      FaunaStatSheet sheet = d.getStatSheet();
      float[] stats = new float[]{sheet.con(), sheet.ath(), sheet.agi(), sheet.prw(), sheet.pot(), sheet.vig()};
      FaunaMind mind = d.faunaMind();
      float[] temper = mind != null && d.bondLevel(owner) >= 3 ? mind.temper().readings() : new float[0];
      float sleepDebt = mind == null ? -1.0F : mind.reservoirs().fatigue();
      String name = DragonNames.of(d);
      CompoundTag genetics = (CompoundTag)d.getEntityData().get(FaunaBase.getGenotypeData());
      return new DragonPageMessage.Page(
         d.getUUID(),
         name,
         d.getDragonType().name(),
         genetics == null ? new CompoundTag() : genetics,
         true,
         d.getHealth(),
         d.getMaxHealth(),
         d.getBond(owner),
         d.getNeedsSystem().getFoodLevel(),
         d.getStaminaSystem().getStaminaPercentage(),
         sleepDebt,
         stats,
         temper,
         met(d, mind, keptNames),
         kin(d, mind, registry, owner),
         injury(d),
         new DragonPageMessage.Where(true, d.getX(), d.getY(), d.getZ(), d.level().dimension().location().toString(), false),
         MemorySheet.awayTicks()
      );
   }

   private static DragonPageMessage.Where lastSeen(DragonRegistryEntry entry, DragonRegistryData registry) {
      boolean kept = registry.isStored(entry.getDragonUUID());
      if (entry.getLastKnownPos() != null && entry.getDimension() != null) {
         BlockPos at = entry.getLastKnownPos();
         return new DragonPageMessage.Where(
            !kept, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, entry.getDimension().location().toString(), kept
         );
      } else {
         return new DragonPageMessage.Where(false, 0.0, 0.0, 0.0, "", kept);
      }
   }

   private static DragonPageMessage.Injury injury(DragonBase d) {
      IncapacitationComponent incap = (IncapacitationComponent)d.componentRegistry.get(IncapacitationComponent.class);
      if (incap == null) {
         return DragonPageMessage.Injury.NONE;
      } else {
         List<String> broken = new ArrayList<>();

         for (CrippledFeature feature : incap.crippledFeatures()) {
            broken.add(CrippledFeature.key(feature));
         }

         return new DragonPageMessage.Injury(incap.isIncapacitated(), incap.getDebuffFraction(), broken, incap.ticksToMend());
      }
   }

   private static List<DragonPageMessage.Acquaintance> met(DragonBase d, FaunaMind mind, Map<UUID, String> keptNames) {
      List<DragonPageMessage.Acquaintance> out = new ArrayList<>();
      if (mind == null) {
         return out;
      } else {
         SocialBook social = mind.knowledge().social();
         List<UUID> ids = new ArrayList<>();

         for (Representation rep : mind.knowledge().all()) {
            if (rep.id() != null) {
               ids.add(rep.id());
            }
         }

         for (UUID id : social.acquaintances()) {
            if (!ids.contains(id)) {
               ids.add(id);
            }
         }

         ids.sort((a, b) -> Long.compare(lastSeen(mind, b), lastSeen(mind, a)));

         for (UUID idx : ids) {
            if (out.size() >= 256) {
               break;
            }

            Representation repx = mind.knowledge().of(idx);
            String kind = repx != null ? repx.typeKey() : social.kindOf(idx);
            out.add(acquaintance(mind, idx, nameOf(d, idx, kind, keptNames), kind));
         }

         return out;
      }
   }

   private static long lastSeen(FaunaMind mind, UUID id) {
      Representation rep = mind.knowledge().of(id);
      return rep != null ? rep.lastSeenTick() : mind.knowledge().social().lastSeen(id);
   }

   private static DragonPageMessage.Acquaintance acquaintance(FaunaMind mind, UUID id, String name, @Nullable String kind) {
      Relation relation = mind == null ? null : mind.knowledge().answer(id);
      Opinion opinion = mind == null ? Opinion.NONE : mind.knowledge().social().remembered(id);
      long last = mind == null ? Long.MIN_VALUE : lastSeen(mind, id);
      int seconds = last == Long.MIN_VALUE ? -1 : (int)Math.max(0L, (mind.age() - last) / 20L);
      Representation rep = mind == null ? null : mind.knowledge().of(id);
      float fearNow = rep == null ? Float.NaN : mind.knowledge().liveFear(rep);
      float angerNow = rep == null ? Float.NaN : mind.knowledge().liveAnger(rep);
      return new DragonPageMessage.Acquaintance(
         id,
         name,
         relation == null ? "" : relation.type().name().toLowerCase(Locale.ROOT),
         relation == null ? 0.0F : relation.intensity(),
         opinion.like(),
         opinion.fear(),
         opinion.anger(),
         opinion.familiarity(),
         fearNow,
         angerNow,
         seconds,
         tier(mind, id, rep),
         kind == null ? "" : kind
      );
   }

   private static int tier(@Nullable FaunaMind mind, UUID id, @Nullable Representation rep) {
      if (mind == null) {
         return 3;
      } else if (rep != null) {
         return 0;
      } else {
         SocialBook social = mind.knowledge().social();
         if (social.knows(id)) {
            return 1;
         } else {
            return social.stored(id) ? 2 : 3;
         }
      }
   }

   private static List<DragonPageMessage.Acquaintance> kin(DragonBase d, FaunaMind mind, DragonRegistryData registry, UUID owner) {
      List<DragonPageMessage.Acquaintance> out = new ArrayList<>();

      for (DragonRegistryEntry other : registry.getDragonsByOwner(owner)) {
         if (!other.getDragonUUID().equals(d.getUUID())) {
            String kind = BuiltInRegistries.ENTITY_TYPE.getKey(other.getType().getEntityType()).toString();
            out.add(acquaintance(mind, other.getDragonUUID(), other.getCustomName(), kind));
         }
      }

      return out;
   }

   private static String nameOf(DragonBase d, UUID id, String typeKey, Map<UUID, String> keptNames) {
      MinecraftServer server = d.getServer();
      if (server != null) {
         ServerPlayer player = server.getPlayerList().getPlayer(id);
         if (player != null) {
            return player.getName().getString();
         }

         for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
               return DragonNames.of(entity);
            }
         }

         GameProfileCache profiles = server.getProfileCache();
         GameProfile profile = profiles == null ? null : (GameProfile)profiles.get(id).orElse(null);
         if (profile != null) {
            return profile.getName();
         }
      }

      String kept = keptNames.get(id);
      if (kept != null) {
         return kept;
      } else {
         ResourceLocation key = typeKey == null ? null : ResourceLocation.tryParse(typeKey);
         if (key != null && BuiltInRegistries.ENTITY_TYPE.containsKey(key)) {
            return DragonNames.of((EntityType<?>)BuiltInRegistries.ENTITY_TYPE.get(key));
         } else {
            return typeKey == null ? "?" : typeKey;
         }
      }
   }
}
