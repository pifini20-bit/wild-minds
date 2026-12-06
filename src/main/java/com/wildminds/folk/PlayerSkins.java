package com.wildminds.folk;

import com.wildminds.Config;
import com.wildminds.fauna.Seeds;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Real players' skins for the Wild Folk. Some of the folk (a share set by {@code folk.playerSkinChance}) are given, as
 * they first appear, the skin of one of the players named in {@code folk.skinNames}; which is decided by the folk's own id,
 * so it is the same whoever's world it is. Only the name is kept: each player's game fetches the skin from Mojang, and
 * until it has, the folk wears one of Wild Minds' own. The name is never shown: the folk keep their own names.
 */
public final class PlayerSkins {
   /** A Minecraft name. */
   public static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

   private PlayerSkins() {
   }

   static void assign(WildFolk f) {
      List<String> names = Config.get.folk.skinNames.stream().filter(n -> NAME.matcher(n).matches()).toList();
      if (names.isEmpty() || Config.get.folk.playerSkinChance <= 0.0) {
         return;
      }

      int roll = Math.floorMod(Seeds.mix(f.getUUID(), 0x706C6179L), 1000);
      if (roll / 1000.0 >= Config.get.folk.playerSkinChance) {
         return;
      }

      f.setSkinName(names.get(Math.floorMod(Seeds.mix(f.getUUID(), 0x6E616D65L), names.size())));
   }
}
