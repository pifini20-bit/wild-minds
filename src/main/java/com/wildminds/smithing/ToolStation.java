package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A tool station: lay parts on it (a head, a handle, a binding or guard) and use it with an empty hand to put them
 * together into a tool. Lay a tool on it, and use it with what adds a modifier (a block of redstone for haste, a
 * diamond...) or with what its head is made of, to mend it; use it with an empty hand to take it back.
 */
public class ToolStation extends SmithyEntity {
   final List<ItemStack> parts = new ArrayList<>();
   ItemStack tool = ItemStack.EMPTY;

   public ToolStation(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      out.store("parts", ItemStack.CODEC.listOf(), List.copyOf(this.parts));
      out.store("tool", ItemStack.OPTIONAL_CODEC, this.tool);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      this.parts.clear();
      this.parts.addAll(in.read("parts", ItemStack.CODEC.listOf()).orElse(List.of()));
      this.tool = in.read("tool", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
   }

   /** The tool the parts on it would make, if any. */
   private @Nullable ToolType making() {
      List<Part> ps = new ArrayList<>();
      for (ItemStack s : this.parts) {
         Part p = Smithing.part(s);
         if (p != null) {
            ps.add(p);
         }
      }

      return ToolType.of(ps);
   }

   @Override
   boolean claims(ItemStack stack, Player player) {
      return true;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      if (stack.isEmpty()) {
         ToolType t = this.making();
         if (t != null) {
            this.assemble(level, player, t);
         } else if (!this.tool.isEmpty()) {
            give(player, this.tool);
            this.tool = ItemStack.EMPTY;
         } else if (!this.parts.isEmpty()) {
            give(player, this.parts.remove(this.parts.size() - 1));
         } else {
            tell(player, "smithing.wildminds.station.hint");
            return true;
         }

         this.changed();
         return true;
      }

      if (stack.getItem() instanceof ModularTool) {
         if (!this.tool.isEmpty() || !this.parts.isEmpty()) {
            tell(player, "smithing.wildminds.station.busy");
            return true;
         }

         this.tool = stack.copy();
         stack.shrink(stack.getCount());
         level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.0F);
         this.describe(player);
         this.changed();
         return true;
      }

      if (stack.getItem() instanceof PartItem) {
         if (!this.tool.isEmpty() || this.parts.size() >= 3) {
            tell(player, "smithing.wildminds.station.busy");
            return true;
         }

         this.parts.add(stack.copyWithCount(1));
         consume(player, stack, 1);
         level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.2F);
         ToolType t = this.making();
         if (t != null) {
            tell(player, Component.translatable("smithing.wildminds.station.ready", Component.translatable("item.wildminds." + t.id))
               .withStyle(ChatFormatting.GREEN));
         } else {
            tell(player, "smithing.wildminds.station.more");
         }

         this.changed();
         return true;
      }

      if (!this.tool.isEmpty()) {
         return this.work(level, player, stack);
      }

      return false;
   }

   /** The parts, put together. */
   private void assemble(ServerLevel level, Player player, ToolType t) {
      List<Material> mats = new ArrayList<>();
      List<Grade> grades = new ArrayList<>();
      List<ItemStack> left = new ArrayList<>(this.parts);
      for (Part want : t.parts) {
         for (ItemStack s : left) {
            if (Smithing.part(s) == want) {
               Material m = PartItem.material(s);
               mats.add(m == null ? Material.WOOD : m);
               grades.add(s.getOrDefault(Smithing.GRADE, Grade.PLAIN));
               left.remove(s);
               break;
            }
         }
      }

      ItemStack made = Tools.make(t, mats, Grade.blend(grades, player.getName().getString()), level.registryAccess());
      this.parts.clear();
      give(player, made);
      level.playSound(null, this.worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.9F, 1.0F);
      tell(player, Component.translatable("smithing.wildminds.station.made", made.getHoverName()).withStyle(ChatFormatting.GOLD));
   }

   /** A modifier added to the tool on it, or the tool mended. */
   private boolean work(ServerLevel level, Player player, ItemStack stack) {
      ToolData d = Tools.data(this.tool);
      ToolType type = Tools.type(this.tool);
      if (d == null || type == null) {
         return false;
      }

      Modifier m = Modifier.adding(stack);
      if (m != null) {
         String no = null;
         if (!m.suits(type)) {
            no = "smithing.wildminds.modifier.unsuited";
         } else if (d.modifier(m) >= m.max) {
            no = "smithing.wildminds.modifier.max";
         } else if (d.free() <= 0) {
            no = "smithing.wildminds.modifier.no_slots";
         } else if (m == Modifier.NETHERITE && d.modifier(Modifier.DIAMOND) <= 0) {
            no = "smithing.wildminds.modifier.diamond_first";
         } else if (m == Modifier.SILKY && d.modifier(Modifier.LUCK) > 0 || m == Modifier.LUCK && d.modifier(Modifier.SILKY) > 0) {
            no = "smithing.wildminds.modifier.luck_silk";
         } else if (stack.getCount() < m.count && !player.getAbilities().instabuild) {
            no = "smithing.wildminds.modifier.count";
         }

         if (no != null) {
            tell(player, Component.translatable(no, m.named(), m.count, Component.translatable(m.item.getDescriptionId())).withStyle(ChatFormatting.RED));
            return true;
         }

         consume(player, stack, m.count);
         this.tool.set(Smithing.TOOL_DATA, d.withModifier(m));
         Tools.rebuild(this.tool, level.registryAccess());
         level.playSound(null, this.worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
         tell(player, Component.translatable("smithing.wildminds.modifier.added", m.named(), this.tool.getHoverName()).withStyle(ChatFormatting.AQUA));
         this.changed();
         return true;
      }

      Material r = Material.repairing(stack);
      if (r != null) {
         if (r != d.material(0)) {
            tell(player, Component.translatable("smithing.wildminds.repair.wrong", d.material(0).named()).withStyle(ChatFormatting.RED));
            return true;
         }

         if (!this.tool.isDamaged()) {
            tell(player, "smithing.wildminds.repair.whole");
            return true;
         }

         int unit = Tools.repairUnit(this.tool);
         int want = (int)Math.ceil((double)this.tool.getDamageValue() / unit);
         int n = Math.min(player.isShiftKeyDown() ? want : 1, player.getAbilities().instabuild ? want : Math.min(want, stack.getCount()));
         consume(player, stack, n);
         Tools.mend(this.tool, unit * n, level.registryAccess());
         level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.3F);
         tell(player, "smithing.wildminds.repair.done", this.tool.getMaxDamage() - this.tool.getDamageValue(), this.tool.getMaxDamage());
         this.changed();
         return true;
      }

      return false;
   }

   private void describe(Player player) {
      ToolData d = Tools.data(this.tool);
      if (d != null) {
         tell(player, Component.translatable("smithing.wildminds.station.tool", d.free(), d.slots()).withStyle(ChatFormatting.GRAY));
      }
   }

   @Override
   void show(ServerLevel level) {
      for (int i = 0; i < 3; i++) {
         ItemStack s = i < this.parts.size() ? this.parts.get(i) : ItemStack.EMPTY;
         Shows.flat(level, this.worldPosition, "part" + i, s, -0.3F + i * 0.3F, 1.01F + i * 0.002F, 0.0F, 0.4F, 0.6F);
      }

      Shows.flat(level, this.worldPosition, "tool", this.tool, 0.0F, 1.02F, 0.0F, 0.75F, 0.8F);
   }

   @Override
   void removed(ServerLevel level) {
      for (ItemStack s : this.parts) {
         Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, s);
      }

      Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, this.tool);
   }
}
