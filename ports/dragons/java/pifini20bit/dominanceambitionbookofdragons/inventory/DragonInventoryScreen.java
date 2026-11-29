package pifini20bit.dominanceambitionbookofdragons.inventory;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;

public class DragonInventoryScreen extends AbstractContainerScreen<DragonInventoryMenu> {
   private static final Identifier DRAGON_INVENTORY_LOCATION = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/dragon_inventory.png"
   );
   private final DragonBase dragon;
   private float xMouse;
   private float yMouse;

   public DragonInventoryScreen(DragonInventoryMenu menu, Inventory playerInventory, Component title) {
      super(menu, playerInventory, title);
      this.dragon = menu.getDragon();
      this.imageWidth = 176;
      this.imageHeight = 166;
   }

   protected void renderBg(GuiGraphicsExtractor guiGraphics, float partialTick, int mouseX, int mouseY) {
      int x = (this.width - this.imageWidth) / 2;
      int y = (this.height - this.imageHeight) / 2;
      guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x, y, (float) (0), (float) (0), this.imageWidth, this.imageHeight, 256, 256);
      if (this.dragon != null) {
         int entityX = x + 51;
         int entityY = y + 60;
         int entitySize = 17;
         InventoryScreen.renderEntityInInventoryFollowsMouse(guiGraphics, entityX, entityY, entitySize, entityX - this.xMouse, entityY - 50 - this.yMouse, this.dragon);
      }

      if (this.dragon != null && this.dragon.hasChest()) {
         guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x + 79, y + 17, (float) (0), (float) (166), 90, 54, 256, 256);
      }

      guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x + 4, y + 36, (float) (18), (float) (220), 18, 18, 256, 256);
      guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x + 4, y + 18, (float) (0), (float) (220), 18, 18, 256, 256);
   }

   protected void renderLabels(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
      Component dragonName = this.dragon != null ? this.dragon.getDisplayName() : this.title;
      guiGraphics.text(this.font, dragonName, 8, 6, 4210752, false);
      guiGraphics.text(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);
   }

   public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(guiGraphics);
      this.xMouse = mouseX;
      this.yMouse = mouseY;
      super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
      this.setTooltipForNextFrame(guiGraphics, mouseX, mouseY);
   }
}
