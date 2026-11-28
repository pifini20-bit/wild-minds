package pifini20bit.dominanceambitionbookofdragons.entity.base.dragon;

import java.util.EnumMap;
import java.util.Map;
import com.wildminds.liveengine.fauna.api.Gullet;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.behavior.Loaf;
import com.wildminds.liveengine.fauna.behavior.Perch;
import com.wildminds.liveengine.fauna.behavior.Pilfer;
import com.wildminds.liveengine.fauna.drive.LoafDrive;
import com.wildminds.liveengine.fauna.drive.PerchDrive;
import com.wildminds.liveengine.fauna.drive.PilferDrive;
import com.wildminds.liveengine.fauna.know.Beckons;
import com.wildminds.liveengine.fauna.know.Chests;
import com.wildminds.liveengine.fauna.nature.LoafHandoff;
import com.wildminds.liveengine.fauna.nature.Nature;
import com.wildminds.liveengine.fauna.nature.Natures;
import com.wildminds.liveengine.fauna.nature.PerchHandoff;
import com.wildminds.liveengine.fauna.nature.PilferHandoff;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public final class DragonNatures {
   private static final Map<DragonType, Nature> NATURES = new EnumMap<>(DragonType.class);
   private static final Nature HOBGOBBLER = Natures.unrideable()
      .extend("hobgobbler")
      .pursue(LoafDrive::new, Loaf::new, LoafHandoff::new, new Class[0])
      .faculty(Chests::new)
      .pursue(PerchDrive::new, Perch::new, PerchHandoff::new, new Class[]{Halter.class})
      .faculty(Beckons::new)
      .build();
   private static final Nature TERROR = Natures.unrideable()
      .extend("terror")
      .pursue(PilferDrive::new, Pilfer::new, PilferHandoff::new, new Class[]{Gullet.class})
      .pursue(PerchDrive::new, Perch::new, PerchHandoff::new, new Class[]{Halter.class})
      .faculty(Beckons::new)
      .build();

   private DragonNatures() {
   }

   public static void compose(DragonType type, Nature nature) {
      NATURES.put(type, nature);
   }

   public static Nature of(DragonType type) {
      Nature nature = NATURES.get(type);
      if (nature == null) {
         throw new IllegalStateException("no nature composed for " + type + " - add its line to DragonNatures");
      } else {
         return nature;
      }
   }

   static {
      NATURES.put(DragonType.NIGHTFURY, Natures.standard());
      NATURES.put(DragonType.DEADLY_NADDER, Natures.standard());
      NATURES.put(DragonType.MONSTROUS_NIGHTMARE, Natures.standard());
      NATURES.put(DragonType.GRONCKLE, Natures.standard());
      NATURES.put(DragonType.HIDEOUS_ZIPPLEBACK, Natures.standard());
      NATURES.put(DragonType.SKRILL, Natures.standard());
      NATURES.put(DragonType.WHISPERING_DEATH, Natures.standard());
      NATURES.put(DragonType.TERRIBLE_TERROR, TERROR);
      NATURES.put(DragonType.HOBGOBBLER, HOBGOBBLER);
      NATURES.put(DragonType.SPEED_STINGER, Natures.unrideable());
   }
}
