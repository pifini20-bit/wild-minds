package com.wildminds.smithing;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The work in a smithing block (SmithyBlock): what is done to it, each tick, and what it shows. */
public abstract class SmithyEntity extends BlockEntity {
   protected SmithyEntity(BlockPos pos, BlockState state) {
      super(((SmithyBlock)state.getBlock()).kind.type(), pos, state);
   }

   protected Smithy kind() {
      return ((SmithyBlock)this.getBlockState().getBlock()).kind;
   }

   /** {@code player} uses it with {@code stack} (empty: an empty hand); true if something came of it. */
   abstract boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit);

   /** On the client: whether using it with {@code stack} does something (else the item is used as it would be). */
   boolean claims(ItemStack stack, Player player) {
      return !(stack.getItem() instanceof net.minecraft.world.item.BlockItem) || player.isShiftKeyDown();
   }

   void tick(ServerLevel level) {
   }

   void powered(ServerLevel level, boolean on) {
   }

   /** Taken away: what it holds is dropped, and what it shows goes. */
   void removed(ServerLevel level) {
   }

   /** Brings what it shows up to date. */
   void show(ServerLevel level) {
   }

   @Override
   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      super.preRemoveSideEffects(pos, state);
      if (this.level instanceof ServerLevel server) {
         this.removed(server);
         Shows.clear(server, pos, 10.0);
      }
   }

   /** Changed: saved, and shown. */
   protected void changed() {
      this.setChanged();
      if (this.level instanceof ServerLevel server) {
         this.show(server);
      }
   }

   static void tell(Player p, Component text) {
      if (p instanceof ServerPlayer sp) {
         sp.sendOverlayMessage(text);
      }
   }

   static void tell(Player p, String key, Object... args) {
      tell(p, Component.translatable(key, args).withStyle(ChatFormatting.GRAY));
   }

   /** Hands {@code s} to {@code p} (or drops it at their feet). */
   static void give(Player p, ItemStack s) {
      if (!s.isEmpty() && !p.getInventory().add(s)) {
         p.drop(s, false);
      }
   }

   /** Uses up one of what {@code p} holds in {@code hand} (not in creative). */
   static void consume(Player p, ItemStack held, int n) {
      if (!p.getAbilities().instabuild) {
         held.shrink(n);
      }
   }
}
