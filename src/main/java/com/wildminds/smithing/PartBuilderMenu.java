package com.wildminds.smithing;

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
 * The part builder, as in Tinkers' Construct: a blank pattern and a material (planks, cobblestone, flint, bone) go in on
 * the left, a part is chosen from the buttons in the middle, and the part comes out on the right, the pattern and the
 * material's cost used up as it is taken.
 */
public class PartBuilderMenu extends AbstractContainerMenu {
   public static final int PATTERN = 0;
   public static final int MATERIAL = 1;
   public static final int RESULT = 2;
   final Container input;
   private final ResultContainer result = new ResultContainer();
   private final ContainerLevelAccess access;
   private final DataSlot chosen = DataSlot.standalone();
   private final Player player;

   /** On the client. */
   public PartBuilderMenu(int id, Inventory inv) {
      this(id, inv, new SimpleContainer(2), ContainerLevelAccess.NULL);
   }

   public PartBuilderMenu(int id, Inventory inv, Container input, ContainerLevelAccess access) {
      super(Smithing.PART_BUILDER_MENU, id);
      this.input = input;
      this.access = access;
      this.player = inv.player;
      this.chosen.set(-1);
      this.addDataSlot(this.chosen);
      this.addSlot(new Slot(input, 0, 13, 84) {
         @Override
         public boolean mayPlace(ItemStack s) {
            return s.is(Smithing.BLANK_PATTERN);
         }

         @Override
         public void setChanged() {
            super.setChanged();
            PartBuilderMenu.this.slotsChanged(this.container);
         }
      });
      this.addSlot(new Slot(input, 1, 35, 84) {
         @Override
         public boolean mayPlace(ItemStack s) {
            return Material.shaped(s) != null;
         }

         @Override
         public void setChanged() {
            super.setChanged();
            PartBuilderMenu.this.slotsChanged(this.container);
         }
      });
      this.addSlot(new Slot(this.result, 0, 149, 84) {
         @Override
         public boolean mayPlace(ItemStack s) {
            return false;
         }

         @Override
         public void onTake(Player p, ItemStack taken) {
            PartBuilderMenu.this.take();
            super.onTake(p, taken);
         }
      });
      this.addStandardInventorySlots(inv, 8, 114);
      this.update();
   }

   public @Nullable Part chosen() {
      int i = this.chosen.get();
      return i < 0 || i >= Part.values().length ? null : Part.values()[i];
   }

   /** What the inputs make now (empty if nothing), and why not (a key, or null). */
   public static Object[] make(ItemStack pattern, ItemStack material, @Nullable Part part, String maker) {
      if (part == null) {
         return new Object[]{ItemStack.EMPTY, "smithing.wildminds.gui.builder.choose"};
      }

      if (!pattern.is(Smithing.BLANK_PATTERN)) {
         return new Object[]{ItemStack.EMPTY, "smithing.wildminds.gui.builder.pattern"};
      }

      Material m = Material.shaped(material);
      if (m == null) {
         return new Object[]{ItemStack.EMPTY, material.isEmpty() ? "smithing.wildminds.gui.builder.material"
            : "smithing.wildminds.gui.builder.cast"};
      }

      if (material.getCount() < part.cost) {
         return new Object[]{ItemStack.EMPTY, "smithing.wildminds.gui.builder.more"};
      }

      ItemStack made = PartItem.of(part, m);
      made.set(Smithing.GRADE, new Grade(50, 50, true, maker));
      return new Object[]{made, null};
   }

   private void update() {
      ItemStack made = (ItemStack)make(this.input.getItem(0), this.input.getItem(1), this.chosen(), this.player.getName().getString())[0];
      this.result.setItem(0, made);
   }

   private void take() {
      Part p = this.chosen();
      if (p == null) {
         return;
      }

      this.input.removeItem(0, 1);
      this.input.removeItem(1, p.cost);
      this.access.execute((level, pos) -> level.playSound(null, pos, net.minecraft.sounds.SoundEvents.UI_STONECUTTER_TAKE_RESULT,
         net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.0F));
      this.update();
   }

   @Override
   public boolean clickMenuButton(Player p, int id) {
      if (id >= 0 && id < Part.values().length) {
         this.chosen.set(id);
         this.update();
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
      if (index == RESULT) {
         if (!this.moveItemStackTo(s, 3, this.slots.size(), true)) {
            return ItemStack.EMPTY;
         }

         slot.onTake(p, copy);
         return copy;
      }

      if (index < RESULT) {
         if (!this.moveItemStackTo(s, 3, this.slots.size(), true)) {
            return ItemStack.EMPTY;
         }
      } else if (s.is(Smithing.BLANK_PATTERN)) {
         if (!this.moveItemStackTo(s, 0, 1, false)) {
            return ItemStack.EMPTY;
         }
      } else if (Material.shaped(s) != null) {
         if (!this.moveItemStackTo(s, 1, 2, false)) {
            return ItemStack.EMPTY;
         }
      } else {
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
      return stillValid(this.access, p, Smithing.block(Smithy.PART_BUILDER));
   }
}
