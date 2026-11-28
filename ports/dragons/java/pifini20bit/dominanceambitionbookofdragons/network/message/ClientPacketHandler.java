package pifini20bit.dominanceambitionbookofdragons.network.message;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.data.SpeciesFacts;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.BookStrip;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.StripText;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class ClientPacketHandler {
   private static final Map<Integer, String> LAST_READ = new HashMap<>();
   private static final Map<Integer, Long> LAST_READ_AT = new HashMap<>();

   public static void handleBookStrip(int dragonId, String kind, String act) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (mc.level.getEntity(dragonId) instanceof DragonBase dragon) {
            if (!asking(kind) || askShown(dragonId, kind + ":" + act, mc.level.getGameTime())) {
               Component line = SpeciesFacts.strip(dragon, kind, act);
               if (line != null) {
                  if (asking(kind)) {
                     BookStrip.sayReading(line);
                  } else {
                     BookStrip.say(line);
                  }
               }
            }
         }
      }
   }

   private static boolean asking(String kind) {
      return kind.equals("ask") || kind.startsWith("waits.");
   }

   private static boolean askShown(int dragonId, String reading, long now) {
      if (!ModClientConfig.isAskPopups()) {
         return false;
      } else {
         long repeat = Math.round(ModClientConfig.getAskRepeatSeconds() * 20.0);
         Long at = LAST_READ_AT.get(dragonId);
         if (reading.equals(LAST_READ.get(dragonId)) && at != null && now >= at && now - at < repeat) {
            return false;
         } else {
            LAST_READ.put(dragonId, reading);
            LAST_READ_AT.put(dragonId, now);
            return true;
         }
      }
   }

   public static void handleStripLine(StripLineMessage.Text text) {
      Component line;
      if (text.key().isEmpty()) {
         line = text.plain();
      } else {
         Component[] args = new Component[text.args().size()];

         for (int i = 0; i < args.length; i++) {
            args[i] = text.args().get(i).plain();
         }

         line = StripText.style(text.key(), args);
      }

      BookStrip.say(line);
   }

   public static void handleLocalStripLine(Player who, StripLineMessage.Text text) {
      if (who == Minecraft.getInstance().player) {
         handleStripLine(text);
      }
   }

   public static void handleSyncDiscoveryData(DragonDiscoveryData data) {
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         DiscoveryStore.get(player).ifPresent(capability -> {
            int before = factCount(capability);
            capability.copyFrom(data);
            if (factCount(capability) > before && player.tickCount > 20) {
               Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.0F));
            }
         });
      }
   }

   private static int factCount(DragonDiscoveryData data) {
      int count = 0;

      for (DragonType type : DragonType.values()) {
         count += data.facts(type).size();
      }

      return count;
   }

   public static void handleDiscoveryLevelUpdate(DragonType dragonType, boolean encountered, boolean killed, boolean tamed, boolean bonded) {
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         DiscoveryStore.get(player).ifPresent(data -> {
            int oldTier = data.getDiscoveryLevel(dragonType).getTier();
            data.setEncountered(dragonType, encountered);
            data.setKilled(dragonType, killed);
            data.setTamed(dragonType, tamed);
            data.setBonded(dragonType, bonded);
            int newTier = data.getDiscoveryLevel(dragonType).getTier();
            if (newTier > oldTier) {
               Minecraft mc = Minecraft.getInstance();
               mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.0F));
               mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F));
            }
         });
      }
   }
}
