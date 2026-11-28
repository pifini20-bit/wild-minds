package pifini20bit.dominanceambitionbookofdragons.entity.component;

import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.IFaunaComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryProvider;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryEntry;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;

public class RegistryComponent implements IFaunaComponent {
   private static final int REGISTRY_UPDATE_INTERVAL = 200;
   private static final int PLACE_INTERVAL = 20;
   protected DragonBase dragon;

   public void onAttach(FaunaBase host) {
      this.dragon = (DragonBase)host;
   }

   public void serverTick() {
      if (!this.dragon.level().isClientSide()) {
         if (this.dragon.isTame() && (this.dragon.tickCount + this.dragon.getId()) % 200 == 0) {
            this.updateRegistryPosition();
         } else if ((this.dragon.tickCount + this.dragon.getId()) % 20 == 0) {
            this.dragon.notePlace();
         }
      }
   }

   public void registerInRegistry() {
      if (!this.dragon.level().isClientSide() && this.dragon.isTame() && this.dragon.getOwnerUUID() != null) {
         MinecraftServer server = this.dragon.level().getServer();
         if (server != null) {
            DragonRegistryData registry = DragonRegistryData.get(server);
            DragonRegistryEntry entry = new DragonRegistryEntry(
               this.dragon.getUUID(),
               this.dragon.getOwnerUUID(),
               DragonNames.of(this.dragon),
               this.dragon.getDragonType(),
               this.dragon.blockPosition(),
               this.dragon.level().dimension(),
               this.dragon.getHealth(),
               this.dragon.getMaxHealth(),
               this.dragon.getBond(this.dragon.getOwnerUUID()),
               this.dragon.isSaddled(),
               this.dragon.hasChest()
            );
            entry.setGenetics((CompoundTag)this.dragon.getEntityData().get(FaunaBase.getGenotypeData()));
            entry.setTamedAt(this.dragon.level().getGameTime());
            registry.registerDragon(entry);
            ServerPlayer ownerPlayer = server.getPlayerList().getPlayer(this.dragon.getOwnerUUID());
            if (ownerPlayer != null) {
               DragonDiscoveryProvider.syncTamedDragons(ownerPlayer);
            }
         }
      }
   }

   public void updateRegistryPosition() {
      if (!this.dragon.level().isClientSide() && this.dragon.isTame() && this.dragon.getOwnerUUID() != null) {
         MinecraftServer server = this.dragon.level().getServer();
         if (server != null) {
            DragonRegistryData registry = DragonRegistryData.get(server);
            if (!registry.hasDragon(this.dragon.getUUID())) {
               this.registerInRegistry();
            } else {
               DragonRegistryEntry updatedEntry = new DragonRegistryEntry(
                  this.dragon.getUUID(),
                  this.dragon.getOwnerUUID(),
                  DragonNames.of(this.dragon),
                  this.dragon.getDragonType(),
                  this.dragon.blockPosition(),
                  this.dragon.level().dimension(),
                  this.dragon.getHealth(),
                  this.dragon.getMaxHealth(),
                  this.dragon.getBond(this.dragon.getOwnerUUID()),
                  this.dragon.isSaddled(),
                  this.dragon.hasChest()
               );
               updatedEntry.setGenetics((CompoundTag)this.dragon.getEntityData().get(FaunaBase.getGenotypeData()));
               registry.updateDragon(this.dragon.getUUID(), updatedEntry);
            }
         }
      }
   }

   public void removeFromRegistry() {
      if (!this.dragon.level().isClientSide()) {
         MinecraftServer server = this.dragon.level().getServer();
         if (server != null) {
            DragonRegistryData registry = DragonRegistryData.get(server);
            registry.removeDragon(this.dragon.getUUID());
            if (this.dragon.isTame() && this.dragon.getOwnerUUID() != null) {
               ServerPlayer ownerPlayer = server.getPlayerList().getPlayer(this.dragon.getOwnerUUID());
               if (ownerPlayer != null) {
                  DragonDiscoveryProvider.syncTamedDragons(ownerPlayer);
               }
            }
         }
      }
   }

   public void removeFromRegistry(UUID formerOwner) {
      if (!this.dragon.level().isClientSide()) {
         MinecraftServer server = this.dragon.level().getServer();
         if (server != null) {
            DragonRegistryData.get(server).removeDragon(this.dragon.getUUID());
            syncTo(server, formerOwner);
         }
      }
   }

   public void handedOver(UUID formerOwner) {
      if (!this.dragon.level().isClientSide()) {
         MinecraftServer server = this.dragon.level().getServer();
         if (server != null) {
            this.updateRegistryPosition();
            syncTo(server, formerOwner);
            syncTo(server, this.dragon.getOwnerUUID());
         }
      }
   }

   private static void syncTo(MinecraftServer server, @Nullable UUID player) {
      if (player != null) {
         ServerPlayer online = server.getPlayerList().getPlayer(player);
         if (online != null) {
            DragonDiscoveryProvider.syncTamedDragons(online);
         }
      }
   }

   public void save(CompoundTag tag) {
   }

   public void load(CompoundTag tag) {
   }
}
