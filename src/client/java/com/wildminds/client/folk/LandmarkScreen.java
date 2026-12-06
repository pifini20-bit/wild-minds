package com.wildminds.client.folk;

import com.wildminds.folk.Landmarks;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A landmark's naming screen: a name at the top, the kinds of place in two columns below it, and Save. Drawn in the
 * same dark panel as the Wild Folk's menu.
 */
public final class LandmarkScreen extends Screen {
   private static final int COL = 92;
   private static final int ROW = 16;
   private static final int GAP = 2;
   private final Landmarks.Open open;
   private Landmarks.Kind kind;
   private final List<FolkScreen.Flat> kinds = new ArrayList<>();
   private EditBox name;
   private int left;
   private int top;
   private int w;
   private int h;

   private LandmarkScreen(Landmarks.Open open) {
      super(Component.translatable("gui.wildminds.landmark.title"));
      this.open = open;
      this.kind = open.kind();
   }

   public static void opened(Landmarks.Open open) {
      Minecraft.getInstance().gui.setScreen(new LandmarkScreen(open));
   }

   @Override
   protected void init() {
      Landmarks.Kind[] all = Landmarks.Kind.values();
      int rows = (all.length + 1) / 2;
      this.w = 2 * COL + GAP + 16;
      this.h = 48 + rows * (ROW + GAP) + 28;
      this.left = (this.width - this.w) / 2;
      this.top = (this.height - this.h) / 2;
      String typed = this.name != null ? this.name.getValue() : this.open.name();
      this.name = this.addRenderableWidget(new EditBox(this.font, this.left + 8, this.top + 30, this.w - 16, 16,
         Component.translatable("gui.wildminds.landmark.name")));
      this.name.setMaxLength(Landmarks.NAME_LENGTH);
      this.name.setValue(typed);
      this.name.setHint(Component.literal("the " + this.kind.label()));
      this.kinds.clear();
      for (int i = 0; i < all.length; i++) {
         Landmarks.Kind k = all[i];
         FolkScreen.Flat b = new FolkScreen.Flat(k.label(), COL, ROW, () -> this.choose(k));
         b.setPosition(this.left + 8 + i % 2 * (COL + GAP), this.top + 52 + i / 2 * (ROW + GAP));
         b.chosen = k == this.kind;
         this.kinds.add(this.addRenderableWidget(b));
      }

      FolkScreen.Flat save = new FolkScreen.Flat(Component.translatable("gui.wildminds.landmark.save").getString(), this.w - 16, 20, this::save);
      save.setPosition(this.left + 8, this.top + this.h - 26);
      this.addRenderableWidget(save);
      this.setInitialFocus(this.name);
   }

   private void choose(Landmarks.Kind k) {
      this.kind = k;
      for (int i = 0; i < this.kinds.size(); i++) {
         this.kinds.get(i).chosen = Landmarks.Kind.values()[i] == k;
      }
      this.name.setHint(Component.literal("the " + k.label()));
   }

   private void save() {
      ClientPlayNetworking.send(new Landmarks.Open(this.open.pos(), this.name.getValue(), this.kind));
      this.onClose();
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      FolkScreen.panel(g, this.left, this.top, this.w, this.h);
      g.fill(this.left + 1, this.top + 1, this.left + this.w, this.top + 16, FolkScreen.HEADER);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(g, mouseX, mouseY, partialTick);
      g.text(this.font, this.title.copy().withStyle(s -> s.withBold(true)), this.left + 6, this.top + 4, FolkScreen.TEXT, false);
      g.text(this.font, Component.translatable("gui.wildminds.landmark.name"), this.left + 8, this.top + 20, FolkScreen.SOFT, false);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
