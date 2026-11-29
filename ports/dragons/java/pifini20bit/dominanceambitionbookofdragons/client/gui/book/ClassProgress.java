package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.data.SpeciesFacts;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonClass;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public final class ClassProgress {
   public static final List<DragonClass> ORDER = List.of(
      DragonClass.STOKER, DragonClass.BOULDER, DragonClass.SHARP, DragonClass.TRACKER, DragonClass.TIDAL, DragonClass.MYSTERY, DragonClass.STRIKE
   );
   private static final Identifier ICONS = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/class.png");
   private static final int ICON = 128;
   public static final int DYES = 6;

   private ClassProgress() {
   }

   public static DragonClass classOf(DragonType type) {
      return DragonClass.ofSpecies(type.getSerializedName());
   }

   public static int bookOrder(DragonType type) {
      return ORDER.indexOf(classOf(type)) * DragonType.values().length + type.ordinal();
   }

   public static List<DragonType> species(DragonClass dragonClass) {
      List<DragonType> out = new ArrayList<>();

      for (DragonType type : DragonType.values()) {
         if (SpeciesGameplayRegistry.getProfile(type.getSerializedName()) != null && shown(type) && classOf(type) == dragonClass) {
            out.add(type);
         }
      }

      return out;
   }

   public static boolean shown(DragonType type) {
      return !type.secret() || SpeciesFacts.tier(type) > 0;
   }

   public static List<DragonClass> present() {
      List<DragonClass> out = new ArrayList<>();

      for (DragonClass c : ORDER) {
         if (!species(c).isEmpty()) {
            out.add(c);
         }
      }

      return out;
   }

   public static float completion(DragonClass dragonClass) {
      List<DragonType> species = species(dragonClass);
      if (species.isEmpty()) {
         return 0.0F;
      } else {
         float known = 0.0F;

         for (DragonType type : species) {
            known += SpeciesFacts.progress(type);
         }

         return known / species.size();
      }
   }

   public static int dye(float completion) {
      return completion >= 0.999F ? 5 : Math.min(4, (int)(completion * 5.0F));
   }

   public static int percent(float completion) {
      return Math.round(completion * 100.0F);
   }

   public static Component name(DragonClass dragonClass) {
      String id = dragonClass.name().toLowerCase(Locale.ROOT);
      return Component.translatableWithFallback("book.dominanceambitionbookofdragons.class." + id, Character.toUpperCase(id.charAt(0)) + id.substring(1));
   }

   public static void drawIcon(GuiGraphicsExtractor graphics, DragonClass dragonClass, int x, int y, int size) {
      int index = ORDER.indexOf(dragonClass);
      if (index >= 0) {
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ICONS, x, y, (float) (index * 128), (float) (0.0F), size, size, 128, 128, 128 * ORDER.size(), 128);
      }
   }
}
