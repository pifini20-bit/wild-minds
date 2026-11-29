package com.wildminds.liveengine.attack.client.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

public class AttackParticleOptions implements ParticleOptions {
   private final Identifier attackId;
   private final int emitterIndex;
   private final float scale;
   private final long seed;
   public static final MapCodec<AttackParticleOptions> MAP_CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(
            Identifier.CODEC.fieldOf("attackId").forGetter(AttackParticleOptions::getAttackId),
            Codec.INT.fieldOf("emitterIndex").forGetter(AttackParticleOptions::getEmitterIndex),
            Codec.FLOAT.optionalFieldOf("scale", 1.0F).forGetter(AttackParticleOptions::getScale),
            Codec.LONG.optionalFieldOf("seed", 0L).forGetter(AttackParticleOptions::getSeed)
         )
         .apply(instance, AttackParticleOptions::new)
   );
   public static final Codec<AttackParticleOptions> CODEC = MAP_CODEC.codec();
   public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, AttackParticleOptions> STREAM_CODEC =
      net.minecraft.network.codec.StreamCodec.of((buf, options) -> write(buf, options), buf -> read(buf));

   public AttackParticleOptions(Identifier attackId, int emitterIndex) {
      this(attackId, emitterIndex, 1.0F, 0L);
   }

   public AttackParticleOptions(Identifier attackId, int emitterIndex, float scale) {
      this(attackId, emitterIndex, scale, 0L);
   }

   public AttackParticleOptions(Identifier attackId, int emitterIndex, float scale, long seed) {
      this.attackId = attackId;
      this.emitterIndex = emitterIndex;
      this.scale = scale;
      this.seed = seed;
   }

   public Identifier getAttackId() {
      return this.attackId;
   }

   public int getEmitterIndex() {
      return this.emitterIndex;
   }

   public float getScale() {
      return this.scale;
   }

   public long getSeed() {
      return this.seed;
   }

   public ParticleType<AttackParticleOptions> getType() {
      return FaunaParticles.ATTACK_PARTICLE_TYPE.get();
   }

   public static void write(FriendlyByteBuf buffer, AttackParticleOptions options) {
      buffer.writeIdentifier(options.attackId);
      buffer.writeVarInt(options.emitterIndex);
      buffer.writeFloat(options.scale);
      buffer.writeLong(options.seed);
   }

   public static AttackParticleOptions read(FriendlyByteBuf buffer) {
      return new AttackParticleOptions(buffer.readIdentifier(), buffer.readVarInt(), buffer.readFloat(), buffer.readLong());
   }
}
