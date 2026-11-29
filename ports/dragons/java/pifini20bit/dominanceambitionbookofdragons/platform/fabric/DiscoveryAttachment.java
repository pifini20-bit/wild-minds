package pifini20bit.dominanceambitionbookofdragons.platform.fabric;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;

/** Each player's dragon discoveries (Forge: a capability), on Fabric's data attachments: saved, and kept through death. */
public final class DiscoveryAttachment {
   private static final Codec<DragonDiscoveryData> CODEC = CompoundTag.CODEC.xmap(tag -> {
      DragonDiscoveryData data = new DragonDiscoveryData();
      data.loadFromNBT(tag);
      return data;
   }, data -> {
      CompoundTag tag = new CompoundTag();
      data.saveToNBT(tag);
      return tag;
   });
   public static final AttachmentType<DragonDiscoveryData> DISCOVERY = AttachmentRegistry.create(
      Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "dragon_discovery"),
      builder -> builder.initializer(DragonDiscoveryData::new).persistent(CODEC).copyOnDeath());

   private DiscoveryAttachment() {
   }

   public static Optional<DragonDiscoveryData> find(Player player) {
      return Optional.of(player.getAttachedOrCreate(DISCOVERY));
   }
}
