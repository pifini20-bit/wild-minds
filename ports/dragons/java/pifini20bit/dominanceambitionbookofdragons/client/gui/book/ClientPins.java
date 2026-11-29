package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.PinDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.PinnedPlacesMessage;

public final class ClientPins {
   public static final int SIZE = 8;
   private static final Identifier PIN = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/pin.png");
   private static final float UNPINNED = 0.3F;
   private static final float HOVERED = 0.75F;

   private ClientPins() {
   }

   public static boolean pinned(UUID dragon) {
      DragonDiscoveryData data = record();
      return data != null && data.isPinned(dragon);
   }

   public static void toggle(UUID dragon) {
      DragonDiscoveryData data = record();
      if (data != null) {
         boolean pin = !data.isPinned(dragon);
         if (data.setPinned(dragon, pin)) {
            ControlNetwork.sendToServer(new PinDragonMessage(dragon, pin));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
         }
      }
   }

   public static void sync(List<PinnedPlacesMessage.Place> places) {
      DragonDiscoveryData data = record();
      if (data != null) {
         for (UUID id : data.pinned()) {
            data.setPinned(id, false);
         }

         for (PinnedPlacesMessage.Place place : places) {
            data.setPinned(place.dragon(), true);
         }
      }
   }

   public static void draw(GuiGraphicsExtractor graphics, int x, int y, boolean pinned, boolean hovered) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, pinned ? 1.0F : (hovered ? 0.75F : 0.3F));
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, PIN, x, y, (float) (0.0F), (float) (0.0F), 8, 8, 8, 8);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.disableBlend();
   }

   private static DragonDiscoveryData record() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player == null ? null : DiscoveryStore.get(mc.player).orElse(null);
   }
}
