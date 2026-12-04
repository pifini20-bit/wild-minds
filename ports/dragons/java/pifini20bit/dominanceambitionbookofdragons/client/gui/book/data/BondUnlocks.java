package pifini20bit.dominanceambitionbookofdragons.client.gui.book.data;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.api.SpeciesProfiles;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import pifini20bit.dominanceambitionbookofdragons.client.KeyBindings;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public final class BondUnlocks {
   private static final String K = "book.dominanceambitionbookofdragons.bond.unlock.";
   private static final Map<DragonType, BondUnlocks.Body> BODIES = new EnumMap<>(DragonType.class);

   private BondUnlocks() {
   }

   public static List<BondUnlocks.Unlock> of(DragonType type) {
      List<BondUnlocks.Unlock> out = new ArrayList<>();
      out.add(new BondUnlocks.Unlock(1, Component.translatable("book.dominanceambitionbookofdragons.bond.unlock.orders")));
      out.add(new BondUnlocks.Unlock(2, Component.translatable("book.dominanceambitionbookofdragons.bond.unlock.whistle")));
      out.add(new BondUnlocks.Unlock(3, Component.translatable("book.dominanceambitionbookofdragons.bond.unlock.temper")));
      BondUnlocks.Body body = body(type);
      if (body.secondAbility()) {
         out.add(new BondUnlocks.Unlock(4, Component.translatable("book.dominanceambitionbookofdragons.bond.unlock.ability")));
      }

      if (body.rideable()) {
         out.add(new BondUnlocks.Unlock(5, Component.translatable("book.dominanceambitionbookofdragons.bond.unlock.chest")));
         out.add(
            new BondUnlocks.Unlock(
               SocialBookTuning.LOCK_LEVEL.i(),
               Component.translatable("book.dominanceambitionbookofdragons.bond.unlock.assist", new Object[]{KeyBindings.TARGET_LOCK_KEY.getTranslatedKeyMessage()})
            )
         );
      }

      SpeciesProfile profile = SpeciesProfiles.get(type.getSerializedName());
      if (profile != null) {
         for (Entry<String, Integer> gate : profile.drives().gates().entrySet()) {
            String key = "book.dominanceambitionbookofdragons.bond.unlock.gate." + gate.getKey();
            if (net.minecraft.locale.Language.getInstance().has(key)) {
               out.add(new BondUnlocks.Unlock(gate.getValue(), Component.translatable(key, new Object[]{keyName(gate.getKey())})));
            }
         }
      }

      out.sort((a, b) -> Integer.compare(a.level(), b.level()));
      return out;
   }

   private static Component keyName(String gate) {
      Options options = Minecraft.getInstance().options;
      byte var3 = -1;
      switch (gate.hashCode()) {
         case -934443629:
            if (gate.equals("rescue")) {
               var3 = 0;
            }
         default:
            return (Component)(switch (var3) {
               case 0 -> options.keyShift.getTranslatedKeyMessage();
               default -> Component.empty();
            });
      }
   }

   private static BondUnlocks.Body body(DragonType type) {
      BondUnlocks.Body known = BODIES.get(type);
      if (known != null) {
         return known;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            return new BondUnlocks.Body(false, false);
         } else {
            Entity made = type.getEntityType().create(mc.level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
            BondUnlocks.Body read = made instanceof DragonBase dragon
               ? new BondUnlocks.Body(dragon.getSecondaryAbility() != null, dragon.rideable())
               : new BondUnlocks.Body(false, false);
            if (made != null) {
               made.discard();
            }

            BODIES.put(type, read);
            return read;
         }
      }
   }

   private record Body(boolean secondAbility, boolean rideable) {
   }

   public record Unlock(int level, Component text) {
   }
}
