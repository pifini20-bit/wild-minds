package com.wildminds.smithing;

import org.jspecify.annotations.Nullable;

/**
 * The parts tools are put together from, as in Tinkers' Construct: heads (pick head, small axe head, small blade, adze
 * head, and the broad parts: hammer head, broad axe head, broad blade, large plate), handles (tool handle, tough
 * handle) and the binding. Each takes so much material: units at a part builder (planks, cobblestone, flint, bone...),
 * ingots' worth (90 mB each) of molten metal at a casting table.
 */
public enum Part {
   PICK_HEAD("pick_head", 2, Role.HEAD),
   SMALL_AXE_HEAD("small_axe_head", 2, Role.HEAD),
   SMALL_BLADE("small_blade", 2, Role.HEAD),
   ADZE_HEAD("adze_head", 2, Role.HEAD),
   HAMMER_HEAD("hammer_head", 8, Role.HEAD),
   BROAD_AXE_HEAD("broad_axe_head", 8, Role.HEAD),
   BROAD_BLADE("broad_blade", 8, Role.HEAD),
   LARGE_PLATE("large_plate", 4, Role.HEAD),
   TOOL_HANDLE("tool_handle", 1, Role.HANDLE),
   TOUGH_HANDLE("tough_handle", 3, Role.HANDLE),
   TOOL_BINDING("tool_binding", 1, Role.EXTRA),
   TOUGH_BINDING("tough_binding", 3, Role.EXTRA),
   WIDE_GUARD("wide_guard", 1, Role.EXTRA),
   HAND_GUARD("hand_guard", 1, Role.EXTRA),
   PAN("pan", 3, Role.HEAD),
   SIGN_PLATE("sign_plate", 3, Role.HEAD),
   HELMET_PLATING("helmet_plating", 5, Role.PLATING),
   CHESTPLATE_PLATING("chestplate_plating", 8, Role.PLATING),
   LEGGINGS_PLATING("leggings_plating", 7, Role.PLATING),
   BOOTS_PLATING("boots_plating", 4, Role.PLATING),
   MAILLE("maille", 2, Role.MAILLE);

   /** What a part does in a tool: a head gives it its stats, a handle changes them, a binding adds durability. */
   public enum Role {
      HEAD,
      HANDLE,
      EXTRA,
      /** Armour: its plating (its protection), and its maille (more durability). */
      PLATING,
      MAILLE
   }

   public final String id;
   public final int cost;
   public final Role role;

   Part(String id, int cost, Role role) {
      this.id = id;
      this.cost = cost;
      this.role = role;
   }

   public boolean head() {
      return this.role == Role.HEAD;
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

   /** Made at a tool forge only, from a broad part (and its tool too). */
   public boolean broad() {
      return this.cost >= 4 || this == TOUGH_HANDLE;
   }
}
