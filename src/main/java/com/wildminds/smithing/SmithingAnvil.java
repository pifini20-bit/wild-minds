package com.wildminds.smithing;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A smithing anvil (or a stone anvil, cut from stone with a hammer: rougher work, no better than fine, and it crumbles
 * after a while). Set a hot piece on it with tongs, choose what to shape it into (use it with an empty hand), then
 * strike it with a smithing hammer: a marker swings across a bar over the hotbar, and each blow is struck as it stands
 * (in the gold, perfect; in the green, good; else a poor blow). Every blow quickens the marker and narrows the bands. A
 * crouching blow is a heavy one: twice the work, but rougher. Metal below its working heat will not move; reheat it at
 * the forge (its work stays). When it is shaped, quench it.
 */
public class SmithingAnvil extends SmithyEntity {
   static final int STONE_USES = 64;
   @Nullable Workpiece piece;
   int uses;
   // the smith at work at it just now (not saved)
   private @Nullable UUID smith;
   private long start;
   private long last;

   public SmithingAnvil(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   boolean stone() {
      return this.kind() == Smithy.STONE_ANVIL;
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.storeNullable("piece", Workpiece.CODEC, this.piece);
      out.putInt("uses", this.uses);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.piece = in.read("piece", Workpiece.CODEC).orElse(null);
      this.uses = in.getIntOr("uses", 0);
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return true;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      long now = level.getGameTime();
      if (stack.getItem() instanceof Tongs) {
         Workpiece held = Tongs.piece(stack);
         if (held == null) {
            if (this.piece == null) {
               tell(player, "smithing.wildminds.anvil.nothing");
               return true;
            }

            Tongs.set(stack, this.piece.cooled(now), now);
            this.piece = null;
            this.smith = null;
            level.playSound(null, this.worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 1.0F);
            this.crumble(level);
            this.changed();
            return true;
         }

         if (this.piece == null) {
            this.piece = held.cooled(now);
            Tongs.set(stack, null, now);
            level.playSound(null, this.worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3F, 1.4F);
            this.hint(player);
            this.changed();
            return true;
         }

         if (held.metal().equals(this.piece.metal()) && held.strikes() == 0 && this.piece.strikes() == 0 && held.units() + this.piece.units() <= 8) {
            // (two pieces of one metal, beaten together into one)
            float h = Math.min(held.heatNow(now), this.piece.heatNow(now));
            this.piece = this.piece.withUnits(this.piece.units() + held.units()).withShape(this.piece.part()).withHeat(h, now);
            Tongs.set(stack, null, now);
            this.hint(player);
            this.changed();
            return true;
         }

         tell(player, "smithing.wildminds.anvil.occupied");
         return true;
      }

      if (stack.getItem() instanceof SmithingHammer hammer) {
         return this.strike(level, player, stack, hammer, now);
      }

      if (stack.isEmpty()) {
         if (this.piece == null) {
            tell(player, "smithing.wildminds.anvil.hint");
            return true;
         }

         if (this.piece.strikes() > 0) {
            tell(player, "smithing.wildminds.anvil.begun");
            return true;
         }

         // the next shape
         Part[] all = Part.values();
         Part now0 = this.piece.part();
         int i = now0 == null ? -1 : now0.ordinal();
         i = Math.floorMod(i + (player.isShiftKeyDown() ? -1 : 1), all.length);
         this.piece = this.piece.withShape(all[i]);
         level.playSound(null, this.worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.6F, 1.0F);
         this.hint(player);
         this.changed();
         return true;
      }

      return false;
   }

   /** Tells {@code p} what the piece on it wants next. */
   private void hint(Player p) {
      if (this.piece == null) {
         return;
      }

      Part part = this.piece.part();
      if (part == null) {
         tell(p, Component.translatable("smithing.wildminds.anvil.choose", this.piece.units()).withStyle(ChatFormatting.GRAY));
      } else if (part.cost != this.piece.units()) {
         tell(p, Component.translatable("smithing.wildminds.anvil.wrong_size", Component.translatable("item.wildminds." + part.id), part.cost,
            this.piece.units()).withStyle(ChatFormatting.GOLD));
      } else {
         tell(p, Component.translatable("smithing.wildminds.anvil.ready", Component.translatable("item.wildminds." + part.id), this.piece.needed())
            .withStyle(ChatFormatting.GREEN));
      }
   }

   /** The marker, 0 to 1 across the bar, at {@code now}: it swings back and forth, quicker with every blow. */
   private double marker(long now) {
      int period = Math.max(14, 40 - (this.piece == null ? 0 : this.piece.strikes()) * 2);
      double phase = (double)Math.floorMod(now - this.start, period) / period;
      return phase < 0.5 ? phase * 2.0 : 2.0 - phase * 2.0;
   }

   private double perfect() {
      return Math.max(0.035, 0.09 - (this.piece == null ? 0 : this.piece.strikes()) * 0.004);
   }

   private double good() {
      return Math.max(0.12, 0.27 - (this.piece == null ? 0 : this.piece.strikes()) * 0.01);
   }

   private boolean strike(ServerLevel level, Player player, ItemStack stack, SmithingHammer hammer, long now) {
      if (this.piece == null) {
         tell(player, "smithing.wildminds.anvil.hint");
         return true;
      }

      Part part = this.piece.part();
      Molten m = this.piece.molten();
      if (part == null || m == null) {
         this.hint(player);
         return true;
      }

      if (part.cost != this.piece.units()) {
         this.hint(player);
         return true;
      }

      if (hammer.tier < Workpiece.tier(m)) {
         tell(player, Component.translatable("smithing.wildminds.anvil.hammer", Component.translatable("smithing.wildminds.hammer.tier"
            + Workpiece.tier(m))).withStyle(ChatFormatting.RED));
         return true;
      }

      if (this.piece.shaped()) {
         tell(player, "smithing.wildminds.anvil.shaped");
         return true;
      }

      if (this.smith == null || !this.smith.equals(player.getUUID())) {
         // to work: the marker starts to swing
         this.smith = player.getUUID();
         this.start = now;
         this.last = now;
         tell(player, Component.translatable("smithing.wildminds.anvil.begin").withStyle(ChatFormatting.YELLOW));
         return true;
      }

      if (now - this.last < 5L) {
         return true;
      }

      this.last = now;
      float h = this.piece.heatNow(now);
      if (h < Workpiece.WORKABLE) {
         level.playSound(null, this.worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.3F, 0.6F);
         tell(player, Component.translatable("smithing.wildminds.anvil.cold").withStyle(ChatFormatting.AQUA));
         return true;
      }

      double off = Math.abs(this.marker(now) - 0.5);
      boolean heavy = player.isShiftKeyDown();
      int timing;
      String said;
      if (off <= this.perfect()) {
         timing = 100;
         said = "smithing.wildminds.anvil.perfect";
      } else if (off <= this.good()) {
         timing = 75;
         said = "smithing.wildminds.anvil.good";
      } else {
         timing = 30;
         said = "smithing.wildminds.anvil.poor";
      }

      if (heavy) {
         timing = Math.min(timing, 70);
      }

      if (this.stone()) {
         // (a stone anvil does rough work)
         timing = Math.min(timing, 74);
      }

      int heatScore = h >= Workpiece.IDEAL_LOW && h <= Workpiece.IDEAL_HIGH ? 100 : h < Workpiece.IDEAL_LOW ? 65 : h <= Workpiece.BURNING ? 85 : 40;
      // (hammering knocks off a little of any scale)
      Workpiece next = this.piece.struck(timing, heatScore, heavy ? 2 : 1, now, Math.max(0.0F, h - 0.025F));
      this.piece = next;
      this.uses++;
      stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
      player.swing(InteractionHand.MAIN_HAND, true);
      float pitch = timing >= 100 ? 1.3F : timing >= 75 ? 1.0F : 0.75F;
      level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, heavy ? 0.6F : 0.4F, pitch);
      level.sendParticles(timing >= 100 ? ParticleTypes.FLAME : ParticleTypes.CRIT, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.05,
         this.worldPosition.getZ() + 0.5, timing >= 100 ? 8 : 4, 0.15, 0.05, 0.15, 0.08);
      if (timing >= 100) {
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.05,
            this.worldPosition.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.1);
      }

