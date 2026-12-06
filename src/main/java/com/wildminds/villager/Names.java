package com.wildminds.villager;

import com.wildminds.fauna.Seeds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;

/** Every villager has a name: its own, given by a name tag, or one drawn from its id (the same every time). */
public final class Names {
   private static final String[] FIRST = {
      "Ada", "Alden", "Anselm", "Arlo", "Bram", "Brenna", "Cedric", "Clara", "Dain", "Della", "Edda", "Edwin", "Elsa", "Emmett", "Faye", "Finn",
      "Freya", "Garrick", "Greta", "Hal", "Hilda", "Ivo", "Isolde", "Jasper", "Juna", "Kaspar", "Kit", "Leif", "Lotte", "Magnus", "Mara", "Milo",
      "Nell", "Odo", "Olga", "Osric", "Pip", "Quill", "Rolf", "Rosa", "Rowan", "Saskia", "Sven", "Tam", "Tilda", "Ulric", "Una", "Viggo", "Vera",
      "Wendel", "Wren", "Ylva", "Ziska", "Bertil", "Corra", "Doran", "Esme", "Fenna", "Gunnar", "Hester", "Iona", "Joss", "Kerra", "Lorne"
   };

   private Names() {
   }

   /** {@code v}'s name. */
   public static String of(Villager v) {
      if (v.hasCustomName() && v.getCustomName() != null) {
         return v.getCustomName().getString();
      }

      return FIRST[Seeds.mix(v.getUUID(), 0x6E616D65L) % FIRST.length];
   }

   /** What {@code e} is called by a villager: a villager's name, else its own name. */
   public static String call(Entity e) {
      return e instanceof com.wildminds.folk.WildFolk v ? of(v) : e.getName().getString();
   }
}
