package pifini20bit.dominanceambitionbookofdragons.platform.forge;

import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import com.wildminds.port.forge.common.capabilities.Capability;
import com.wildminds.port.forge.common.capabilities.CapabilityManager;
import com.wildminds.port.forge.common.capabilities.CapabilityToken;
import com.wildminds.port.forge.common.capabilities.ICapabilityProvider;
import com.wildminds.port.forge.common.util.INBTSerializable;
import com.wildminds.port.forge.common.util.LazyOptional;
import com.wildminds.port.forge.event.AttachCapabilitiesEvent;
import com.wildminds.port.forge.event.entity.player.PlayerEvent.Clone;
import com.wildminds.port.forge.eventbus.api.SubscribeEvent;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber.Bus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;

@EventBusSubscriber(
   modid = "dominanceambitionbookofdragons",
   bus = Bus.FORGE
)
public class DragonDiscoveryCapability {
   public static final Capability<DragonDiscoveryData> DRAGON_DISCOVERY = CapabilityManager.get(new CapabilityToken<DragonDiscoveryData>() {});
   private static final Identifier CAPABILITY_ID = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "dragon_discovery");

   public static Optional<DragonDiscoveryData> find(Player player) {
      return player.getCapability(DRAGON_DISCOVERY).resolve();
   }

   @SubscribeEvent
   public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
      if (event.getObject() instanceof Player) {
         DragonDiscoveryCapability.Provider provider = new DragonDiscoveryCapability.Provider();
         event.addCapability(CAPABILITY_ID, provider);
      }
   }

   @SubscribeEvent
   public static void onPlayerClone(Clone event) {
      event.getOriginal().reviveCaps();
      event.getOriginal()
         .getCapability(DRAGON_DISCOVERY)
         .ifPresent(oldData -> event.getEntity().getCapability(DRAGON_DISCOVERY).ifPresent(newData -> newData.copyFrom(oldData)));
      event.getOriginal().invalidateCaps();
   }

   public static class Provider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
      private final DragonDiscoveryData data = new DragonDiscoveryData();
      private final LazyOptional<DragonDiscoveryData> optional = LazyOptional.of(() -> this.data);

      @NotNull
      public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
         return cap == DragonDiscoveryCapability.DRAGON_DISCOVERY ? this.optional.cast() : LazyOptional.empty();
      }

      public CompoundTag serializeNBT() {
         CompoundTag tag = new CompoundTag();
         this.data.saveToNBT(tag);
         return tag;
      }

      public void deserializeNBT(CompoundTag nbt) {
         this.data.loadFromNBT(nbt);
      }

      public void invalidate() {
         this.optional.invalidate();
      }
   }
}
