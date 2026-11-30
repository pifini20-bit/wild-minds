package com.wildminds.client;

import com.wildminds.smithing.RuneEngraving;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class EngravingScreen extends Screen {
   private final ItemStack blade;
   private final long token;
   private boolean stone;
   private boolean guard;
   private Button root, form;
   private ItemStack preview;

   EngravingScreen(ItemStack blade, long token) {
      super(Component.literal("Engrave blade"));
      this.blade = blade.copy();
      this.token = token;
   }

   private RuneEngraving design() {
      if (stone) return guard ? RuneEngraving.BULWARK : RuneEngraving.CLEAVE;
      return guard ? RuneEngraving.SLIPSTREAM : RuneEngraving.GALE;
   }

   @Override protected void init() {
      int x = width / 2 - 106, y = height / 2 - 75;
      root = addRenderableWidget(Button.builder(Component.empty(), b -> { stone = !stone; refresh(); }).bounds(x + 94, y + 25, 108, 20).build());
      form = addRenderableWidget(Button.builder(Component.empty(), b -> { guard = !guard; refresh(); }).bounds(x + 94, y + 48, 108, 20).build());
      addRenderableWidget(Button.builder(Component.literal("Cut into blade"), b -> {
         ClientPlayNetworking.send(new RuneEngraving.Cut(token, design().ordinal()));
         onClose();
      }).bounds(x + 8, y + 123, 111, 20).build());
      addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose()).bounds(x + 122, y + 123, 80, 20).build());
      refresh();
   }

   private void refresh() {
      RuneEngraving rune = design();
      root.setMessage(Component.empty().append(RuneEngraving.glyph(rune.root)).append("  " + rune.root));
      form.setMessage(Component.empty().append(RuneEngraving.glyph(rune.form)).append("  " + rune.form));
      preview = blade.copy();
      rune.markModel(preview);
   }

   @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
      int x = width / 2 - 106, y = height / 2 - 75;
      g.fill(x, y, x + 212, y + 151, 0xff211f29);
      g.fill(x + 8, y + 23, x + 86, y + 97, 0xff12121a);
      g.text(font, title, x + 9, y + 8, 0xfff1dcaa, false);
      g.pose().pushMatrix();
      g.pose().translate(x + 15, y + 28);
      g.pose().scale(4f, 4f);
      g.item(preview, 0, 0);
      g.pose().popMatrix();
      g.text(font, design().title, x + 95, y + 75, 0xffe7c6ff, false);
      g.text(font, design().effect, x + 9, y + 101, 0xffc4e4d4, false);
      g.text(font, "One permanent cut · 1 amethyst shard", x + 9, y + 112, 0xffd8caba, false);
      super.extractRenderState(g, mx, my, tick);
   }

   @Override public boolean isPauseScreen() { return false; }
}
