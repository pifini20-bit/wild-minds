package com.wildminds.smithing;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Forging by hand, outside the forge and the anvil: quenching a shaped piece in a cauldron of water (lower it in with
 * tongs; it hisses; lift it out with the tongs once the hissing stops: too soon or too late costs it), polishing and
 * refining a forged part at a grindstone (crouch and use it with the part: polish it first; then each pass, for some
 * experience, raises the weaker of its two scores), and cutting anvils with a smithing hammer (crouch and use it on
 * stone for a stone anvil, on an anvil for a smithing anvil).
 */
public final class Forging {
   /** A piece in the water: where, since when, and how long it will hiss. */
   private record Dip(ServerLevel level, BlockPos at, long since, int hiss, float heat) {
   }

   private static final Map<UUID, Dip> DIPS = new HashMap<>();

   private Forging() {
   }

   static void init() {
      net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(Forging::used);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Forging::tick);
   }

   private static InteractionResult used(Player player, Level world, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      }

      ItemStack held = player.getMainHandItem();
      BlockPos pos = hit.getBlockPos();
      BlockState state = world.getBlockState(pos);
      // (crouching with something in hand, the game would not use the block: a smithy is used all the same, as a heavy
      // blow, a whole stack, a full mending)
      if (player.isShiftKeyDown() && !held.isEmpty() && world.getBlockEntity(pos) instanceof SmithyEntity e) {
         if (!(world instanceof ServerLevel level)) {
            return e.claims(held, player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
         }

         return e.use(level, player, hand, held, hit) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
      }

      boolean ours = held.getItem() instanceof Tongs && state.is(Blocks.WATER_CAULDRON)
         || player.isShiftKeyDown() && held.getItem() instanceof PartItem && state.is(Blocks.GRINDSTONE)
         || player.isShiftKeyDown() && held.getItem() instanceof SmithingHammer && (anvilStone(state) || vanillaAnvil(state));
      if (!ours) {
         return InteractionResult.PASS;
      }

      if (!(world instanceof ServerLevel level) || !(player instanceof ServerPlayer p)) {
         return InteractionResult.SUCCESS;
      }

      if (held.getItem() instanceof Tongs) {
         quench(level, p, held, pos, state);
      } else if (held.getItem() instanceof PartItem) {
         grind(level, p, held, pos);
      } else {
         Smithy kind = vanillaAnvil(state) ? Smithy.ANVIL : Smithy.STONE_ANVIL;
         level.setBlock(pos, Smithing.block(kind).defaultBlockState().setValue(SmithyBlock.FACING, p.getDirection().getOpposite()), 3);
         level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6F, kind == Smithy.ANVIL ? 1.0F : 1.5F);
         level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.3, 0.1, 0.3, 0.05);
         held.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
         SmithyEntity.tell(p, kind == Smithy.ANVIL ? "smithing.wildminds.anvil.made" : "smithing.wildminds.anvil.made_stone");
      }

      return InteractionResult.SUCCESS_SERVER;
   }

   static boolean anvilStone(BlockState s) {
      return s.is(Blocks.STONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.DEEPSLATE) || s.is(Blocks.COBBLED_DEEPSLATE) || s.is(Blocks.ANDESITE)
         || s.is(Blocks.GRANITE) || s.is(Blocks.DIORITE) || s.is(Blocks.SMOOTH_STONE);
   }

   static boolean vanillaAnvil(BlockState s) {
      return s.is(BlockTags.ANVIL);
   }

   // ---- quenching

   private static void quench(ServerLevel level, ServerPlayer p, ItemStack tongs, BlockPos pos, BlockState state) {
      long now = level.getGameTime();
      Dip dip = DIPS.get(p.getUUID());
      if (dip != null) {
         lift(p, dip, now);
         return;
      }

      Workpiece piece = Tongs.piece(tongs);
      if (piece == null) {
         SmithyEntity.tell(p, "smithing.wildminds.quench.nothing");
         return;
      }

      if (!piece.shaped()) {
         SmithyEntity.tell(p, "smithing.wildminds.quench.unshaped");
         return;
      }

      float h = piece.heatNow(now);
      int hiss = Math.max(10, Math.round(20 + h * 60));
      DIPS.put(p.getUUID(), new Dip(level, pos, now, hiss, h));
      LayeredCauldronBlock.lowerFillLevel(state, level, pos);
      level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
      SmithyEntity.tell(p, Component.translatable("smithing.wildminds.quench.in").withStyle(ChatFormatting.AQUA));
   }

   /** {@code p} lifts their piece out of the water: it is a finished part, as well made as it was forged and quenched. */
   private static void lift(ServerPlayer p, Dip dip, long now) {
      DIPS.remove(p.getUUID());
      ItemStack tongs = p.getMainHandItem().getItem() instanceof Tongs ? p.getMainHandItem() : find(p);
      Workpiece piece = tongs == null ? null : Tongs.piece(tongs);
      if (piece == null || piece.part() == null || piece.molten() == null || piece.molten().material == null) {
         return;
      }

      long e = now - dip.since();
      int quench;
      String said;
      if (dip.heat() < 0.3F) {
         quench = 45;
         said = "smithing.wildminds.quench.cold";
      } else if (e < dip.hiss()) {
         quench = (int)(40 + 50 * e / dip.hiss());
         said = "smithing.wildminds.quench.early";
      } else if (e <= dip.hiss() + 30) {
         quench = 100;
         said = "smithing.wildminds.quench.perfect";
      } else {
         quench = (int)Math.max(55, 100 - (e - dip.hiss() - 30) / 2);
         said = "smithing.wildminds.quench.late";
      }

      int forge = Math.round(0.75F * piece.heatScore() + 0.25F * quench);
      Grade g = new Grade(forge, piece.anvilScore(), false, p.getName().getString());
      ItemStack part = PartItem.of(piece.part(), piece.molten().material);
      part.set(Smithing.GRADE, g);
      Tongs.set(tongs, null, now);
      tongs.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
      SmithyEntity.give(p, part);
      p.level().playSound(null, dip.at(), SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.6F, 1.2F);
      p.sendSystemMessage(Component.translatable(said).withStyle(ChatFormatting.AQUA).append(" ")
         .append(Component.translatable("smithing.wildminds.quench.result", part.getHoverName(), g.forge(), g.anvil(),
            Component.literal(g.quality().said).withStyle(g.quality().colour))));
   }

   private static @Nullable ItemStack find(ServerPlayer p) {
      for (ItemStack s : p.getInventory().getNonEquipmentItems()) {
         if (s.getItem() instanceof Tongs && Tongs.piece(s) != null && Tongs.piece(s).shaped()) {
            return s;
         }
      }

      return null;
   }

   private static void tick(MinecraftServer server) {
      if (DIPS.isEmpty()) {
         return;
      }

      for (Iterator<Map.Entry<UUID, Dip>> it = DIPS.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<UUID, Dip> e = it.next();
         Dip dip = e.getValue();
         ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
         long now = dip.level().getGameTime();
         long in = now - dip.since();
         if (p == null || p.level() != dip.level()) {
            it.remove();
            continue;
         }

         if (p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(dip.at())) > 49.0 || in > 400L) {
            // left in too long (or left): lifted out as it is
            lift(p, dip, now);
            it = DIPS.entrySet().iterator();
            continue;
         }

         if (in < dip.hiss()) {
            if (in % 3L == 0L) {
               dip.level().sendParticles(ParticleTypes.CLOUD, dip.at().getX() + 0.5, dip.at().getY() + 1.0, dip.at().getZ() + 0.5, 2, 0.2, 0.05, 0.2,
                  0.02);
            }

            if (in % 10L == 0L) {
               dip.level().playSound(null, dip.at(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.4F);
            }
         } else if (in == dip.hiss()) {
            dip.level().playSound(null, dip.at(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.8F, 1.0F);
            SmithyEntity.tell(p, Component.translatable("smithing.wildminds.quench.ready").withStyle(ChatFormatting.GREEN));
         }
      }
   }

   // ---- the grindstone

   private static void grind(ServerLevel level, ServerPlayer p, ItemStack part, BlockPos pos) {
      Grade g = part.get(Smithing.GRADE);
      if (g == null || g.maker().isEmpty() && g.equals(Grade.PLAIN)) {
         SmithyEntity.tell(p, "smithing.wildminds.grind.plain");
         return;
      }

      if (!g.polished()) {
         part.set(Smithing.GRADE, g.polish());
         level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.1);
         SmithyEntity.tell(p, Component.translatable("smithing.wildminds.grind.polished", part.get(Smithing.GRADE).quality().said)
            .withStyle(ChatFormatting.GREEN));
         return;
      }

      boolean durability = g.forge() <= g.anvil();
      int score = durability ? g.forge() : g.anvil();
      if (score >= 100) {
         SmithyEntity.tell(p, "smithing.wildminds.grind.best");
         return;
      }

      int cost = 1 + score / 25;
      if (p.experienceLevel < cost && !p.getAbilities().instabuild) {
         SmithyEntity.tell(p, Component.translatable("smithing.wildminds.grind.xp", cost).withStyle(ChatFormatting.RED));
         return;
      }

      if (!p.getAbilities().instabuild) {
         p.giveExperienceLevels(-cost);
      }

      part.set(Smithing.GRADE, g.refine(durability, 5));
      level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
      level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 12, 0.2, 0.1, 0.2, 0.1);
      Grade now = part.get(Smithing.GRADE);
      SmithyEntity.tell(p, Component.translatable("smithing.wildminds.grind.refined", now.forge(), now.anvil(), now.quality().said)
         .withStyle(ChatFormatting.GREEN));
   }

   // ---- shared

   /** What a piece looks like on a forge or an anvil: a billet, or (half shaped) the part, glowing as hot as it is. */
   static ItemStack look(@Nullable Workpiece piece, long now) {
      if (piece == null) {
         return ItemStack.EMPTY;
      }

      Molten m = piece.molten();
      Part part = piece.part();
      if (part != null && piece.strikes() * 2 >= piece.needed() && piece.needed() > 0 && m != null && m.material != null) {
         // (half shaped: it looks like the part it is becoming)
         return PartItem.of(part, m.material);
      }

      ItemStack s = new ItemStack(Smithing.BILLET);
      s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(),
         List.of(Workpiece.colour(m == null ? 0x888888 : m.colour, piece.heatNow(now)))));
      return s;
   }

   /** A piece whose forge or anvil is broken: its metal, back as ingots. */
   static void drop(ServerLevel level, BlockPos pos, @Nullable Workpiece piece) {
      Molten m = piece == null ? null : piece.molten();
      if (m == null || m.ingot() == null) {
         return;
      }

      Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, new ItemStack(m.ingot(), piece.units()));
   }
}
