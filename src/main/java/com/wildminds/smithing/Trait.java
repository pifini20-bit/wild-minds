package com.wildminds.smithing;

/** What a material does for a tool it is part of (each part brings its material's). */
public enum Trait {
   ECOLOGICAL("ecological", "Slowly mends itself"),
   STONEBOUND("stonebound", "Digs faster but hits softer the more worn it is"),
   JAGGED("jagged", "Hits harder the more worn it is"),
   SPLINTERING("splintering", "Hits may splinter and poison"),
   DWARVEN("dwarven", "Digs faster the deeper you are"),
   MAGNETIC("magnetic", "Draws in what it breaks"),
   LUSTROUS("lustrous", "More experience from ores"),
   ENHANCED("enhanced", "One more modifier slot"),
   CRYSTALLINE("crystalline", "Keener while well kept (over half durability)"),
   STURDY("sturdy", "Often takes no wear"),
   OVERSLIME("overslime", "Mends itself while held"),
   FIREPROOF("fireproof", "Survives fire and lava; one more modifier slot"),
   TASTY("tasty", "Feeds you a little as you work, when you are hungry"),
   INSATIABLE("insatiable", "Hits harder with every hit in a row"),
   PRICKLY("prickly", "Hits may prick for a little more"),
   WRITABLE("writable", "One more modifier slot"),
   AQUADYNAMIC("aquadynamic", "Digs as fast under water"),
   ALIEN("alien", "Grows better with every level"),
   HELLISH("hellish", "Hits harder against what does not belong to the Nether"),
   AUTOSMELT("autosmelt", "Smelts what it breaks"),
   DURITAE("duritae", "Often takes no wear, but digs a little slower"),
   LIGHTWEIGHT("lightweight", "Swings faster"),
   HOLY("holy", "Hits the undead harder"),
   HEAVY("heavy", "Knocks what it hits back"),
   RADIANT("radiant", "Hits may wither");

   public final String id;
   public final String does;

   Trait(String id, String does) {
      this.id = id;
      this.does = does;
   }

   public net.minecraft.network.chat.Component named() {
      return net.minecraft.network.chat.Component.translatable("trait.wildminds." + this.id);
   }
}
