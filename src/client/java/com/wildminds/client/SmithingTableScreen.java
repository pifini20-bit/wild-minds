package com.wildminds.client;

import com.wildminds.smithing.SmithingTableNet;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A compact forge-planning interface; all choices and crafting are revalidated by the server. */
public final class SmithingTableScreen extends Screen {
   private final long token;
   private final List<String> forms;
   private final List<String> previews;
   private final String heldName;
   private int selected;
   private Button previous, next, forge;

   public SmithingTableScreen(SmithingTableNet.Open packet) {
      super(Component.literal("The Wild Forge"));
      token = packet.token();
      forms = packet.forms();
      previews = packet.previews();
      heldName = packet.materialName();
      selected = Math.max(0, Math.min(packet.selected(), forms.size() - 1));
   }

   private Button button(String label, int x, int y, int w, Runnable action) {
      return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
   }
   @Override protected void init() {
      int x = width / 2 - 145, y = height / 2 - 82;
      previous = button("‹", x + 12, y + 34, 30, () -> move(-1));
      next = button("›", x + 248, y + 34, 30, () -> move(1));
      forge = button("Forge this billet", x + 12, y + 140, 164, () -> {
         ClientPlayNetworking.send(new SmithingTableNet.Action(token, selected, true));
         onClose();
      });
      button("Close", x + 184, y + 140, 94, this::onClose);
      refresh();
   }
   private void move(int delta) {
      selected = Math.floorMod(selected + delta, forms.size());
      refresh();
   }
   private void refresh() {
      previous.active = forms.size() > 1;
      next.active = forms.size() > 1;
      forge.active = !heldName.equals("No usable metal or gem held");
   }
   @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
      int x = width / 2 - 145, y = height / 2 - 82;
      g.fill(x, y, x + 290, y + 176, 0xff201d25);
      g.fill(x + 1, y + 1, x + 289, y + 24, 0xff49382d);
      g.text(font, title, x + 12, y + 8, 0xffffdda0, false);
      g.text(font, "PATTERN", x + 12, y + 31, 0xffb8a9a0, false);
      g.text(font, forms.get(selected), x + 76, y + 48, 0xffffe3b0, false);
      g.text(font, "Material: " + heldName, x + 12, y + 77, 0xffd5d0c9, false);
      g.text(font, previews.get(selected), x + 12, y + 94, 0xffb9d7c8, false);
      g.text(font, "Stages: forge-fire  →  anvil rhythm  →  water temper", x + 12, y + 117, 0xffd9b9ff, false);
      super.extractRenderState(g, mx, my, tick);
   }
   @Override public boolean isPauseScreen() { return false; }
}
