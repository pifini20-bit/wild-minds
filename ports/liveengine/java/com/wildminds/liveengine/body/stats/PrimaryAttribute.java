package com.wildminds.liveengine.body.stats;

public enum PrimaryAttribute {
   CON("Constitution"),
   ATH("Athleticism"),
   AGI("Agility"),
   PRW("Prowess"),
   POT("Potency"),
   VIG("Vigor");

   private final String displayName;

   private PrimaryAttribute(String displayName) {
      this.displayName = displayName;
   }

   public String getDisplayName() {
      return this.displayName;
   }
}