      if (next.shaped()) {
         this.smith = null;
         level.playSound(null, this.worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
         tell(player, Component.translatable("smithing.wildminds.anvil.done", Component.translatable("item.wildminds." + part.id), next.anvilScore())
            .withStyle(ChatFormatting.GREEN));
      } else {
         tell(player, Component.translatable(said).withStyle(timing >= 100 ? ChatFormatting.GOLD : timing >= 75 ? ChatFormatting.GREEN
            : ChatFormatting.RED));
      }

      this.changed();
      return true;
   }

   @Override
   void tick(ServerLevel level) {
      long now = level.getGameTime();
      if (this.smith != null) {
         ServerPlayer p = level.getServer().getPlayerList().getPlayer(this.smith);
         if (p == null || p.level() != level || this.piece == null || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(this.worldPosition)) > 36.0
            || !(p.getMainHandItem().getItem() instanceof SmithingHammer) || now - this.last > 300L) {
            this.smith = null;
         } else if (now - this.last > 12L) {
            p.sendOverlayMessage(this.bar(now));
         }
      }

      if (this.piece != null && now % 10L == 0L) {
         this.show(level);
      }
   }

   /** The bar over the hotbar: the piece's heat, its blows, and the marker swinging across the bands. */
   private Component bar(long now) {
      int cells = 31;
      int at = (int)Math.min(cells - 1, Math.floor(this.marker(now) * cells));
      MutableComponent bar = Component.empty();
      bar.append(Workpiece.glow(this.piece.heatNow(now))).append(Component.literal("  ").withStyle(ChatFormatting.DARK_GRAY));
      for (int c = 0; c < cells; c++) {
         double x = Math.abs((c + 0.5) / cells - 0.5);
         ChatFormatting colour = c == at ? ChatFormatting.WHITE : x <= this.perfect() ? ChatFormatting.GOLD : x <= this.good() ? ChatFormatting.GREEN
            : ChatFormatting.DARK_GRAY;
         bar.append(Component.literal(c == at ? "┃" : "▌").withStyle(colour));
      }

      bar.append(Component.literal("  " + this.piece.strikes() + "/" + this.piece.needed()).withStyle(ChatFormatting.GRAY));
      return bar;
   }

   /** A stone anvil worn out (with nothing on it) crumbles. */
   private void crumble(ServerLevel level) {
      if (this.stone() && this.uses >= STONE_USES && this.piece == null) {
         level.playSound(null, this.worldPosition, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
         level.setBlock(this.worldPosition, Blocks.COBBLESTONE.defaultBlockState(), 3);
      }
   }

   @Override
   void show(ServerLevel level) {
      Shows.item(level, this.worldPosition, "piece", Forging.look(this.piece, level.getGameTime()), new org.joml.Vector3f(0.0F, 1.02F, 0.0F), 0.55F,
         new org.joml.Quaternionf().rotateX((float)(-Math.PI / 2)).rotateZ(0.0F), this.piece != null && this.piece.heatNow(level.getGameTime()) >= Workpiece.WORKABLE);
   }

   @Override
   void removed(ServerLevel level) {
      Forging.drop(level, this.worldPosition, this.piece);
      this.piece = null;
   }

   /** An anvil of Wild Minds', for villager smiths' hammering. */
   static boolean anvil(BlockState s) {
      Smithy k = Smithy.of(s);
      return k == Smithy.ANVIL || k == Smithy.STONE_ANVIL;
   }
}
