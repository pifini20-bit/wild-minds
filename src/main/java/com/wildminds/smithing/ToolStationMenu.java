package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The tool station (and the tool forge, for the broad tools), as in Tinkers' Construct: lay parts in its slots and the
 * tool they make comes out (the buttons beside it show which parts go where for each tool); lay a tool in it with
 * modifiers or its head's material, and it comes out modified or mended.
 */
public class ToolStationMenu extends AbstractContainerMenu {
   public static final int INPUTS = 5;
   /** Where its input slots sit (x, y), in the order a tool's parts go: head, handle, then the rest. */
   public static final int[][] AT = {{62, 17}, {26, 53}, {44, 35}, {26, 17}, {62, 53}};
   final Container input;
   private final ResultContainer result = new ResultContainer();
   private final ContainerLevelAccess access;
   public final boolean forge;
   private final DataSlot shown = DataSlot.standalone();
   private final Player player;

   /** On the client. */
   public static ToolStationMenu station(int id, Inventory inv) {
      return new ToolStationMenu(id, inv, new SimpleContainer(INPUTS), ContainerLevelAccess.NULL, false);
   }

   public static ToolStationMenu forge(int id, Inventory inv) {
      return new ToolStationMenu(id, inv, new SimpleContainer(INPUTS), ContainerLevelAccess.NULL, true);
   }

   public ToolStationMenu(int id, Inventory inv, Container input, ContainerLevelAccess access, boolean forge) {
      super(forge ? Smithing.TOOL_FORGE_MENU : Smithing.TOOL_STATION_MENU, id);
      this.input = input;
      this.access = access;
      this.forge = forge;
      this.player = inv.player;
      this.shown.set(0);
      this.addDataSlot(this.shown);
      for (int i = 0; i < INPUTS; i++) {
         this.addSlot(new Slot(input, i, AT[i][0], AT[i][1]) {
            @Override
            public void setChanged() {
               super.setChanged();
               ToolStationMenu.this.slotsChanged(this.container);
            }
         });
      }

      this.addSlot(new Slot(this.result, 0, 124, 35) {
         @Override
         public boolean mayPlace(ItemStack s) {
            return false;
         }

         @Override
         public void onTake(Player p, ItemStack taken) {
            ToolStationMenu.this.take();
            super.onTake(p, taken);
         }
      });
      this.addStandardInventorySlots(inv, 8, 84);
      this.update();
   }

   /** The tool whose layout it shows. */
   public ToolType shown() {
      return ToolType.values()[Math.floorMod(this.shown.get(), ToolType.values().length)];
   }

   /** What its inputs make, and how. */
   public record Outcome(ItemStack made, @Nullable String why, int[] use) {
   }

   /** What {@code in} makes (a new tool from parts, or a tool modified and mended), and what of each input it uses. */
   public static Outcome make(List<ItemStack> in, boolean forge, String maker, HolderLookup.Provider registries) {
      int[] use = new int[in.size()];
      int toolAt = -1;
      boolean any = false;
      for (int i = 0; i < in.size(); i++) {
         ItemStack s = in.get(i);
         if (s.isEmpty()) {
            continue;
         }

         any = true;
         if (s.getItem() instanceof ModularTool) {
            if (toolAt >= 0) {
               return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.two_tools", use);
            }

            toolAt = i;
         }
      }

      if (!any) {
         return new Outcome(ItemStack.EMPTY, null, use);
      }

      if (toolAt >= 0) {
         return modify(in, toolAt, registries);
      }

      // parts: a tool
      List<Part> parts = new ArrayList<>();
      List<Integer> at = new ArrayList<>();
      for (int i = 0; i < in.size(); i++) {
         ItemStack s = in.get(i);
         if (s.isEmpty()) {
            continue;
         }

         Part p = Smithing.part(s);
         if (p == null) {
            return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.not_part", use);
         }

         parts.add(p);
         at.add(i);
      }

      ToolType type = ToolType.of(parts);
      if (type == null) {
         // (some of a tool's parts: the rest wanted)
         for (ToolType t : ToolType.values()) {
            List<Part> left = new ArrayList<>(t.parts);
            boolean all = true;
            for (Part p : parts) {
               all &= left.remove(p);
            }

            if (all) {
               return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.more", use);
            }
         }

         return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.no_tool", use);
      }

      if (type.broad() && !forge) {
         return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.needs_forge", use);
      }

      List<Integer> order = type.order(parts);
      List<Material> mats = new ArrayList<>();
      List<Grade> grades = new ArrayList<>();
      for (int k : order) {
         ItemStack s = in.get(at.get(k));
         Material m = PartItem.material(s);
         mats.add(m == null ? Material.WOOD : m);
         grades.add(s.getOrDefault(Smithing.GRADE, Grade.PLAIN));
         use[at.get(k)] = 1;
      }

      return new Outcome(Tools.make(type, mats, Grade.blend(grades, maker), registries), null, use);
   }

