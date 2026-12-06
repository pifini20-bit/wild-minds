package com.wildminds.folk;

import com.mojang.serialization.MapCodec;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.village.ReputationEventType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Queen of the Night: a rare flower that grows wild and keeps its petals shut, and now and then, at night, opens in a
 * moment of light. Anyone near when it opens is rewarded (a few amethyst shards and emeralds, a little experience, sight of
 * the dark for a while), and any of the Wild Folk who see it say so and think the better of whoever stood with them.
 * At dawn it closes. Picked while open it gives amethyst shards too.
 */
public final class Blooms {
   public static final Identifier ID = Identifier.fromNamespaceAndPath("wildminds", "queen_of_the_night");
   public static final BooleanProperty BLOOM = BlockStateProperties.LIT;
   /** how near to see it open, in blocks */
   static final double SEEN = 10.0;
   static final double FOLK = 16.0;

   public static final Block QUEEN = Registry.register(BuiltInRegistries.BLOCK, ID, new Queen(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
      .noCollision().instabreak().sound(SoundType.GRASS).randomTicks().offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
      .lightLevel(s -> s.getValue(BLOOM) ? 9 : 0).setId(ResourceKey.create(Registries.BLOCK, ID))));
   public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ID, new BlockItem(QUEEN,
      new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID)).useBlockDescriptionPrefix()));
   public static final ResourceKey<PlacedFeature> PATCH = ResourceKey.create(Registries.PLACED_FEATURE, ID);

   private Blooms() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(QUEEN);
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(out -> out.insertAfter(Items.LILY_OF_THE_VALLEY, ITEM));
      // wild, and rare, in the forests and meadows of the overworld
      BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.VEGETAL_DECORATION, PATCH);
   }

   public static class Queen extends VegetationBlock {
      public static final MapCodec<Queen> CODEC = simpleCodec(Queen::new);
      private static final VoxelShape SHAPE = Block.column(8.0, 0.0, 12.0);

      public Queen(Properties properties) {
         super(properties);
         this.registerDefaultState(this.stateDefinition.any().setValue(BLOOM, false));
      }

      @Override
      protected MapCodec<? extends VegetationBlock> codec() {
         return CODEC;
      }

      @Override
      protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
         builder.add(BLOOM);
      }

      @Override
      protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
         return SHAPE.move(state.getOffset(pos));
      }

      @Override
      protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
         if (level.isBrightOutside()) {
            if (state.getValue(BLOOM)) {
               // at dawn it closes
               level.setBlock(pos, state.setValue(BLOOM, false), Block.UPDATE_ALL);
               level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.4F, 0.8F);
            }

            return;
         }

         if (!state.getValue(BLOOM) && com.wildminds.Config.get.folk.bloomOdds > 0 && random.nextInt(com.wildminds.Config.get.folk.bloomOdds) == 0) {
            bloom(level, pos, state);
         }
      }
   }

   /** The flower at {@code pos} opens: light, a chime, and a reward for whoever is there to see it. */
   public static void bloom(ServerLevel level, BlockPos pos, BlockState state) {
      level.setBlock(pos, state.setValue(BLOOM, true), Block.UPDATE_ALL);
      double x = pos.getX() + 0.5;
      double y = pos.getY() + 0.5;
      double z = pos.getZ() + 0.5;
      level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.4F, 1.1F);
      level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.5F);
      level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, 24, 0.5, 0.5, 0.5, 0.03);
      level.sendParticles(ParticleTypes.GLOW, x, y + 0.2, z, 12, 0.4, 0.4, 0.4, 0.02);
      List<ServerPlayer> seen = level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(SEEN), p -> p.isAlive() && !p.isSpectator());
      List<Villager> folk = Folk.near(level, new AABB(pos).inflate(FOLK), v -> v.isAlive() && !v.isSleeping());
      for (ServerPlayer p : seen) {
         reward(level, p);
         for (Villager v : folk) {
            v.onReputationEventFrom(ReputationEventType.TRADE, p);
            v.onReputationEventFrom(ReputationEventType.TRADE, p);
         }
      }

      // the folk who see it say so; the nearest of them to someone who saw it gives a little more
      if (!folk.isEmpty()) {
         int speakers = 0;
         for (Villager v : folk) {
            if (speakers++ >= 3) {
               break;
            }

            Pastime.say(v, "The Queen of the Night! It's blooming!", "Look, look! It's opened!", "Once in a long while... and we're here to see it.",
               "It's glowing. I've never seen it up close.");
            v.getLookControl().setLookAt(x, y, z);
            v.playSound(Voices.CELEBRATE, 1.0F, v.getVoicePitch());
         }

         if (!seen.isEmpty()) {
            ServerPlayer lucky = seen.getFirst();
            Villager giver = folk.stream().min(Comparator.comparingDouble(v -> v.distanceToSqr(lucky))).get();
            ItemStack gift = new ItemStack(Items.EMERALD, 2 + giver.getRandom().nextInt(3));
            if (!lucky.getInventory().add(gift)) {
               lucky.drop(gift, false);
            }

            Pastime.say(giver, "Here, for being with me to see it.", "Take this. It's good luck, they say.");
         }
      }
   }

   private static void reward(ServerLevel level, ServerPlayer p) {
      RandomSource r = p.getRandom();
      give(p, new ItemStack(Items.AMETHYST_SHARD, 2 + r.nextInt(4)));
      give(p, new ItemStack(Items.EMERALD, 1 + r.nextInt(2)));
      p.giveExperiencePoints(15 + r.nextInt(10));
      p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 180, 0, true, true));
      p.sendOverlayMessage(Component.translatable("block.wildminds.queen_of_the_night.seen"));
   }

   private static void give(ServerPlayer p, ItemStack stack) {
      if (!p.getInventory().add(stack)) {
         p.drop(stack, false);
      }
   }
}
