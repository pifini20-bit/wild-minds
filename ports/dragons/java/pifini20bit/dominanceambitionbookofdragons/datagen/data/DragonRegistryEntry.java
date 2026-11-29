package pifini20bit.dominanceambitionbookofdragons.datagen.data;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class DragonRegistryEntry {
   private UUID dragonUUID;
   private UUID ownerUUID;
   private String customName;
   private DragonType type;
   private BlockPos lastKnownPos;
   private ResourceKey<Level> dimension;
   private long lastUpdateTime;
   private float health;
   private float maxHealth;
   private int affection;
   private boolean hasSaddle;
   private boolean hasChest;
   private CompoundTag genetics = new CompoundTag();
   private byte[] page = new byte[0];
   private long pageAt;
   private long tamedAt;

   public DragonRegistryEntry(
      UUID dragonUUID,
      UUID ownerUUID,
      String customName,
      DragonType type,
      BlockPos lastKnownPos,
      ResourceKey<Level> dimension,
      float health,
      float maxHealth,
      int affection,
      boolean hasSaddle,
      boolean hasChest
   ) {
      this.dragonUUID = dragonUUID;
      this.ownerUUID = ownerUUID;
      this.customName = customName;
      this.type = type;
      this.lastKnownPos = lastKnownPos;
      this.dimension = dimension;
      this.lastUpdateTime = System.currentTimeMillis();
      this.health = health;
      this.maxHealth = maxHealth;
      this.affection = affection;
      this.hasSaddle = hasSaddle;
      this.hasChest = hasChest;
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.store("DragonUUID", net.minecraft.core.UUIDUtil.CODEC, this.dragonUUID);
      tag.store("OwnerUUID", net.minecraft.core.UUIDUtil.CODEC, this.ownerUUID);
      tag.putString("CustomName", this.customName);
      tag.putString("Type", this.type.name());
      tag.putInt("PosX", this.lastKnownPos.getX());
      tag.putInt("PosY", this.lastKnownPos.getY());
      tag.putInt("PosZ", this.lastKnownPos.getZ());
      tag.putString("Dimension", this.dimension.identifier().toString());
      tag.putLong("LastUpdate", this.lastUpdateTime);
      tag.putFloat("Health", this.health);
      tag.putFloat("MaxHealth", this.maxHealth);
      tag.putInt("Affection", this.affection);
      tag.putBoolean("HasSaddle", this.hasSaddle);
      tag.putBoolean("HasChest", this.hasChest);
      tag.put("Genetics", this.genetics);
      tag.putLong("TamedAt", this.tamedAt);
      if (this.page.length > 0) {
         tag.putByteArray("Page", this.page);
         tag.putLong("PageAt", this.pageAt);
      }

      return tag;
   }

   public static DragonRegistryEntry load(CompoundTag tag) {
      UUID dragonUUID = tag.read("DragonUUID", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
      UUID ownerUUID = tag.read("OwnerUUID", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
      String customName = tag.getStringOr("CustomName", "");
      DragonType type = DragonType.valueOf(tag.getStringOr("Type", ""));
      BlockPos pos = new BlockPos(tag.getIntOr("PosX", 0), tag.getIntOr("PosY", 0), tag.getIntOr("PosZ", 0));
      String dimensionStr = tag.getStringOr("Dimension", "");
      ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimensionStr));
      float health = tag.getFloatOr("Health", 0.0F);
      float maxHealth = tag.getFloatOr("MaxHealth", 0.0F);
      int affection = tag.getIntOr("Affection", 0);
      boolean hasSaddle = tag.getBooleanOr("HasSaddle", false);
      boolean hasChest = tag.getBooleanOr("HasChest", false);
      DragonRegistryEntry entry = new DragonRegistryEntry(
         dragonUUID, ownerUUID, customName, type, pos, dimension, health, maxHealth, affection, hasSaddle, hasChest
      );
      entry.lastUpdateTime = tag.getLongOr("LastUpdate", 0L);
      entry.genetics = tag.getCompoundOrEmpty("Genetics");
      entry.tamedAt = tag.getLongOr("TamedAt", 0L);
      entry.page = tag.getByteArray("Page").orElse(new byte[0]);
      entry.pageAt = tag.getLongOr("PageAt", 0L);
      return entry;
   }

   public UUID getDragonUUID() {
      return this.dragonUUID;
   }

   public UUID getOwnerUUID() {
      return this.ownerUUID;
   }

   public String getCustomName() {
      return this.customName;
   }

   public DragonType getType() {
      return this.type;
   }

   public void setPlace(BlockPos pos, ResourceKey<Level> dimension) {
      this.lastKnownPos = pos;
      this.dimension = dimension;
   }

   public BlockPos getLastKnownPos() {
      return this.lastKnownPos;
   }

   public ResourceKey<Level> getDimension() {
      return this.dimension;
   }

   public float getHealth() {
      return this.health;
   }

   public float getMaxHealth() {
      return this.maxHealth;
   }

   public int getAffection() {
      return this.affection;
   }

   public boolean hasSaddle() {
      return this.hasSaddle;
   }

   public boolean hasChest() {
      return this.hasChest;
   }

   public byte[] getPage() {
      return this.page;
   }

   public long getPageAt() {
      return this.pageAt;
   }

   public void setPage(byte[] page, long at) {
      this.page = page == null ? new byte[0] : page;
      this.pageAt = at;
   }

   public CompoundTag getGenetics() {
      return this.genetics;
   }

   public void setGenetics(CompoundTag genetics) {
      this.genetics = genetics == null ? new CompoundTag() : genetics.copy();
   }

   public long getTamedAt() {
      return this.tamedAt;
   }

   public void setTamedAt(long tamedAt) {
      this.tamedAt = tamedAt;
   }
}
