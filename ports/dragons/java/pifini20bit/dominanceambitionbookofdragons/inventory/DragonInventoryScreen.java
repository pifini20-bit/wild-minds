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
      super(menu, playerInventory, title, 176, 166);
      this.dragon = menu.getDragon();
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
      int x = (this.width - this.imageWidth) / 2;
      int y = (this.height - this.imageHeight) / 2;
      guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x, y, (float) (0), (float) (0), this.imageWidth, this.imageHeight, 256, 256);
      if (this.dragon != null) {
         int entityX = x + 51;
         int entityY = y + 60;
         int entitySize = 17;
         // 1.20 drew the dragon unclipped with its feet at (entityX, entityY), looking along (entityX - mouse x, entityY - 50 - mouse y).
         // 26.2 draws into a box and centres the body in it: a box centred on the feet with the body lifted back by half its height
         // puts the feet in the same place, and a mouse y moved down by 50 gives the same look angle.
         int reach = 96;
         float offsetY = -(this.dragon.getBbHeight() / this.dragon.getScale()) / 2.0F;
         InventoryScreen.extractEntityInInventoryFollowsMouse(
            guiGraphics, entityX - reach, entityY - reach, entityX + reach, entityY + reach, entitySize, offsetY, this.xMouse, this.yMouse + 50.0F, this.dragon
         );
      }

      if (this.dragon != null && this.dragon.hasChest()) {
         guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x + 79, y + 17, (float) (0), (float) (166), 90, 54, 256, 256);
      }

      guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x + 4, y + 36, (float) (18), (float) (220), 18, 18, 256, 256);
      guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DRAGON_INVENTORY_LOCATION, x + 4, y + 18, (float) (0), (float) (220), 18, 18, 256, 256);
   }

   @Override
   protected void extractLabels(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
      Component dragonName = this.dragon != null ? this.dragon.getDisplayName() : this.title;
      guiGraphics.text(this.font, dragonName, 8, 6, 4210752, false);
      guiGraphics.text(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);
   }

   public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      this.xMouse = mouseX;
      this.yMouse = mouseY;
      // 26.2's container screen draws the tooltip itself (1.20's render() left it to the screen)
      super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
   }
}
