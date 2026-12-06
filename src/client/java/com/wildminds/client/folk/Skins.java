package com.wildminds.client.folk;

import com.wildminds.fauna.Seeds;
import com.wildminds.folk.WildFolk;
import java.util.Set;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * The Wild Folk's skins: Wild Minds' own (drawn by tools/skins.py), six people to each trade's outfit. One of the Wild
 * Folk wears its trade's outfit (the jobless their own plain clothes), and which of the six it is follows from its id,
 * so it looks the same to everyone, every time, and keeps its face when it takes up a trade.
 */
public final class Skins {
   public static final int VARIANTS = 6;
   static final Set<String> TRADES = Set.of("none", "nitwit", "armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher",
      "leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith", "baker", "carpenter", "beekeeper", "miner", "lumberjack", "champion", "musician");
   public static final Identifier FALLBACK = texture("none", 0);

   private Skins() {
   }

   private static final java.util.Map<Identifier, PlayerSkin> MADE = new java.util.HashMap<>();

   /** The skin {@code folk} wears, as a player's skin is given to the player model (slim arms). */
   public static PlayerSkin of(WildFolk folk) {
      // a real player's skin, once this game has fetched it (until then, one of ours)
      var profile = folk.skinProfile();
      if (profile.name().isPresent()) {
         var found = net.minecraft.client.Minecraft.getInstance().playerSkinRenderCache().lookup(profile).getNow(null);
         if (found != null && found.isPresent()) {
            return found.get().playerSkin();
         }
      }

      return built(folk);
   }

   private static PlayerSkin built(WildFolk folk) {
      return MADE.computeIfAbsent(textureOf(folk), id -> PlayerSkin.insecure(new ClientAsset.ResourceTexture(id, id), null, null, PlayerModelType.SLIM));
   }

   public static Identifier textureOf(WildFolk folk) {
      String trade = folk.getVillagerData().profession().unwrapKey().map(k -> k.identifier().getPath()).orElse("none");
      if (!TRADES.contains(trade)) {
         trade = "none";
      }

      // (a champion's mask: as it is set to be, and by default on when its sword is out)
      if (trade.equals("champion") && (folk.maskMode() == 1 || folk.maskMode() == 0 && folk.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS))) {
         trade = "champion_masked";
      }

      return texture(trade, Seeds.mix(folk.getUUID(), 0x736B696EL) % VARIANTS);
   }

   static Identifier texture(String trade, int n) {
      return Identifier.fromNamespaceAndPath("wildminds", "textures/entity/wild_folk/" + trade + "_" + n + ".png");
   }
}
