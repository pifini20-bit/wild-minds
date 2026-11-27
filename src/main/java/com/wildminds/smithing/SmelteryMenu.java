package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The smeltery's controller, opened, as in Tinkers' Construct: what is melting on the left (each with its heat), the
 * molten metals pooled in the middle (click one to have it pour first), and the lava it burns on the right.
 */
public class SmelteryMenu extends AbstractContainerMenu {
   public static final int SLOTS = Smeltery.SLOTS;
   /** What it tells the client: fuel (two), capacity (two), slots in use, whether whole, metals, each metal and its amount (three), heats. */
   public static final int FUEL = 0;
   public static final int CAPACITY = 2;
   public static final int VOLUME = 4;
   public static final int FORMED = 5;
   public static final int METALS = 6;
   public static final int POOL = 7;
   public static final int MAX_METALS = 8;
   public static final int HEAT = POOL + MAX_METALS * 3;
   public static final int DATA = HEAT + SLOTS;
   final Container container;
   final ContainerData data;
   private final Smeltery smeltery;

   /** On the client. */
   public SmelteryMenu(int id, Inventory inv) {
      this(id, inv, new SimpleContainer(SLOTS), new SimpleContainerData(DATA), null);
   }

   public SmelteryMenu(int id, Inventory inv, Container slots, ContainerData data, Smeltery smeltery) {
      super(Smithing.SMELTERY_MENU, id);
      this.container = slots;
      this.data = data;
      this.smeltery = smeltery;
      for (int i = 0; i < SLOTS; i++) {
         final int n = i;
         this.addSlot(new Slot(slots, i, 10 + (i % 3) * 22, 10 + (i / 3) * 18) {
            @Override
            public boolean mayPlace(ItemStack s) {
               return n < SmelteryMenu.this.volume() && Molten.melt(s) != null;
            }

            @Override
            public int getMaxStackSize() {
               return 1;
            }

            @Override
            public boolean isActive() {
               return n < SmelteryMenu.this.volume();
            }
         });
      }

      this.addStandardInventorySlots(inv, 23, 148);
      this.addDataSlots(data);
   }

   static int get(ContainerData d, int at) {
      return (d.get(at) & 0x7FFF) | ((d.get(at + 1) & 0xFFFF) << 15);
   }

   static void put(int[] out, int at, int v) {
      out[at] = v & 0x7FFF;
      out[at + 1] = (v >> 15) & 0x7FFF;
   }

   public int fuel() {
      return get(this.data, FUEL);
   }

   public int capacity() {
      return get(this.data, CAPACITY);
   }

   public int volume() {
      return Math.min(SLOTS, this.data.get(VOLUME));
   }

   public boolean formed() {
      return this.data.get(FORMED) != 0;
   }

   /** The molten metals, the bottom first, and their amounts. */
   public List<Molten.Melt> pool() {
      List<Molten.Melt> out = new ArrayList<>();
      for (int i = 0; i < Math.min(MAX_METALS, this.data.get(METALS)); i++) {
         int ord = this.data.get(POOL + i * 3);
         if (ord >= 0 && ord < Molten.values().length) {
            out.add(new Molten.Melt(Molten.values()[ord], get(this.data, POOL + i * 3 + 1)));
         }
      }

      return out;
   }

   /** How far along melting the thing in slot {@code i} is, 0 to 100. */
   public int heat(int i) {
      return this.data.get(HEAT + i);
   }

   @Override
   public boolean clickMenuButton(Player p, int id) {
      // a metal chosen to pour first
      if (this.smeltery != null && id >= 0 && id < MAX_METALS) {
         this.smeltery.pourFirst(id);
         return true;
      }

      return false;
   }

   @Override
   public ItemStack quickMoveStack(Player p, int index) {
      Slot slot = this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      }

      ItemStack s = slot.getItem();
      ItemStack copy = s.copy();
      if (index < SLOTS) {
         if (!this.moveItemStackTo(s, SLOTS, this.slots.size(), true)) {
            return ItemStack.EMPTY;
         }
      } else {
         // one to each free slot
         boolean moved = false;
         for (int i = 0; i < this.volume() && !s.isEmpty(); i++) {
            Slot to = this.slots.get(i);
            if (!to.hasItem() && to.mayPlace(s)) {
               to.setByPlayer(s.split(1));
               moved = true;
            }
         }

         if (!moved) {
            return ItemStack.EMPTY;
         }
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
      return this.smeltery == null || this.smeltery.stillValid(p);
   }
}
