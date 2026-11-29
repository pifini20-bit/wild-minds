package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonClass;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.BookReadMessage;

public final class BookNews {
   private static final Identifier SPHERE = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/notif_sphere.png");
   private static final int SPHERE_SIZE = 8;
   private static final int MARK = 8;

   private BookNews() {
   }

   public static boolean unread(DragonType type) {
      if (!ModClientConfig.isBookNewMarks()) {
         return false;
      } else {
         DragonDiscoveryData data = data();
         return data != null && data.unread(type);
      }
   }

   public static boolean unread(DragonClass dragonClass) {
      for (DragonType type : ClassProgress.species(dragonClass)) {
         if (unread(type)) {
            return true;
         }
      }

      return false;
   }

   public static int[] onIcon(int x, int y, int size) {
      return new int[]{x + size - 4, y - 4, 8};
   }

   public static void read(DragonType type) {
      DragonDiscoveryData data = data();
      if (data != null && data.unread(type)) {
         data.markRead(type);
         ControlNetwork.sendToServer(new BookReadMessage(type));
      }
   }

   public static void draw(GuiGraphicsExtractor graphics, int x, int y, int size) {
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SPHERE, x, y, (float) (0.0F), (float) (0.0F), size, size, 8, 8, 8, 8);
   }

   private static DragonDiscoveryData data() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player == null ? null : DiscoveryStore.get(mc.player).orElse(null);
   }
}
