package com.wildminds.smithing;

import org.jspecify.annotations.Nullable;

/**
 * The parts tools are put together from, and how much material each takes (units: planks, cobblestone, flint, bone at a
 * part builder; ingots' worth of molten metal, 90 mB each, at a casting table).
 */
public enum Part {
   PICK_HEAD("pick_head", 3, true),
   AXE_HEAD("axe_head", 3, true),
   SHOVEL_HEAD("shovel_head", 1, true),
   SWORD_BLADE("sword_blade", 2, true),
   HAMMER_HEAD("hammer_head", 8, true),
   TOOL_HANDLE("tool_handle", 1, false),
   TOOL_BINDING("tool_binding", 1, false),
   SWORD_GUARD("sword_guard", 1, false);

   public final String id;
   public final int cost;
   /** A head (its material is the tool's, and gives it most of its stats). */
   public final boolean head;

   Part(String id, int cost, boolean head) {
      this.id = id;
      this.cost = cost;
      this.head = head;
   }

   public static @Nullable Part of(String id) {
      for (Part p : values()) {
         if (p.id.equals(id)) {
            return p;
         }
      }

      return null;
   }

   /** Molten metal it takes, cast. */
   public int millibuckets() {
      return this.cost * Molten.INGOT;
   }
}