   private static Outcome modify(List<ItemStack> in, int toolAt, HolderLookup.Provider registries) {
      int[] use = new int[in.size()];
      ItemStack tool = in.get(toolAt).copyWithCount(1);
      ToolType type = Tools.type(tool);
      ToolData d = Tools.data(tool);
      if (type == null || d == null) {
         return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.no_tool", use);
      }

      use[toolAt] = 1;
      boolean changed = false;
      for (int i = 0; i < in.size(); i++) {
         ItemStack s = in.get(i);
         if (i == toolAt || s.isEmpty()) {
            continue;
         }

         Modifier m = Modifier.adding(s);
         if (m != null) {
            String no = null;
            if (!m.suits(type)) {
               no = "smithing.wildminds.modifier.unsuited";
            } else if (d.modifier(m) >= m.max) {
               no = "smithing.wildminds.modifier.max";
            } else if (m.ability ? d.freeAbilities() <= 0 : d.free() <= 0) {
               no = m.ability ? "smithing.wildminds.modifier.no_ability" : "smithing.wildminds.modifier.no_slots";
            } else if (m == Modifier.NETHERITE && d.modifier(Modifier.DIAMOND) <= 0) {
               no = "smithing.wildminds.modifier.diamond_first";
            } else if (m == Modifier.SILKY && d.modifier(Modifier.LUCK) > 0 || m == Modifier.LUCK && d.modifier(Modifier.SILKY) > 0) {
               no = "smithing.wildminds.modifier.luck_silk";
            } else if (s.getCount() < m.count) {
               no = "smithing.wildminds.modifier.count";
            }

            if (no != null) {
               return new Outcome(ItemStack.EMPTY, no, use);
            }

            d = d.withModifier(m);
            use[i] = m.count;
            changed = true;
            continue;
         }

         Material r = Material.repairing(s);
         if (r != null) {
            if (r != d.material(0)) {
               return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.wrong_repair", use);
            }

            if (!tool.isDamaged()) {
               return new Outcome(ItemStack.EMPTY, "smithing.wildminds.repair.whole", use);
            }

            int unit = Tools.repairUnit(tool);
            int n = Math.min(s.getCount(), (int)Math.ceil((double)tool.getDamageValue() / unit));
            tool.set(Smithing.TOOL_DATA, d);
            Tools.mend(tool, unit * n, registries);
            d = Tools.data(tool);
            use[i] = n;
            changed = true;
            continue;
         }

         return new Outcome(ItemStack.EMPTY, "smithing.wildminds.gui.station.not_modifier", use);
      }

      if (!changed) {
         return new Outcome(ItemStack.EMPTY, null, use);
      }

      tool.set(Smithing.TOOL_DATA, d);
      Tools.rebuild(tool, registries);
      return new Outcome(tool, null, use);
   }

   public Outcome outcome() {
      List<ItemStack> in = new ArrayList<>();
      for (int i = 0; i < INPUTS; i++) {
         in.add(this.input.getItem(i));
      }

      return make(in, this.forge, this.player.getName().getString(), this.player.level().registryAccess());
   }

   private void update() {
      this.result.setItem(0, this.outcome().made());
   }

   private void take() {
      Outcome o = this.outcome();
      for (int i = 0; i < INPUTS; i++) {
         if (o.use()[i] > 0) {
            this.input.removeItem(i, o.use()[i]);
         }
      }

      this.access.execute((level, pos) -> level.playSound(null, pos, net.minecraft.sounds.SoundEvents.SMITHING_TABLE_USE,
         net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 1.0F));
      this.update();
   }

   @Override
   public boolean clickMenuButton(Player p, int id) {
      if (id >= 0 && id < ToolType.values().length) {
         this.shown.set(id);
         this.broadcastChanges();
         return true;
      }

      return false;
   }

   @Override
   public void slotsChanged(Container c) {
      super.slotsChanged(c);
      this.update();
   }

   @Override
   public ItemStack quickMoveStack(Player p, int index) {
      Slot slot = this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      }

      ItemStack s = slot.getItem();
      ItemStack copy = s.copy();
      int result = INPUTS;
      if (index == result) {
         if (!this.moveItemStackTo(s, result + 1, this.slots.size(), true)) {
            return ItemStack.EMPTY;
         }

         slot.onTake(p, copy);
         return copy;
      }

      if (index < result) {
         if (!this.moveItemStackTo(s, result + 1, this.slots.size(), true)) {
            return ItemStack.EMPTY;
         }
      } else if (!this.moveItemStackTo(s, 0, INPUTS, false)) {
         return ItemStack.EMPTY;
      }

      if (s.isEmpty()) {
         slot.setByPlayer(ItemStack.EMPTY);
      } else {
         slot.setChanged();
      }

      return copy;
   }

   @Override
   public boolean stillValid(Player p) {
      return stillValid(this.access, p, Smithing.block(this.forge ? Smithy.TOOL_FORGE : Smithy.TOOL_STATION));
   }
}
