package com.wildminds.liveengine.qte.client;

import net.minecraft.client.gui.GuiGraphics;
import com.wildminds.liveengine.qte.QteRenderState;

@FunctionalInterface
public interface QteSkin {
   void render(GuiGraphics var1, QteRenderState var2, int var3, int var4);
}
